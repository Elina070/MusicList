package edu.java.app.frontend.tablemodels;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public abstract class AbstractGroupTableModel extends AbstractTableModel {

    protected final String[] columns;
    protected final List<Object[]> rows = new ArrayList<>();

    protected AbstractGroupTableModel(String... columns) {
        this.columns = columns;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int row, int column) {
        return rows.get(row)[column];
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return true;
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        rows.get(row)[column] = value;
        fireTableCellUpdated(row, column);
    }

    public void addEmptyRow() {
        addRow(new Object[columns.length]);
    }

    public void addRow(Object... values) {
        if (values.length != columns.length) {
            throw new IllegalArgumentException(
                    "Неверное количество значений строки."
            );
        }

        rows.add(values);
        int index = rows.size() - 1;
        fireTableRowsInserted(index, index);
    }

    public void removeRow(int row) {
        if (row < 0 || row >= rows.size()) {
            return;
        }

        rows.remove(row);
        fireTableRowsDeleted(row, row);
    }

    public void clear() {
        if (rows.isEmpty()) {
            return;
        }

        int lastRow = rows.size() - 1;
        rows.clear();
        fireTableRowsDeleted(0, lastRow);
    }
}