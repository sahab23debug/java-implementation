package com.niet.dlms.model;

import java.util.List;

/**
 * Student borrower with catalog browsing, digital hub access, borrowing limit (3 books), and a fine counter.
 */
public class StudentUser extends User {
    private static final long serialVersionUID = 1L;
    public static final int MAX_BORROW_LIMIT = 3;

    private double fineBalance;

    public StudentUser(String userId, String username, String passwordHash, String fullName) {
        super(userId, username, passwordHash, fullName, UserRole.STUDENT);
        this.fineBalance = 0.0;
    }

    public double getFineBalance() {
        return fineBalance;
    }

    public void addFine(double amount) {
        if (amount > 0) {
            this.fineBalance += amount;
        }
    }

    public void payFine(double amount) {
        if (amount > 0) {
            this.fineBalance = Math.max(0.0, this.fineBalance - amount);
        }
    }

    @Override
    public boolean canPerformAction(ActionType action) {
        return action == ActionType.ISSUE_BOOK || action == ActionType.RETURN_BOOK;
    }

    @Override
    public List<String> getPermittedNavigations() {
        return List.of("Dashboard", "Book Catalog", "Issue/Return", "Digital Hub");
    }
}
