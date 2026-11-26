package com.niet.dlms.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Computes overdue fines based on the institutional daily tariff rate (Rs. 5.00/day).
 */
public class FineCalculator {
    private static final double DAILY_FINE_RATE = 5.0;

    private FineCalculator() {
    }

    public static double calculateFine(LocalDate dueDate, LocalDate returnDate) {
        LocalDate actualReturn = (returnDate != null) ? returnDate : LocalDate.now();
        if (dueDate != null && actualReturn.isAfter(dueDate)) {
            long overdueDays = ChronoUnit.DAYS.between(dueDate, actualReturn);
            return overdueDays * DAILY_FINE_RATE;
        }
        return 0.0;
    }
}
