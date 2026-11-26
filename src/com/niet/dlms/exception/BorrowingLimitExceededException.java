package com.niet.dlms.exception;

/**
 * Thrown when a student attempts to borrow more than the maximum allowed books (3).
 */
public class BorrowingLimitExceededException extends Exception {
    public BorrowingLimitExceededException(String message) {
        super(message);
    }
}
