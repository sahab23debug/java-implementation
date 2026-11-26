package com.niet.dlms.exception;

/**
 * Thrown when deleting a record that is referenced by active transactions.
 */
public class ReferentialIntegrityException extends Exception {
    public ReferentialIntegrityException(String message) {
        super(message);
    }
}
