package com.niet.dlms.ui;

import com.niet.dlms.model.DigitalResource;
import com.niet.dlms.model.LibraryStore;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Manages e-book links, journals, and digital study materials.
 */
public class DigitalResourcePanel extends JPanel implements Refreshable {
    private final LibraryStore store;
    private final DefaultTableModel tableModel;

    public DigitalResourcePanel(LibraryStore store) {
        this.store = store;
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_BASE);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JLabel title = new JLabel("Digital Resource Hub");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        add(title, BorderLayout.NORTH);

        String[] columns = {"Resource ID", "Title", "Author / Source", "Category", "Type", "Access URL"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable resourceTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(resourceTable);
        Theme.styleTable(resourceTable, scrollPane);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    @Override
    public void refresh() {
        tableModel.setRowCount(0);
        for (DigitalResource dr : store.getDigitalResourcesMap().values()) {
            tableModel.addRow(new Object[]{
                    dr.getResourceId(),
                    dr.getTitle(),
                    dr.getAuthor(),
                    dr.getCategory(),
                    dr.getResourceType(),
                    dr.getAccessUrl()
            });
        }
    }
}
