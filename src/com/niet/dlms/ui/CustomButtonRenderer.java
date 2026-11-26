package com.niet.dlms.ui;

import java.awt.Component;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/**
 * Custom Swing TableCellRenderer that renders soft rounded operational buttons inside JTable cells.
 */
public class CustomButtonRenderer extends Theme.SoftButton implements TableCellRenderer {
    public CustomButtonRenderer() {
        super("Action", Theme.ACCENT, Theme.ACCENT_HOVER, 10);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        setText(value == null ? "Action" : value.toString());
        return this;
    }
}
