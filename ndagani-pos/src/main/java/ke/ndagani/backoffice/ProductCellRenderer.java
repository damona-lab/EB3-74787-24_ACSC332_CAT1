package ke.ndagani.backoffice;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

import ke.ndagani.model.Product;
import ke.ndagani.util.Money;

/**
 * Custom TableCellRenderer: prices appear as {@code KES 1,250.00} and a stock figure is shown in red
 * when it is at or below the product's reorder level.
 */
public class ProductCellRenderer extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        ProductTableModel model = (ProductTableModel) table.getModel();
        Product p = model.getProduct(table.convertRowIndexToModel(row));
        int col = table.convertColumnIndexToModel(column);

        // reset state first: Swing reuses one renderer component for every cell
        setForeground(isSelected ? table.getSelectionForeground() : table.getForeground());
        setBackground(isSelected ? table.getSelectionBackground()
                : (row % 2 == 0 ? Color.WHITE : new Color(247, 250, 247)));
        setFont(table.getFont());
        setHorizontalAlignment(col >= ProductTableModel.COL_PRICE || col == ProductTableModel.COL_ID
                ? JLabel.RIGHT : JLabel.LEFT);

        if (col == ProductTableModel.COL_PRICE) {
            setText(Money.format(p.getUnitPrice()));                       // KES 1,250.00
        }
        if (!isSelected && col == ProductTableModel.COL_STOCK && p.isLowStock()) {
            setForeground(new Color(177, 55, 47));                          // at or below reorder level 
            setFont(getFont().deriveFont(Font.BOLD));
        }
        return this;
    }
}