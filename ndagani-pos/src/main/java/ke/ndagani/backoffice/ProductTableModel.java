package ke.ndagani.backoffice;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ke.ndagani.model.Product;

/** Table model that shows the product catalogue in the back-office JTable. */
public class ProductTableModel extends AbstractTableModel {
    public static final int COL_ID = 0, COL_NAME = 1, COL_CATEGORY = 2, COL_PRICE = 3, COL_STOCK = 4, COL_REORDER = 5;
    private static final String[] NAMES = {"ID", "Product", "Category", "Price", "Stock", "Reorder level"};
    private List<Product> products = new ArrayList<>();

    public void setProducts(List<Product> list) {
        this.products = new ArrayList<>(list);
        fireTableDataChanged();
    }

    public Product getProduct(int modelRow) { return products.get(modelRow); }

    @Override public int getRowCount() { return products.size(); }
    @Override public int getColumnCount() { return NAMES.length; }
    @Override public String getColumnName(int c) { return NAMES[c]; }

    @Override
    public Object getValueAt(int row, int col) {
        Product p = products.get(row);
        switch (col) {
            case COL_ID: return p.getProductId();
            case COL_NAME: return p.getName();
            case COL_CATEGORY: return p.getCategory();
            case COL_PRICE: return p.getUnitPrice();
            case COL_STOCK: return p.getStock();
            default: return p.getReorderLevel();
        }
    }
}
