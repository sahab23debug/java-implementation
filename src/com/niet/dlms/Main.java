package com.niet.dlms;

import com.niet.dlms.cli.CliMenu;
import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.persistence.DataPersistenceManager;
import com.niet.dlms.ui.LoginFrame;
import javax.swing.SwingUtilities;

/**
 * Application entry point for the Digital Library Management System (DLMS).
 * Supports both Swing GUI (default) and menu-driven CLI (--cli).
 */
public class Main {
    public static void main(String[] args) {
        LibraryStore store = DataPersistenceManager.loadState();
        if (args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            new CliMenu(store).start();
            return;
        }
        SwingUtilities.invokeLater(() -> new LoginFrame(store).setVisible(true));
    }
}
