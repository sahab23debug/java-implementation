package com.niet.dlms.service;

import com.niet.dlms.exception.BookUnavailableException;
import com.niet.dlms.exception.BorrowingLimitExceededException;
import com.niet.dlms.model.Book;
import com.niet.dlms.model.FineRecord;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.StudentUser;
import com.niet.dlms.model.Transaction;
import com.niet.dlms.model.TransactionStatus;
import com.niet.dlms.model.User;
import com.niet.dlms.persistence.DataPersistenceManager;
import java.io.IOException;
import java.time.LocalDate;

/**
 * Coordinates book issue requests, admin approvals, returns, and student fine counters.
 */
public class TransactionService {
    public static final int DEFAULT_LOAN_DAYS = 14;
    private final LibraryStore store;

    public TransactionService(LibraryStore store) {
        this.store = store;
    }

    public Transaction requestIssue(String userId, String bookId, int loanDays)
            throws BookUnavailableException, BorrowingLimitExceededException {
        Book book = store.getBooksMap().get(bookId);
        if (book == null || book.getAvailableCopies() <= 0) {
            throw new BookUnavailableException(
                    "Issue request rejected on the spot: no available copies for this book.");
        }

        long pendingRequestsForBook = store.getTransactions().stream()
                .filter(t -> t.getBookId().equals(bookId) && t.getStatus() == TransactionStatus.REQUESTED)
                .count();
        if (pendingRequestsForBook >= book.getAvailableCopies()) {
            throw new BookUnavailableException(
                    "Issue request rejected on the spot: requests (" + (pendingRequestsForBook + 1)
                            + ") exceed available quantity (" + book.getAvailableCopies()
                            + ") for \"" + book.getTitle() + "\".");
        }

        boolean alreadyRequestedOrIssued = store.getTransactions().stream()
                .anyMatch(t -> t.getUserId().equals(userId)
                        && t.getBookId().equals(bookId)
                        && (t.getStatus() == TransactionStatus.REQUESTED
                        || t.getStatus() == TransactionStatus.ISSUED
                        || t.getStatus() == TransactionStatus.OVERDUE));
        if (alreadyRequestedOrIssued) {
            throw new BorrowingLimitExceededException("You already have an active request or issue for this book.");
        }

        long activeOrPendingCount = countActiveAndRequested(userId);
        if (activeOrPendingCount >= StudentUser.MAX_BORROW_LIMIT) {
            throw new BorrowingLimitExceededException(
                    "Borrowing limit exceeded (max " + StudentUser.MAX_BORROW_LIMIT + " active or requested books).");
        }

        int validDays = loanDays > 0 ? loanDays : DEFAULT_LOAN_DAYS;
        String txId = generateNextTransactionId();
        Transaction tx = new Transaction(txId, userId, bookId, validDays, null, null, TransactionStatus.REQUESTED);
        store.getTransactions().add(tx);
        persistQuietly();
        return tx;
    }

    public void approveRequest(String transactionId)
            throws BookUnavailableException, BorrowingLimitExceededException {
        Transaction tx = findTransaction(transactionId);
        if (tx == null || tx.getStatus() != TransactionStatus.REQUESTED) {
            return;
        }

        Book book = store.getBooksMap().get(tx.getBookId());
        if (book == null || book.getAvailableCopies() <= 0) {
            throw new BookUnavailableException("Cannot approve: no physical copies available.");
        }

        long currentlyIssued = store.getTransactions().stream()
                .filter(t -> t.getUserId().equals(tx.getUserId())
                        && (t.getStatus() == TransactionStatus.ISSUED || t.getStatus() == TransactionStatus.OVERDUE))
                .count();
        if (currentlyIssued >= StudentUser.MAX_BORROW_LIMIT) {
            throw new BorrowingLimitExceededException(
                    "Cannot approve: student already holds " + StudentUser.MAX_BORROW_LIMIT + " issued books.");
        }

        if (!book.issueCopy()) {
            throw new BookUnavailableException("Cannot approve: no physical copies available.");
        }

        LocalDate today = LocalDate.now();
        int days = tx.getLoanDays() > 0 ? tx.getLoanDays() : DEFAULT_LOAN_DAYS;
        tx.setIssueDate(today);
        tx.setDueDate(today.plusDays(days));
        tx.setStatus(TransactionStatus.ISSUED);
        persistQuietly();
    }

    public void rejectRequest(String transactionId) {
        Transaction tx = findTransaction(transactionId);
        if (tx != null && tx.getStatus() == TransactionStatus.REQUESTED) {
            tx.setStatus(TransactionStatus.REJECTED);
            persistQuietly();
        }
    }

    public double returnBook(String transactionId, LocalDate returnDate) {
        Transaction tx = findTransaction(transactionId);
        if (tx == null || (tx.getStatus() != TransactionStatus.ISSUED && tx.getStatus() != TransactionStatus.OVERDUE)) {
            return 0.0;
        }

        LocalDate actualReturn = returnDate != null ? returnDate : LocalDate.now();
        double fine = FineCalculator.calculateFine(tx.getDueDate(), actualReturn);

        tx.setReturnDate(actualReturn);
        tx.setFineAmount(fine);
        tx.setStatus(TransactionStatus.RETURNED);

        Book book = store.getBooksMap().get(tx.getBookId());
        if (book != null) {
            book.returnCopy();
        }

        if (fine > 0.0) {
            String fineId = "FN-" + (1001 + store.getFineRecords().size());
            store.getFineRecords().add(new FineRecord(fineId, tx.getTransactionId(), tx.getUserId(), fine, actualReturn));
            User user = store.getUsersMap().get(tx.getUserId());
            if (user instanceof StudentUser) {
                ((StudentUser) user).addFine(fine);
            }
        }

        persistQuietly();
        return fine;
    }

    public double getStudentFineCounter(String userId) {
        User user = store.getUsersMap().get(userId);
        double recordedFine = (user instanceof StudentUser) ? ((StudentUser) user).getFineBalance() : 0.0;
        double accruingFine = store.getTransactions().stream()
                .filter(t -> t.getUserId().equals(userId)
                        && (t.getStatus() == TransactionStatus.ISSUED || t.getStatus() == TransactionStatus.OVERDUE))
                .mapToDouble(Transaction::calculateFine)
                .sum();
        return recordedFine + accruingFine;
    }

    public double calculateTotalOutstandingFines() {
        double recorded = store.getUsersMap().values().stream()
                .filter(u -> u instanceof StudentUser)
                .mapToDouble(u -> ((StudentUser) u).getFineBalance())
                .sum();
        double accruing = store.getTransactions().stream()
                .filter(t -> t.getStatus() == TransactionStatus.ISSUED || t.getStatus() == TransactionStatus.OVERDUE)
                .mapToDouble(Transaction::calculateFine)
                .sum();
        return recorded + accruing;
    }

    private long countActiveAndRequested(String userId) {
        return store.getTransactions().stream()
                .filter(t -> t.getUserId().equals(userId)
                        && (t.getStatus() == TransactionStatus.REQUESTED
                        || t.getStatus() == TransactionStatus.ISSUED
                        || t.getStatus() == TransactionStatus.OVERDUE))
                .count();
    }

    private Transaction findTransaction(String transactionId) {
        return store.getTransactions().stream()
                .filter(t -> t.getTransactionId().equals(transactionId))
                .findFirst()
                .orElse(null);
    }

    private String generateNextTransactionId() {
        int nextNum = 5001 + store.getTransactions().size();
        return "TR-" + nextNum;
    }

    private void persistQuietly() {
        try {
            DataPersistenceManager.saveState(store);
        } catch (IOException ignored) {
            // Persistence errors are non-fatal for in-memory session state
        }
    }
}
