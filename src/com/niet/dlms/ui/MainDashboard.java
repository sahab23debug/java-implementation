package com.niet.dlms.ui;

import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.StudentUser;
import com.niet.dlms.model.TransactionStatus;
import com.niet.dlms.model.User;
import com.niet.dlms.model.UserRole;
import com.niet.dlms.service.InventoryService;
import com.niet.dlms.service.TransactionService;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Main application frame managing role-based sidebar menus and soft CardLayout views.
 */
public class MainDashboard extends JFrame {
    private final User currentUser;
    private final LibraryStore store;
    private final InventoryService inventoryService;
    private final TransactionService transactionService;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, Refreshable> refreshablePanels = new LinkedHashMap<>();

    private JLabel totalBooksValueLabel;
    private JLabel activeIssuesValueLabel;
    private JLabel pendingRequestsValueLabel;
    private JLabel fineCounterValueLabel;

    public MainDashboard(User currentUser, LibraryStore store) {
        this.currentUser = currentUser;
        this.store = store;
        this.inventoryService = new InventoryService(store);
        this.transactionService = new TransactionService(store);

        setTitle("DLMS — Digital Library Management System (" + currentUser.getFullName() + ")");
        setSize(1120, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG_BASE);

        initSidebar();
        initContentCards();
    }

    private void initSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBackground(Theme.BG_SURFACE);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(20, 14, 20, 14)
        ));

        JLabel portalLabel = new JLabel("DLMS Portal");
        portalLabel.setForeground(Theme.TEXT_PRIMARY);
        portalLabel.setFont(Theme.FONT_TITLE);
        portalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(portalLabel);

        JLabel roleLabel = new JLabel(currentUser.getRole() + " • " + currentUser.getFullName());
        roleLabel.setForeground(Theme.TEXT_MUTED);
        roleLabel.setFont(Theme.FONT_BODY);
        roleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(roleLabel);
        sidebar.add(Box.createRigidArea(new Dimension(0, 22)));

        for (String navItem : currentUser.getPermittedNavigations()) {
            Theme.SoftButton navButton = new Theme.SoftButton(navItem, Theme.NAV_IDLE, Theme.NAV_HOVER, 12);
            navButton.setHorizontalAlignment(SwingConstants.LEFT);
            navButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            navButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            navButton.addActionListener(e -> switchCard(navItem));
            sidebar.add(navButton);
            sidebar.add(Box.createRigidArea(new Dimension(0, 8)));
        }

        sidebar.add(Box.createVerticalGlue());
        Theme.SoftButton logoutBtn = new Theme.SoftButton("Logout", Theme.BG_CARD, Theme.NAV_HOVER, 12);
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginFrame(store).setVisible(true);
        });
        sidebar.add(logoutBtn);

        add(sidebar, BorderLayout.WEST);
    }

    private void initContentCards() {
        BookCatalogPanel embeddedCatalog = new BookCatalogPanel(
                inventoryService, transactionService, currentUser, this::refreshMetrics);
        JPanel dashboardHome = createDashboardOverviewPanel(embeddedCatalog);

        BookCatalogPanel catalogPanel = new BookCatalogPanel(
                inventoryService, transactionService, currentUser, this::refreshMetrics);
        TransactionPanel transactionPanel = new TransactionPanel(
                store, transactionService, currentUser, this::refreshMetrics);
        DigitalResourcePanel digitalPanel = new DigitalResourcePanel(store);
        UserManagementPanel usersPanel = new UserManagementPanel(store, transactionService);

        registerCard("Dashboard", dashboardHome, () -> {
            refreshMetrics();
            embeddedCatalog.refresh();
        });
        registerCard("Book Catalog", catalogPanel, catalogPanel);
        registerCard("Issue/Return", transactionPanel, transactionPanel);
        registerCard("Digital Hub", digitalPanel, digitalPanel);
        registerCard("Users Log", usersPanel, usersPanel);
        registerCard("Reports", createPlaceholderPanel("Reports & CSV Export"), null);

        add(contentPanel, BorderLayout.CENTER);
        cardLayout.show(contentPanel, "Dashboard");
    }

    private void registerCard(String name, JPanel panel, Refreshable refreshable) {
        contentPanel.add(panel, name);
        if (refreshable != null) {
            refreshablePanels.put(name, refreshable);
        }
    }

    private void switchCard(String name) {
        Refreshable target = refreshablePanels.get(name);
        if (target != null) {
            target.refresh();
        }
        cardLayout.show(contentPanel, name);
    }

    private JPanel createDashboardOverviewPanel(BookCatalogPanel embeddedCatalog) {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(Theme.BG_BASE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 0, 18));

        JPanel metricsGrid = new JPanel(new GridLayout(1, 4, 14, 14));
        metricsGrid.setOpaque(false);

        totalBooksValueLabel = new JLabel();
        activeIssuesValueLabel = new JLabel();
        pendingRequestsValueLabel = new JLabel();
        fineCounterValueLabel = new JLabel();

        boolean isStudent = currentUser instanceof StudentUser;
        metricsGrid.add(createMetricCard("Total Books", totalBooksValueLabel));
        metricsGrid.add(createMetricCard(isStudent ? "My Issued Books" : "Active Issues", activeIssuesValueLabel));
        metricsGrid.add(createMetricCard(isStudent ? "My Pending Requests" : "Pending Requests", pendingRequestsValueLabel));
        metricsGrid.add(createMetricCard(isStudent ? "My Fine Counter" : "Total Fines", fineCounterValueLabel));

        refreshMetrics();

        panel.add(metricsGrid, BorderLayout.NORTH);
        embeddedCatalog.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        panel.add(embeddedCatalog, BorderLayout.CENTER);
        return panel;
    }

    private void refreshMetrics() {
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        long activeIssues = store.getTransactions().stream()
                .filter(t -> isAdmin || t.getUserId().equals(currentUser.getUserId()))
                .filter(t -> t.getStatus() == TransactionStatus.ISSUED || t.getStatus() == TransactionStatus.OVERDUE)
                .count();
        long pendingRequests = store.getTransactions().stream()
                .filter(t -> isAdmin || t.getUserId().equals(currentUser.getUserId()))
                .filter(t -> t.getStatus() == TransactionStatus.REQUESTED)
                .count();

        double fineValue = (currentUser instanceof StudentUser)
                ? transactionService.getStudentFineCounter(currentUser.getUserId())
                : transactionService.calculateTotalOutstandingFines();

        totalBooksValueLabel.setText(String.valueOf(inventoryService.getTotalBookCount()));
        activeIssuesValueLabel.setText(String.valueOf(activeIssues));
        pendingRequestsValueLabel.setText(String.valueOf(pendingRequests));
        fineCounterValueLabel.setText(String.format("Rs. %.2f", fineValue));
    }

    private JPanel createMetricCard(String title, JLabel valueLbl) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        card.setLayout(new BorderLayout(6, 6));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.FONT_BODY);
        titleLbl.setForeground(Theme.TEXT_MUTED);
        valueLbl.setForeground(Theme.TEXT_PRIMARY);
        valueLbl.setFont(Theme.FONT_METRIC);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);
        return card;
    }

    private JPanel createPlaceholderPanel(String titleText) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.BG_BASE);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel label = new JLabel(titleText + " (Layout Placeholder)");
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setFont(Theme.FONT_TITLE);
        card.add(label, BorderLayout.NORTH);
        panel.add(card, BorderLayout.NORTH);
        return panel;
    }
}
