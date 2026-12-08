package ke.ndagani.viewmodel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import ke.ndagani.model.Product;
import ke.ndagani.model.SaleItem;

/**
 * MVVM view-model of the sales screen. Holds the cart as an {@link ObservableList} and the total as a
 * property. It contains no SQL and no JavaFX controls, so the controller only binds to it.
 */
public class PosViewModel {
    private final ObservableList<CartLine> cart =
            FXCollections.observableArrayList(line -> new Observable[] {line.quantityProperty()});
    private final ReadOnlyObjectWrapper<BigDecimal> total = new ReadOnlyObjectWrapper<>(BigDecimal.ZERO);
    private final BooleanBinding cartEmpty = Bindings.isEmpty(cart);

    public PosViewModel() {
        cart.addListener((javafx.collections.ListChangeListener<CartLine>) change -> recalculate());
    }

    public ObservableList<CartLine> getCart() { return cart; }
    public ReadOnlyObjectProperty<BigDecimal> totalProperty() { return total.getReadOnlyProperty(); }
    public BigDecimal getTotal() { return total.get(); }
    public BooleanBinding cartEmptyProperty() { return cartEmpty; }

    /**
     * Adds a product to the cart, merging with an existing line for the same product.
     *
     * @param product the product
     * @param qty     a positive quantity
     */
    public void addToCart(Product product, int qty) {
        for (CartLine line : cart) {
            if (line.getProduct().getProductId() == product.getProductId()) {
                line.quantityProperty().set(line.getQuantity() + qty);
                return;
            }
        }
        cart.add(new CartLine(product, qty));
    }

    /** Removes a line from the cart. */
    public void removeLine(CartLine line) { cart.remove(line); }

    /** Empties the cart. */
    public void clear() { cart.clear(); }

    /** @return how many units of the product are already in the cart */
    public int quantityInCart(int productId) {
        for (CartLine line : cart) {
            if (line.getProduct().getProductId() == productId) {
                return line.getQuantity();
            }
        }
        return 0;
    }

    /** @return the stock still available to add: shelf stock minus what is already in the cart */
    public int available(Product product) {
        return Math.max(0, product.getStock() - quantityInCart(product.getProductId()));
    }

    /**
     * Parses text as a positive whole number.
     *
     * @return the number, or null if the text is not a positive whole number
     */
    public static Integer parsePositiveInt(String text) {
        if (text == null || !text.trim().matches("\\d{1,9}")) {
            return null;
        }
        int value = Integer.parseInt(text.trim());
        return value > 0 ? value : null;
    }

    /**
     * Validation rule for the quantity field: a positive whole number that does not exceed the stock.
     *
     * @param product the selected product (may be null while nothing is selected)
     * @param text    what the cashier typed
     */
    public boolean isValidQuantity(Product product, String text) {
        Integer qty = parsePositiveInt(text);
        return qty != null && (product == null || qty <= available(product));
    }

    /** @return the cart converted to sale_items rows */
    public List<SaleItem> toSaleItems() {
        List<SaleItem> items = new ArrayList<>();
        for (CartLine line : cart) {
            items.add(new SaleItem(line.getProduct().getProductId(), line.getQuantity(), line.getLineTotal()));
        }
        return items;
    }

    private void recalculate() {
        BigDecimal sum = BigDecimal.ZERO;
        for (CartLine line : cart) {
            sum = sum.add(line.getLineTotal());
        }
        total.set(sum);
    }
}
