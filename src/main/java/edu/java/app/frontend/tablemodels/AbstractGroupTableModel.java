package edu.java.app.frontend.tablemodels;

import javax.swing.table.AbstractTableModel;
import java.util.*;

public abstract class AbstractGroupTableModel extends AbstractTableModel {
    protected final String[] columns; protected final List<Object[]> rows=new ArrayList<>();
    protected AbstractGroupTableModel(String... columns){this.columns=columns;}
    public int getRowCount(){return rows.size();} public int getColumnCount(){return columns.length;}
    public String getColumnName(int c){return columns[c];} public Object getValueAt(int r,int c){return rows.get(r)[c];}
    public boolean isCellEditable(int r,int c){return true;}
    public void setValueAt(Object value,int r,int c){rows.get(r)[c]=value;fireTableCellUpdated(r,c);}
    public void addEmptyRow(){rows.add(new Object[columns.length]);fireTableRowsInserted(rows.size()-1,rows.size()-1);}
}
