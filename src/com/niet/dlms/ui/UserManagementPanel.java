package com.niet.dlms.ui;

import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.StudentUser;
import com.niet.dlms.model.User;
import com.niet.dlms.persistence.DataPersistenceManager;
import com.niet.dlms.service.TransactionService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Admin panel for viewing registered users and creating new Student IDs.
 */
public class UserManagementPanel extends JPanel implements Refreshable {
    private final LibraryStore store;
    private final TransactionService transactionService;
    private final DefaultTableModel tableModel;

    public UserManagementPanel(LibraryStore store, TransactionService transactionService) {
        this.store = store;
        this.transactionService = transactionService;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_BASE);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        Theme.RoundedPanel topBar = new Theme.RoundedPanel(14, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        topBar.setLayout(new BorderLayout(10, 0));
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        JLabel title = new JLabel("Registered Users & Student IDs");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        topBar.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        Theme.SoftButton createStudentBtn = new Theme.SoftButton(
                "+ Create Student ID", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
        createStudentBtn.addActionListener(e -> handleCreateStudent());
        actions.add(createStudentBtn);
        topBar.add(actions, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        String[] columns = {"User ID", "Username", "Full Name", "Role", "Fine Counter (Rs.)"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable userTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(userTable);
        Theme.styleTable(userTable, scrollPane);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    private void handleCreateStudent() {
        String suggestedId = generateNextStudentId();
        JTextField userIdField = new JTextField(suggestedId, 16);
        JTextField fullNameField = new JTextField(16);
        JTextField usernameField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(form, gbc, 0, "Student ID:", userIdField);
        addFormRow(form, gbc, 1, "Full Name:", fullNameField);
        addFormRow(form, gbc, 2, "Username:", usernameField);
        addFormRow(form, gbc, 3, "Password:", passwordField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Create New Student ID", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String userId = userIdField.getText().trim();
        String fullName = fullNameField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (userId.isEmpty() || fullName.isEmpty() || username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required to create a student account.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (store.getUsersMap().containsKey(userId)) {
            JOptionPane.showMessageDialog(this, "Student ID \"" + userId + "\" already exists.",
                    "Duplicate ID", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean usernameExists = store.getUsersMap().values().stream()
                .anyMatch(u -> u.getUsername().equalsIgnoreCase(username));
        if (usernameExists) {
            JOptionPane.showMessageDialog(this, "Username \"" + username + "\" is already taken.",
                    "Duplicate Username", JOptionPane.WARNING_MESSAGE);
            return;
        }

        StudentUser newStudent = new StudentUser(userId, username, password, fullName);
        store.getUsersMap().put(userId, newStudent);
        try {
            DataPersistenceManager.saveState(store);
        } catch (IOException ignored) {
            // Non-fatal in-memory fallback
        }

        refresh();
        JOptionPane.showMessageDialog(this,
                "Created student account:\nID: " + userId + "\nUsername: " + username,
                "Student Created", JOptionPane.INFORMATION_MESSAGE);
    }

    private String generateNextStudentId() {
        int nextNum = 2001 + store.getUsersMap().size();
        while (store.getUsersMap().containsKey("USR-" + nextNum)) {
            nextNum++;
        }
        return "USR-" + nextNum;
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
        for (User u : store.getUsersMap().values()) {
            String fineText = (u instanceof StudentUser)
                    ? String.format("%.2f", transactionService.getStudentFineCounter(u.getUserId()))
                    : "-";
            tableModel.addRow(new Object[]{
                    u.getUserId(), u.getUsername(), u.getFullName(), u.getRole(), fineText
            });
        }
    }
}
