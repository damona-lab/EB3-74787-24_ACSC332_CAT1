package ke.ndagani.viewmodel;

import java.math.BigDecimal;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import ke.ndagani.model.Product;

/** One line in the cart: a product and an observable quantity. */
public class CartLine {
    private final Product product;
    private final IntegerProperty quantity = new SimpleIntegerProperty();

    public CartLine(Product product, int quantity) {
        this.product = product;
        this.quantity.set(quantity);
    }

    public Product getProduct() { return product; }
    public IntegerProperty quantityProperty() { return quantity; }
    public int getQuantity() { return quantity.get(); }
    public BigDecimal getUnitPrice() { return product.getUnitPrice(); }

    /** @return unit price multiplied by quantity */
    public BigDecimal getLineTotal() {
        return product.getUnitPrice().multiply(BigDecimal.valueOf(quantity.get()));
    }
}
