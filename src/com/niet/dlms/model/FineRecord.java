package com.niet.dlms.model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Tracks fine assessment and settlement details for an overdue transaction.
 */
public class FineRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private String fineId;
    private String transactionId;
    private String userId;
    private double amount;
    private LocalDate assessedDate;

    public FineRecord(String fineId, String transactionId, String userId, double amount, LocalDate assessedDate) {
        this.fineId = fineId;
        this.transactionId = transactionId;
        this.userId = userId;
        this.amount = amount;
        this.assessedDate = assessedDate;
    }

}
