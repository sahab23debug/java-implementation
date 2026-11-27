package com.niet.dlms.ui;

import com.niet.dlms.exception.BookUnavailableException;
import com.niet.dlms.exception.BorrowingLimitExceededException;
import com.niet.dlms.exception.ReferentialIntegrityException;
import com.niet.dlms.model.ActionType;
import com.niet.dlms.model.Book;
import com.niet.dlms.model.Transaction;
import com.niet.dlms.model.User;
import com.niet.dlms.service.InventoryService;
import com.niet.dlms.service.TransactionService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Polymorphic catalog view displaying books with quantity, multi-select, and role actions.
 */
public class BookCatalogPanel extends JPanel implements Refreshable {
    private static final Color DANGER_BG = new Color(165, 68, 76);
    private static final Color DANGER_HOVER = new Color(190, 82, 90);

    private final InventoryService inventoryService;
    private final TransactionService transactionService;
    private final User currentUser;
    private final Runnable onCatalogChanged;
    private final JTextField searchField;
    private final JComboBox<String> categoryFilter;
    private final JComboBox<String> sortCombo;
    private final DefaultTableModel tableModel;
    private final JTable catalogTable;

    public BookCatalogPanel(InventoryService inventoryService, TransactionService transactionService,
                            User currentUser, Runnable onCatalogChanged) {
        this.inventoryService = inventoryService;
        this.transactionService = transactionService;
        this.currentUser = currentUser;
        this.onCatalogChanged = onCatalogChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_BASE);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));

        Theme.RoundedPanel topBar = new Theme.RoundedPanel(14, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        topBar.setLayout(new BorderLayout(10, 0));
        topBar.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JPanel searchGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        searchGroup.setOpaque(false);
        JLabel searchLabel = new JLabel("Quick Search");
        searchLabel.setFont(Theme.FONT_SUBTITLE);
        searchLabel.setForeground(Theme.TEXT_MUTED);
        searchField = new JTextField(14);
        Theme.styleInput(searchField);
        categoryFilter = new JComboBox<>(new String[]{"All", "Java Programming", "Software Engineering"});
        sortCombo = new JComboBox<>(new String[]{"Sort: Title", "Sort: Author", "Sort: Book ID", "Sort: Available"});
        categoryFilter.addActionListener(e -> refresh());
        sortCombo.addActionListener(e -> refresh());

        Theme.SoftButton searchBtn = new Theme.SoftButton("Search", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
        searchBtn.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());

        searchGroup.add(searchLabel);
        searchGroup.add(searchField);
        searchGroup.add(categoryFilter);
        searchGroup.add(sortCombo);
        searchGroup.add(searchBtn);
        topBar.add(searchGroup, BorderLayout.WEST);

        JPanel roleActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        roleActions.setOpaque(false);

        if (currentUser != null && currentUser.canPerformAction(ActionType.MANAGE_BOOKS)) {
            Theme.SoftButton addBtn = new Theme.SoftButton("+ Add Book", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
            addBtn.addActionListener(e -> handleAddBook());

            Theme.SoftButton removeBtn = new Theme.SoftButton("Remove Selected", DANGER_BG, DANGER_HOVER, 10);
            removeBtn.addActionListener(e -> handleRemoveSelectedBooks());

            roleActions.add(addBtn);
            roleActions.add(removeBtn);
        } else if (currentUser != null && currentUser.canPerformAction(ActionType.ISSUE_BOOK)) {
            Theme.SoftButton requestBtn = new Theme.SoftButton("Request Issue", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
            requestBtn.addActionListener(e -> handleRequestIssues());
            roleActions.add(requestBtn);
        }

        topBar.add(roleActions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        String[] columns = {"Book ID", "Title", "Author", "Category", "ISBN", "Qty (Avail/Total)", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        catalogTable = new JTable(tableModel);
        catalogTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scrollPane = new JScrollPane(catalogTable);
        Theme.styleTable(catalogTable, scrollPane);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    private void handleRequestIssues() {
        int[] selectedRows = catalogTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Select one or more books (Ctrl/Shift+Click) to request.",
                    "No Books Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String daysInput = JOptionPane.showInputDialog(
                this,
                "Requesting " + selectedRows.length + " book(s).\nEnter loan time limit in days (e.g., 7 or 14):",
                String.valueOf(TransactionService.DEFAULT_LOAN_DAYS));
        if (daysInput == null) {
            return;
        }

        int loanDays;
        try {
            loanDays = Integer.parseInt(daysInput.trim());
            if (loanDays <= 0 || loanDays > 90) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number of days between 1 and 90.",
                    "Invalid Time Limit", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<String> succeeded = new ArrayList<>();
        List<String> rejected = new ArrayList<>();

        for (int row : selectedRows) {
            String bookId = String.valueOf(tableModel.getValueAt(row, 0));
            String title = String.valueOf(tableModel.getValueAt(row, 1));
            try {
                Transaction tx = transactionService.requestIssue(currentUser.getUserId(), bookId, loanDays);
                succeeded.add(tx.getTransactionId() + ": " + title + " (" + loanDays + " days)");
            } catch (BookUnavailableException | BorrowingLimitExceededException ex) {
                rejected.add(title + " — " + ex.getMessage());
            }
        }

        StringBuilder summary = new StringBuilder();
        if (!succeeded.isEmpty()) {
            summary.append("Submitted (waiting for admin approval):\n");
            succeeded.forEach(s -> summary.append("  • ").append(s).append("\n"));
        }
        if (!rejected.isEmpty()) {
            if (!succeeded.isEmpty()) {
                summary.append("\n");
            }
            summary.append("Rejected on the spot:\n");
            rejected.forEach(r -> summary.append("  • ").append(r).append("\n"));
        }

        JOptionPane.showMessageDialog(
                this,
                summary.toString().trim(),
                rejected.isEmpty() ? "Requests Submitted" : "Issue Request Summary",
                rejected.isEmpty() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);

        if (onCatalogChanged != null) {
            onCatalogChanged.run();
        }
    }

    private void handleAddBook() {
        JTextField titleField = new JTextField(18);
        JTextField authorField = new JTextField(18);
        JTextField categoryField = new JTextField(18);
        JTextField isbnField = new JTextField(18);
        JTextField copiesField = new JTextField("1", 6);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(form, gbc, 0, "Title:", titleField);
        addFormRow(form, gbc, 1, "Author:", authorField);
        addFormRow(form, gbc, 2, "Category:", categoryField);
        addFormRow(form, gbc, 3, "ISBN:", isbnField);
        addFormRow(form, gbc, 4, "Quantity (Total Copies):", copiesField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Add New Book to Catalog", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String title = titleField.getText().trim();
        String author = authorField.getText().trim();
        String category = categoryField.getText().trim();
        String isbn = isbnField.getText().trim();
        if (title.isEmpty() || author.isEmpty() || category.isEmpty() || isbn.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All book fields are required.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int copies;
        try {
            copies = Integer.parseInt(copiesField.getText().trim());
            if (copies <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity must be a positive whole number.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String bookId = inventoryService.generateNextBookId();
        inventoryService.addBook(new Book(bookId, title, author, category, isbn, copies));
        refresh();
        if (onCatalogChanged != null) {
            onCatalogChanged.run();
        }
    }

    private void handleRemoveSelectedBooks() {
        int[] selectedRows = catalogTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Please select one or more books (Ctrl/Shift+Click) to remove.",
                    "No Books Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove " + selectedRows.length + " selected book(s) from the catalog?",
                "Confirm Removal",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        List<String> bookIds = new ArrayList<>();
        for (int row : selectedRows) {
            bookIds.add(String.valueOf(tableModel.getValueAt(row, 0)));
        }

        List<String> blocked = new ArrayList<>();
        for (String bookId : bookIds) {
            try {
                inventoryService.removeBook(bookId);
            } catch (ReferentialIntegrityException ex) {
                blocked.add(ex.getMessage());
            }
        }

        refresh();
        if (onCatalogChanged != null) {
            onCatalogChanged.run();
        }

        if (!blocked.isEmpty()) {
            JOptionPane.showMessageDialog(this, String.join("\n", blocked),
                    "Some Removals Blocked", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(new JLabel(labelText), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(field, gbc);
    }

    @Override
    public void refresh() {
        tableModel.setRowCount(0);
        String selectedCategory = categoryFilter != null
                ? String.valueOf(categoryFilter.getSelectedItem())
                : "All";
        List<Book> books = new ArrayList<>(inventoryService.searchCatalog(searchField.getText(), selectedCategory));

        String sortOption = sortCombo != null ? String.valueOf(sortCombo.getSelectedItem()) : "Sort: Title";
        switch (sortOption) {
            case "Sort: Author" -> books.sort(Comparator.comparing(Book::getAuthor));
            case "Sort: Book ID" -> books.sort(Comparator.comparing(Book::getBookId));
            case "Sort: Available" -> books.sort(Comparator.comparingInt(Book::getAvailableCopies).reversed());
            default -> books.sort(Comparator.comparing(Book::getTitle));
        }

        for (Book b : books) {
            String qty = b.getAvailableCopies() + " / " + b.getTotalCopies();
            String status = b.getAvailableCopies() > 0 ? "AVAILABLE" : "ISSUED";
            tableModel.addRow(new Object[]{
                    b.getBookId(), b.getTitle(), b.getAuthor(), b.getCategory(), b.getIsbn(), qty, status
            });
        }
    }
}
