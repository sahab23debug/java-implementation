package com.niet.dlms.ui;

import com.niet.dlms.exception.BookUnavailableException;
import com.niet.dlms.exception.BorrowingLimitExceededException;
import com.niet.dlms.model.Book;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.StudentUser;
import com.niet.dlms.model.Transaction;
import com.niet.dlms.model.TransactionStatus;
import com.niet.dlms.model.User;
import com.niet.dlms.model.UserRole;
import com.niet.dlms.service.TransactionService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Renders issue requests, request ID search, admin approvals, multi-select batch actions, returns, and fine counters.
 */
public class TransactionPanel extends JPanel implements Refreshable {
    private static final Color APPROVE_BG = new Color(52, 138, 96);
    private static final Color APPROVE_HOVER = new Color(64, 160, 112);
    private static final Color REJECT_BG = new Color(165, 68, 76);
    private static final Color REJECT_HOVER = new Color(190, 82, 90);

    private final LibraryStore store;
    private final TransactionService transactionService;
    private final User currentUser;
    private final Runnable onTransactionChanged;
    private final DefaultTableModel tableModel;
    private final JTable txTable;
    private final JLabel fineCounterLabel;
    private final JTextField requestSearchField;

    public TransactionPanel(LibraryStore store, TransactionService transactionService,
                            User currentUser, Runnable onTransactionChanged) {
        this.store = store;
        this.transactionService = transactionService;
        this.currentUser = currentUser;
        this.onTransactionChanged = onTransactionChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_BASE);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        Theme.RoundedPanel topBar = new Theme.RoundedPanel(14, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        topBar.setLayout(new BorderLayout(10, 0));
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JPanel leftInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 4));
        leftInfo.setOpaque(false);
        JLabel title = new JLabel("Issue & Return Workflow");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        leftInfo.add(title);

        fineCounterLabel = new JLabel();
        fineCounterLabel.setFont(Theme.FONT_SUBTITLE);
        fineCounterLabel.setForeground(new Color(248, 196, 113));
        leftInfo.add(fineCounterLabel);

        JLabel searchLbl = new JLabel("Request ID:");
        searchLbl.setFont(Theme.FONT_BODY);
        searchLbl.setForeground(Theme.TEXT_MUTED);
        requestSearchField = new JTextField(10);
        Theme.styleInput(requestSearchField);
        requestSearchField.addActionListener(e -> refresh());
        Theme.SoftButton searchBtn = new Theme.SoftButton("Find", Theme.NAV_IDLE, Theme.NAV_HOVER, 10);
        searchBtn.addActionListener(e -> refresh());
        leftInfo.add(searchLbl);
        leftInfo.add(requestSearchField);
        leftInfo.add(searchBtn);

        topBar.add(leftInfo, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);

        if (currentUser.getRole() == UserRole.ADMIN) {
            Theme.SoftButton approveBtn = new Theme.SoftButton("Approve Request", APPROVE_BG, APPROVE_HOVER, 10);
            approveBtn.addActionListener(e -> handleApprove());

            Theme.SoftButton rejectBtn = new Theme.SoftButton("Reject Request", REJECT_BG, REJECT_HOVER, 10);
            rejectBtn.addActionListener(e -> handleReject());

            actions.add(approveBtn);
            actions.add(rejectBtn);
        }

        Theme.SoftButton returnBtn = new Theme.SoftButton("Return Book", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
        returnBtn.addActionListener(e -> handleReturn());
        actions.add(returnBtn);

        topBar.add(actions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        String[] columns = {
                "Transaction ID", "User ID", "Book", "Time Limit",
                "Issue Date", "Due Date", "Return Date", "Fine (Rs.)", "Status"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        txTable = new JTable(tableModel);
        txTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scrollPane = new JScrollPane(txTable);
        Theme.styleTable(txTable, scrollPane);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    private void handleApprove() {
        List<String> txIds = getSelectedTransactionIds();
        if (txIds.isEmpty()) {
            return;
        }

        int approvedCount = 0;
        List<String> errors = new ArrayList<>();
        for (String txId : txIds) {
            Transaction tx = findTx(txId);
            if (tx == null || tx.getStatus() != TransactionStatus.REQUESTED) {
                errors.add(txId + ": not in REQUESTED status.");
                continue;
            }
            try {
                transactionService.approveRequest(txId);
                approvedCount++;
            } catch (BookUnavailableException | BorrowingLimitExceededException ex) {
                errors.add(txId + ": " + ex.getMessage());
            }
        }

        refresh();
        notifyParent();

        if (!errors.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Approved: " + approvedCount + "\nIssues:\n" + String.join("\n", errors),
                    "Approval Summary", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Approved " + approvedCount + " request(s).",
                    "Approved", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void handleReject() {
        List<String> txIds = getSelectedTransactionIds();
        if (txIds.isEmpty()) {
            return;
        }

        int rejectedCount = 0;
        for (String txId : txIds) {
            Transaction tx = findTx(txId);
            if (tx != null && tx.getStatus() == TransactionStatus.REQUESTED) {
                transactionService.rejectRequest(txId);
                rejectedCount++;
            }
        }

        refresh();
        notifyParent();
        if (rejectedCount == 0) {
            JOptionPane.showMessageDialog(this, "Select one or more REQUESTED transactions to reject.",
                    "Invalid Selection", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleReturn() {
        List<String> txIds = getSelectedTransactionIds();
        if (txIds.isEmpty()) {
            return;
        }

        List<Transaction> returnable = new ArrayList<>();
        for (String txId : txIds) {
            Transaction tx = findTx(txId);
            if (tx != null && (tx.getStatus() == TransactionStatus.ISSUED || tx.getStatus() == TransactionStatus.OVERDUE)) {
                returnable.add(tx);
            }
        }

        if (returnable.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select one or more ISSUED or OVERDUE transactions to return.",
                    "Invalid Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String dateInput = JOptionPane.showInputDialog(
                this,
                "Returning " + returnable.size() + " book(s).\nEnter Return Date (YYYY-MM-DD):",
                LocalDate.now().toString());
        if (dateInput == null) {
            return;
        }

        LocalDate returnDate;
        try {
            returnDate = LocalDate.parse(dateInput.trim());
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use YYYY-MM-DD.",
                    "Date Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double totalFine = 0.0;
        for (Transaction tx : returnable) {
            totalFine += transactionService.returnBook(tx.getTransactionId(), returnDate);
        }

        refresh();
        notifyParent();

        if (totalFine > 0.0) {
            JOptionPane.showMessageDialog(this,
                    String.format("Returned %d book(s). Total overdue fine charged: Rs. %.2f",
                            returnable.size(), totalFine),
                    "Overdue Fine Applied", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Returned " + returnable.size() + " book(s) within time limit. Issue(s) completed with Rs. 0.00 fine.",
                    "Issue Completed", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private List<String> getSelectedTransactionIds() {
        int[] rows = txTable.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(this, "Please select one or more transaction rows (Ctrl/Shift+Click).",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return List.of();
        }
        List<String> ids = new ArrayList<>();
        for (int row : rows) {
            ids.add(String.valueOf(tableModel.getValueAt(row, 0)));
        }
        return ids;
    }

    private Transaction findTx(String txId) {
        return store.getTransactions().stream()
                .filter(t -> t.getTransactionId().equals(txId))
                .findFirst()
                .orElse(null);
    }

    private void notifyParent() {
        if (onTransactionChanged != null) {
            onTransactionChanged.run();
        }
    }

    @Override
    public void refresh() {
        tableModel.setRowCount(0);
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (currentUser instanceof StudentUser) {
            double myFine = transactionService.getStudentFineCounter(currentUser.getUserId());
            fineCounterLabel.setText(String.format("My Fine Counter: Rs. %.2f", myFine));
        } else {
            double totalFines = transactionService.calculateTotalOutstandingFines();
            fineCounterLabel.setText(String.format("Total Student Fines: Rs. %.2f", totalFines));
        }

        String query = requestSearchField != null ? requestSearchField.getText().trim().toLowerCase() : "";

        for (Transaction tx : store.getTransactions()) {
            if (!isAdmin && !tx.getUserId().equals(currentUser.getUserId())) {
                continue;
            }
            if (!query.isEmpty() && !tx.getTransactionId().toLowerCase().contains(query)) {
                continue;
            }
            Book book = store.getBooksMap().get(tx.getBookId());
            String bookLabel = book != null ? tx.getBookId() + " - " + book.getTitle() : tx.getBookId();
            tableModel.addRow(new Object[]{
                    tx.getTransactionId(),
                    tx.getUserId(),
                    bookLabel,
                    tx.getLoanDays() + " days",
                    tx.getIssueDate() != null ? tx.getIssueDate() : "-",
                    tx.getDueDate() != null ? tx.getDueDate() : "-",
                    tx.getReturnDate() != null ? tx.getReturnDate() : "-",
                    String.format("%.2f", tx.calculateFine()),
                    tx.getStatus()
            });
        }
    }
}
