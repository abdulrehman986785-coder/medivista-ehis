#!/usr/bin/env bash
set -euo pipefail
# Builds self-contained runnable Jazzer fuzz targets into $OUT for ClusterFuzzLite.

: "${SRC:?SRC must point at the repository root}"
: "${OUT:?OUT must point at the fuzzer output directory}"
: "${WORK:?WORK must point at a writable work directory}"

cd "$SRC"

MAVEN="${MAVEN:-mvn}"
JAZZER_VERSION="${JAZZER_VERSION:-0.22.1}"
EXPECTED_TARGETS=10

case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) CP_SEP=';' ;;
  *) CP_SEP=':' ;;
esac

to_native_path() {
  if command -v cygpath >/dev/null 2>&1; then
    cygpath -w "$1"
  else
    printf '%s' "$1"
  fi
}

echo "[build] Compiling EHIS platform..."
if ! "$MAVEN" -B package -Dmaven.test.skip=true -q; then
  echo "[build] ERROR: Maven package failed — aborting (no launchers will be written)." >&2
  exit 1
fi

CLASSES_DIR="$SRC/target/classes"
if [ ! -d "$CLASSES_DIR" ]; then
  echo "[build] ERROR: missing $CLASSES_DIR after compile." >&2
  exit 1
fi

CP_FILE="$WORK/project.classpath"
if ! "$MAVEN" -B -q dependency:build-classpath -Dmdep.outputFile="$CP_FILE"; then
  echo "[build] ERROR: Maven dependency:build-classpath failed." >&2
  exit 1
fi
DEPS="$(cat "$CP_FILE")"
if [ "$CP_SEP" = ':' ]; then
  DEPS="$(echo "$DEPS" | tr ';' ':')"
fi
CLASSES_DIR_NATIVE="$(to_native_path "$CLASSES_DIR")"
BUILD_CP="$CLASSES_DIR_NATIVE${CP_SEP}$DEPS"

JAZZER_JAR="$(find "$HOME/.m2/repository/com/code-intelligence/jazzer" -name "jazzer-${JAZZER_VERSION}.jar" 2>/dev/null | head -1)"
JAZZER_API="$(find "$HOME/.m2/repository/com/code-intelligence/jazzer-api" -name "jazzer-api-${JAZZER_VERSION}.jar" 2>/dev/null | head -1)"

if [ -z "$JAZZER_JAR" ] || [ ! -f "$JAZZER_JAR" ]; then
  echo "[build] Downloading Jazzer ${JAZZER_VERSION}..."
  "$MAVEN" -B -q dependency:get -Dartifact="com.code-intelligence:jazzer:${JAZZER_VERSION}"
  JAZZER_JAR="$(find "$HOME/.m2/repository/com/code-intelligence/jazzer" -name "jazzer-${JAZZER_VERSION}.jar" | head -1)"
fi
if [ -z "$JAZZER_API" ] || [ ! -f "$JAZZER_API" ]; then
  "$MAVEN" -B -q dependency:get -Dartifact="com.code-intelligence:jazzer-api:${JAZZER_VERSION}"
  JAZZER_API="$(find "$HOME/.m2/repository/com/code-intelligence/jazzer-api" -name "jazzer-api-${JAZZER_VERSION}.jar" | head -1)"
fi

if [ ! -f "$JAZZER_JAR" ] || [ ! -f "$JAZZER_API" ]; then
  echo "[build] ERROR: Jazzer jars not found after download." >&2
  exit 1
fi
JAZZER_API_NATIVE="$(to_native_path "$JAZZER_API")"
BUILD_CP="${BUILD_CP}${CP_SEP}${JAZZER_API_NATIVE}"

FUZZ_CLASSES="$WORK/fuzz-classes"
rm -rf "$FUZZ_CLASSES"
mkdir -p "$FUZZ_CLASSES"
FUZZ_CLASSES_NATIVE="$(to_native_path "$FUZZ_CLASSES")"
FUZZ_SOURCES="$(to_native_path "$SRC/fuzz")"

echo "[build] Compiling fuzz harnesses..."
if ! javac -cp "$BUILD_CP" -d "$FUZZ_CLASSES_NATIVE" "$FUZZ_SOURCES"/*Fuzzer.java; then
  echo "[build] ERROR: fuzz harness compile failed." >&2
  exit 1
fi

LIB_DIR="$OUT/lib"
CLASSES_OUT="$OUT/classes"
rm -rf "$LIB_DIR" "$CLASSES_OUT"
mkdir -p "$LIB_DIR" "$CLASSES_OUT"

echo "[build] Staging runtime artifacts into $OUT..."
cp "$JAZZER_JAR" "$OUT/jazzer.jar"
cp -r "$CLASSES_DIR"/. "$CLASSES_OUT"/
( cd "$FUZZ_CLASSES" && jar cf "$OUT/fuzz-harnesses.jar" . )
if ! "$MAVEN" -B -q dependency:copy-dependencies \
  -DoutputDirectory="$LIB_DIR" \
  -Dmdep.useRepositoryLayout=false \
  -DincludeScope=runtime; then
  echo "[build] ERROR: Maven copy-dependencies failed." >&2
  exit 1
fi

for f in "$SRC"/fuzz/*Fuzzer.java; do
  target="$(basename "$f" .java)"
  launcher="$OUT/$target"
  cat > "$launcher" <<'LAUNCHER_EOF'
#!/usr/bin/env bash
set -euo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
if command -v cygpath >/dev/null 2>&1; then
  DIR_WIN="$(cygpath -w "$DIR")"
  CP="${DIR_WIN}\\jazzer.jar;${DIR_WIN}\\fuzz-harnesses.jar;${DIR_WIN}\\classes"
  for j in "$DIR"/lib/*.jar; do
    [ -f "$j" ] || continue
    CP="${CP};$(cygpath -w "$j")"
  done
else
  CP="$DIR/jazzer.jar:$DIR/fuzz-harnesses.jar:$DIR/classes"
  for j in "$DIR"/lib/*.jar; do
    [ -f "$j" ] || continue
    CP="$CP:$j"
  done
fi
LAUNCHER_EOF
  cat >> "$launcher" <<EOF
exec java -cp "\$CP" com.code_intelligence.jazzer.Jazzer \\
  --target_class=$target \\
  "\$@"
EOF
  chmod +x "$launcher"
  echo "[build] -> $launcher"
done

count="$(ls -1 "$OUT"/*Fuzzer 2>/dev/null | wc -l | tr -d ' ')"
if [ "$count" -lt "$EXPECTED_TARGETS" ]; then
  echo "[build] ERROR: expected ${EXPECTED_TARGETS} fuzz targets, found ${count}." >&2
  exit 1
fi
echo "[build] Built ${count} self-contained fuzz targets in $OUT"
