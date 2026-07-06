package com.medivista.ehis.parser.fuzzsurface;

/** Chunk types within an EHMP2 clinical archive package. */
public enum Ehmp2ChunkType {
    TENANT_MANIFEST(1),
    OAUTH_BINDING(2),
    MIME_CLINICAL(3),
    CSV_CHARGE_IMPORT(4),
    ENTITY_GRAPH(5),
    AUDIT_REPLAY(6),
    COMMIT_TRAILER(7);

    private final int code;

    Ehmp2ChunkType(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    public static Ehmp2ChunkType fromCode(int code) {
        for (Ehmp2ChunkType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
