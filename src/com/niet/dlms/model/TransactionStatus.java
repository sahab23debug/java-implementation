package com.niet.dlms.model;

/**
 * Lifecycle states for a book issue/return transaction.
 */
public enum TransactionStatus {
    REQUESTED,
    ISSUED,
    RETURNED,
    OVERDUE,
    REJECTED
}
