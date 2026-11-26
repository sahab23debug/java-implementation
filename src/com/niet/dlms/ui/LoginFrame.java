package com.niet.dlms.ui;

import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.model.User;
import com.niet.dlms.service.AuthenticationService;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Soft-styled login window validating user credentials before launching MainDashboard.
 */
public class LoginFrame extends JFrame {
    public LoginFrame(LibraryStore store) {
        AuthenticationService authService = new AuthenticationService(store);

        setTitle("DLMS — Sign In");
        setSize(460, 320);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel backdrop = new JPanel(new GridBagLayout());
        backdrop.setBackground(Theme.BG_BASE);
        backdrop.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        Theme.RoundedPanel card = new Theme.RoundedPanel(18, Theme.BG_SURFACE, Theme.BORDER_SUBTLE);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel header = new JLabel("Digital Library Portal");
        header.setFont(Theme.FONT_TITLE);
        header.setForeground(Theme.TEXT_PRIMARY);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        card.add(header, gbc);

        JLabel subtitle = new JLabel("Sign in with your institutional credentials");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 6, 14, 6);
        card.add(subtitle, gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(6, 6, 6, 6);

        JLabel userLabel = new JLabel("Username");
        userLabel.setFont(Theme.FONT_BODY);
        userLabel.setForeground(Theme.TEXT_MUTED);
        JTextField userField = new JTextField(16);
        Theme.styleInput(userField);

        JLabel passLabel = new JLabel("Password");
        passLabel.setFont(Theme.FONT_BODY);
        passLabel.setForeground(Theme.TEXT_MUTED);
        JPasswordField passField = new JPasswordField(16);
        Theme.styleInput(passField);

        Theme.SoftButton loginButton = new Theme.SoftButton("Sign In", Theme.ACCENT, Theme.ACCENT_HOVER, 12);
        loginButton.addActionListener(e -> {
            Optional<User> authenticated = authService.authenticate(
                    userField.getText(), new String(passField.getPassword()));
            if (authenticated.isPresent()) {
                dispose();
                new MainDashboard(authenticated.get(), store).setVisible(true);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password.",
                        "Authentication Failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        getRootPane().setDefaultButton(loginButton);

        gbc.gridx = 0;
        gbc.gridy = 2;
        card.add(userLabel, gbc);
        gbc.gridx = 1;
        card.add(userField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        card.add(passLabel, gbc);
        gbc.gridx = 1;
        card.add(passField, gbc);

        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.insets = new Insets(14, 6, 2, 6);
        card.add(loginButton, gbc);

        backdrop.add(card);
        add(backdrop, BorderLayout.CENTER);
    }
}
