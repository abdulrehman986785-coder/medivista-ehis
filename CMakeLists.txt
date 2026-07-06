cmake_minimum_required(VERSION 3.20)
project(medivista_ehis VERSION 4.2.1 LANGUAGES NONE)

set(EHIS_ROOT ${CMAKE_SOURCE_DIR})
set(MVN mvn)

option(EHIS_OFFLINE "Use offline Maven mode (-o)" ON)
option(EHIS_SKIP_TESTS "Skip unit tests during build" OFF)

if(EHIS_OFFLINE)
  set(MVN_OFFLINE_FLAG -o)
else()
  set(MVN_OFFLINE_FLAG "")
endif()

if(EHIS_SKIP_TESTS)
  set(MVN_TEST_FLAG -Dmaven.test.skip=true)
else()
  set(MVN_TEST_FLAG)
endif()

add_custom_target(ehis-compile
  COMMAND ${MVN} -B ${MVN_OFFLINE_FLAG} compile
  WORKING_DIRECTORY ${EHIS_ROOT}
  COMMENT "Compiling Medivista EHIS (offline=${EHIS_OFFLINE})"
)

add_custom_target(ehis-test
  COMMAND ${MVN} -B ${MVN_OFFLINE_FLAG} test
  WORKING_DIRECTORY ${EHIS_ROOT}
  DEPENDS ehis-compile
  COMMENT "Running EHIS unit tests"
)

add_custom_target(ehis-package
  COMMAND ${MVN} -B ${MVN_OFFLINE_FLAG} package ${MVN_TEST_FLAG}
  WORKING_DIRECTORY ${EHIS_ROOT}
  DEPENDS ehis-compile
  COMMENT "Packaging EHIS Spring Boot application"
)

add_custom_target(ehis-fuzz-build
  COMMAND bash .clusterfuzzlite/build.sh
  WORKING_DIRECTORY ${EHIS_ROOT}
  DEPENDS ehis-package
  COMMENT "Building ClusterFuzzLite Jazzer harnesses"
)

add_custom_target(ehis-docker
  COMMAND docker build -t medivista/ehis:4.2.1 .
  WORKING_DIRECTORY ${EHIS_ROOT}
  DEPENDS ehis-package
  COMMENT "Building EHIS Docker image"
)

add_custom_target(ehis-all
  DEPENDS ehis-test ehis-package
  COMMENT "Full EHIS build with tests"
)
