package com.niet.dlms.exception;

/**
 * Thrown when attempting to issue a book with zero available physical copies.
 */
public class BookUnavailableException extends Exception {
    public BookUnavailableException(String message) {
        super(message);
    }
}
