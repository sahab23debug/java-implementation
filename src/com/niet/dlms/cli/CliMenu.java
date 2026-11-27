package com.niet.dlms.cli;

import com.niet.dlms.exception.BookUnavailableException;
import com.niet.dlms.exception.BorrowingLimitExceededException;
import com.niet.dlms.model.Book;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.Transaction;
import com.niet.dlms.model.User;
import com.niet.dlms.model.UserRole;
import com.niet.dlms.service.AuthenticationService;
import com.niet.dlms.service.InventoryService;
import com.niet.dlms.service.TransactionService;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Menu-driven Command Line Interface (CLI) for DLMS backed by LibraryStore.
 */
public class CliMenu {
    private final LibraryStore store;
    private final AuthenticationService authService;
    private final InventoryService inventoryService;
    private final TransactionService transactionService;

    public CliMenu(LibraryStore store) {
        this.store = store;
        this.authService = new AuthenticationService(store);
        this.inventoryService = new InventoryService(store);
        this.transactionService = new TransactionService(store);
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== DLMS - Digital Library Management System (CLI) ===");
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();

        Optional<User> auth = authService.authenticate(username, password);
        if (auth.isEmpty()) {
            System.out.println("Authentication failed. Exiting.");
            return;
        }

        User user = auth.get();
        System.out.println("Welcome, " + user.getFullName() + " (" + user.getRole() + ")");

        boolean running = true;
        while (running) {
            System.out.println("\n1. Search Catalog\n2. Request Issue\n3. Approve Request (Admin)\n4. Return Book\n5. Export catalog_report.csv\n0. Exit");
            System.out.print("Choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> {
                    System.out.print("Search query (blank for all): ");
                    String q = scanner.nextLine();
                    List<Book> results = inventoryService.searchCatalog(q, "All");
                    results.forEach(b -> System.out.printf("%s | %s | %s | Avail: %d/%d%n",
                            b.getBookId(), b.getTitle(), b.getAuthor(), b.getAvailableCopies(), b.getTotalCopies()));
                }
                case "2" -> {
                    System.out.print("Book ID: ");
                    String bookId = scanner.nextLine().trim();
                    System.out.print("Loan days (default 14): ");
                    String daysStr = scanner.nextLine().trim();
                    int days = daysStr.isEmpty() ? 14 : Integer.parseInt(daysStr);
                    try {
                        Transaction tx = transactionService.requestIssue(user.getUserId(), bookId, days);
                        System.out.println("Submitted request: " + tx.getTransactionId());
                    } catch (BookUnavailableException | BorrowingLimitExceededException ex) {
                        System.out.println("Rejected: " + ex.getMessage());
                    }
                }
                case "3" -> {
                    if (user.getRole() != UserRole.ADMIN) {
                        System.out.println("Admin privileges required.");
                        break;
                    }
                    System.out.print("Request ID to approve: ");
                    String txId = scanner.nextLine().trim();
                    try {
                        transactionService.approveRequest(txId);
                        System.out.println("Approved " + txId);
                    } catch (BookUnavailableException | BorrowingLimitExceededException ex) {
                        System.out.println("Blocked: " + ex.getMessage());
                    }
                }
                case "4" -> {
                    System.out.print("Transaction ID to return: ");
                    String txId = scanner.nextLine().trim();
                    double fine = transactionService.returnBook(txId, LocalDate.now());
                    System.out.printf("Returned. Fine: Rs. %.2f%n", fine);
                }
                case "5" -> exportCsv();
                case "0" -> running = false;
                default -> System.out.println("Invalid option.");
            }
        }scanner.close();
    }

    private void exportCsv() {
        try (PrintWriter pw = new PrintWriter(new FileWriter("catalog_report.csv"))) {
            pw.println("Book ID,Title,Author,Category,ISBN,Total Copies,Available Copies");
            for (Book b : store.getBooksMap().values()) {
                pw.printf("%s,%s,%s,%s,%s,%d,%d%n",
                        b.getBookId(), b.getTitle(), b.getAuthor(), b.getCategory(),
                        b.getIsbn(), b.getTotalCopies(), b.getAvailableCopies());
            }
            System.out.println("Exported catalog_report.csv");
        } catch (IOException ex) {
            System.out.println("Export failed: " + ex.getMessage());
        }
    }
}
