package com.niet.dlms.service;

import com.niet.dlms.exception.ReferentialIntegrityException;
import com.niet.dlms.model.Book;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.TransactionStatus;
import com.niet.dlms.persistence.DataPersistenceManager;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages book catalog operations, stream-based searching, and referential integrity checks.
 */
public class InventoryService {
    private final LibraryStore store;

    public InventoryService(LibraryStore store) {
        this.store = store;
    }

    public String generateNextBookId() {
        int nextNum = 1001 + store.getBooksMap().size();
        while (store.getBooksMap().containsKey("BK-" + nextNum)) {
            nextNum++;
        }
        return "BK-" + nextNum;
    }

    public void addBook(Book book) {
        store.getBooksMap().put(book.getBookId(), book);
        persistQuietly();
    }

    public void removeBook(String bookId) throws ReferentialIntegrityException {
        Book book = store.getBooksMap().get(bookId);
        if (book == null) {
            return;
        }
        boolean hasActiveIssues = store.getTransactions().stream()
                .anyMatch(t -> t.getBookId().equals(bookId)
                        && (t.getStatus() == TransactionStatus.ISSUED || t.getStatus() == TransactionStatus.OVERDUE));
        boolean hasIssuedCopies = book.getAvailableCopies() < book.getTotalCopies();
        if (hasActiveIssues || hasIssuedCopies) {
            throw new ReferentialIntegrityException(
                    "Cannot remove book '" + book.getTitle() + "' (" + bookId + ") because it is currently issued.");
        }
        store.getBooksMap().remove(bookId);
        persistQuietly();
    }

    public List<Book> searchCatalog(String query, String category) {
        String safeQuery = query == null ? "" : query.trim().toLowerCase();
        String safeCategory = category == null ? "All" : category.trim();

        return store.getBooksMap().values().stream()
                .filter(b -> safeCategory.equalsIgnoreCase("All") || b.getCategory().equalsIgnoreCase(safeCategory))
                .filter(b -> safeQuery.isEmpty()
                        || b.getTitle().toLowerCase().contains(safeQuery)
                        || b.getAuthor().toLowerCase().contains(safeQuery)
                        || b.getIsbn().toLowerCase().contains(safeQuery))
                .sorted(Comparator.comparing(Book::getTitle))
                .collect(Collectors.toList());
    }

    public int getTotalBookCount() {
        return store.getBooksMap().values().stream().mapToInt(Book::getTotalCopies).sum();
    }

    private void persistQuietly() {
        try {
            DataPersistenceManager.saveState(store);
        } catch (IOException ignored) {
            // Persistence errors are non-fatal for in-memory session state
        }
    }
}
