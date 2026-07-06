package com.medivista.ehis.common.binary;

/**
 * Thrown when a clinical binary package violates wire-format or semantic constraints.
 */
public class BinaryParseException extends Exception {

    public BinaryParseException(String message) {
        super(message);
    }

    public BinaryParseException(String message, Throwable cause) {
        super(message, cause);
    }

}
