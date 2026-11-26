package com.niet.dlms;

import com.niet.dlms.model.LibraryStore;
import com.niet.dlms.persistence.DataPersistenceManager;
import com.niet.dlms.ui.LoginFrame;
import javax.swing.SwingUtilities;

/**
 * Application entry point for the Digital Library Management System (DLMS).
 */
public class Main {
    public static void main(String[] args) {
        LibraryStore store = DataPersistenceManager.loadState();
        SwingUtilities.invokeLater(() -> new LoginFrame(store).setVisible(true));
    }
}
