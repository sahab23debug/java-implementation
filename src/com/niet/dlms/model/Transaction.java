package com.niet.dlms.model;

import com.niet.dlms.service.FineCalculator;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Represents a book issue request or active/completed loan linked by primary-key strings.
 */
public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private String transactionId;
    private String userId;
    private String bookId;
    private int loanDays;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private double fineAmount;
    private TransactionStatus status;

    public Transaction(String transactionId, String userId, String bookId,
                       LocalDate issueDate, LocalDate dueDate) {
        this(transactionId, userId, bookId, 14, issueDate, dueDate, TransactionStatus.ISSUED);
    }

    public Transaction(String transactionId, String userId, String bookId, int loanDays,
                       LocalDate issueDate, LocalDate dueDate, TransactionStatus status) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.bookId = bookId;
        this.loanDays = loanDays > 0 ? loanDays : 14;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.status = status;
        this.fineAmount = 0.0;
    }

    public double calculateFine() {
        if (status == TransactionStatus.REQUESTED || status == TransactionStatus.REJECTED) {
            return 0.0;
        }
        if (status == TransactionStatus.RETURNED) {
            return fineAmount;
        }
        return FineCalculator.calculateFine(dueDate, returnDate);
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getUserId() {
        return userId;
    }

    public String getBookId() {
        return bookId;
    }

    public int getLoanDays() {
        return loanDays;
    }

    public void setLoanDays(int loanDays) {
        this.loanDays = loanDays;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDate issueDate) {
        this.issueDate = issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public double getFineAmount() {
        return fineAmount;
    }

    public void setFineAmount(double fineAmount) {
        this.fineAmount = fineAmount;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }
}
