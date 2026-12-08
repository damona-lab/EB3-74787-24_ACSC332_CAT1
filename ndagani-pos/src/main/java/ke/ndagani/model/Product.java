package ke.ndagani.model;

import java.math.BigDecimal;

/** A catalogue item: seeds, fertiliser, animal feed or veterinary drug. */
public class Product {
    private int productId;
    private String name;
    private String category;
    private BigDecimal unitPrice;
    private int stock;
    private int reorderLevel;

    public Product(int productId, String name, String category, BigDecimal unitPrice, int stock, int reorderLevel) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.unitPrice = unitPrice;
        this.stock = stock;
        this.reorderLevel = reorderLevel;
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }

    /** @return true when stock is at or below the reorder level */
    public boolean isLowStock() { return stock <= reorderLevel; }

    @Override
    public String toString() { return name; }
}
