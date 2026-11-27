package com.niet.dlms.ui;

import com.niet.dlms.model.Book;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.Transaction;
import com.niet.dlms.service.InventoryService;
import com.niet.dlms.service.TransactionService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Generates catalog summaries and exports formatted CSV reports (catalog_report.csv).
 */
public class ReportsPanel extends JPanel implements Refreshable {
    private static final String DEFAULT_CSV_FILE = "catalog_report.csv";

    private final LibraryStore store;
    private final InventoryService inventoryService;
    private final TransactionService transactionService;
    private final DefaultTableModel tableModel;
    private final JLabel summaryLabel;

    public ReportsPanel(LibraryStore store, InventoryService inventoryService, TransactionService transactionService) {
        this.store = store;
        this.inventoryService = inventoryService;
        this.transactionService = transactionService;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_BASE);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        Theme.RoundedPanel topBar = new Theme.RoundedPanel(14, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        topBar.setLayout(new BorderLayout(10, 0));
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        left.setOpaque(false);
        JLabel title = new JLabel("Library Reports & CSV Export");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        summaryLabel = new JLabel();
        summaryLabel.setFont(Theme.FONT_BODY);
        summaryLabel.setForeground(Theme.TEXT_MUTED);
        left.add(title);
        left.add(summaryLabel);
        topBar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        right.setOpaque(false);
        Theme.SoftButton exportBtn = new Theme.SoftButton("Export catalog_report.csv", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
        exportBtn.addActionListener(e -> exportCatalogToCsv());
        right.add(exportBtn);
        topBar.add(right, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        String[] columns = {"Book ID", "Title", "Author", "Category", "ISBN", "Total Copies", "Available Copies"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable reportTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(reportTable);
        Theme.styleTable(reportTable, scrollPane);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    private void exportCatalogToCsv() {
        File outFile = new File(DEFAULT_CSV_FILE);
        try (PrintWriter writer = new PrintWriter(new FileWriter(outFile))) {
            writer.println("Book ID,Title,Author,Category,ISBN,Total Copies,Available Copies");
            for (Book b : store.getBooksMap().values()) {
                writer.printf("%s,%s,%s,%s,%s,%d,%d%n",
                        csvEscape(b.getBookId()),
                        csvEscape(b.getTitle()),
                        csvEscape(b.getAuthor()),
                        csvEscape(b.getCategory()),
                        csvEscape(b.getIsbn()),
                        b.getTotalCopies(),
                        b.getAvailableCopies());
            }
            JOptionPane.showMessageDialog(this,
                    "Catalog report exported successfully to:\n" + outFile.getAbsolutePath(),
                    "CSV Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Failed to export CSV: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    @Override
    public void refresh() {
        tableModel.setRowCount(0);
        List<Book> books = inventoryService.searchCatalog("", "All");
        for (Book b : books) {
            tableModel.addRow(new Object[]{
                    b.getBookId(), b.getTitle(), b.getAuthor(), b.getCategory(),
                    b.getIsbn(), b.getTotalCopies(), b.getAvailableCopies()
            });
        }
        int txCount = store.getTransactions().size();
        double fines = transactionService.calculateTotalOutstandingFines();
        summaryLabel.setText(String.format("Titles: %d  |  Transactions: %d  |  Outstanding Fines: Rs. %.2f",
                books.size(), txCount, fines));
    }
}
