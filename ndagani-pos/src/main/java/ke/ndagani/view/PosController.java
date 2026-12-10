package ke.ndagani.view;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Separator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ke.ndagani.dao.InsufficientStockException;
import ke.ndagani.dao.JdbcProductDao;
import ke.ndagani.dao.JdbcSaleDao;
import ke.ndagani.dao.ProductDao;
import ke.ndagani.dao.SaleDao;
import ke.ndagani.model.PaymentMethod;
import ke.ndagani.model.Product;
import ke.ndagani.model.Sale;
import ke.ndagani.model.SaleItem;
import ke.ndagani.model.User;
import ke.ndagani.payment.CashPayment;
import ke.ndagani.payment.MpesaPayment;
import ke.ndagani.payment.Payment;
import ke.ndagani.payment.Receipt;
import ke.ndagani.util.Money;
import ke.ndagani.viewmodel.CartLine;
import ke.ndagani.viewmodel.PosViewModel;

/**
 * Controller of pos.fxml (the sales screen). It contains no SQL: data work is delegated to the DAOs inside
 * javafx.concurrent.Task objects, and the cart lives in {@link PosViewModel} (MVVM).
 */
public class PosController {
    @FXML private TextField searchField;
    @FXML private Button searchButton;
    @FXML private ProgressIndicator progress;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> prodNameCol;
    @FXML private TableColumn<Product, String> prodCategoryCol;
    @FXML private TableColumn<Product, String> prodPriceCol;
    @FXML private TableColumn<Product, Number> prodStockCol;
    @FXML private TextField quantityField;
    @FXML private Button addButton;
    @FXML private Label availableLabel;
    @FXML private TableView<CartLine> cartTable;
    @FXML private TableColumn<CartLine, String> cartNameCol;
    @FXML private TableColumn<CartLine, Number> cartQtyCol;
    @FXML private TableColumn<CartLine, String> cartPriceCol;
    @FXML private TableColumn<CartLine, String> cartTotalCol;
    @FXML private Label totalLabel;
    @FXML private ComboBox<PaymentMethod> methodBox;
    @FXML private TextField referenceField;
    @FXML private Button checkoutButton;

    private final PosViewModel vm = new PosViewModel();
    private final ProductDao productDao = new JdbcProductDao();
    private final SaleDao saleDao = new JdbcSaleDao();
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private User user;

    @FXML
    private void initialize() {
        productTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        cartTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        prodNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        prodCategoryCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        prodPriceCol.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getUnitPrice())));
        prodStockCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getStock()));
        prodStockCol.setCellFactory(col -> new TableCell<Product, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                setText(item.toString());
                Product p = getTableRow() == null ? null : getTableRow().getItem();
                setStyle(p != null && p.isLowStock() ? "-fx-text-fill: red; -fx-font-weight: bold;" : "");
            }
        });

        cartTable.setItems(vm.getCart());
        cartNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProduct().getName()));
        cartQtyCol.setCellValueFactory(c -> c.getValue().quantityProperty());
        cartPriceCol.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getUnitPrice())));
        cartTotalCol.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> Money.format(c.getValue().getLineTotal()), c.getValue().quantityProperty()));

        // Property binding: the total label always shows the cart total; Checkout is disabled while the cart is empty.
        totalLabel.textProperty().bind(Bindings.createStringBinding(
                () -> "Total: " + Money.format(vm.getTotal()), vm.totalProperty()));
        checkoutButton.disableProperty().bind(vm.cartEmptyProperty().or(busy));
        searchButton.disableProperty().bind(busy);
        quantityField.disableProperty().bind(busy);
        cartTable.disableProperty().bind(busy);
        progress.visibleProperty().bind(busy);

        methodBox.getItems().setAll(PaymentMethod.values());
        methodBox.getSelectionModel().selectFirst();
        methodBox.valueProperty().addListener((o, a, b) -> updatePrompt());
        updatePrompt();

        // Quantity validation, re-run whenever the text, the selected product or the cart changes.
        quantityField.textProperty().addListener(o -> validateQuantity());
        productTable.getSelectionModel().selectedItemProperty().addListener(o -> validateQuantity());
        vm.getCart().addListener((javafx.beans.Observable o) -> validateQuantity());
        busy.addListener((o, wasBusy, isBusy) -> validateQuantity());
        validateQuantity();
    }

    /** Gives the controller the signed-in user and loads the product list. */
    public void setUser(User user) {
        this.user = user;
        refreshProducts();
    }

    /** Reloads the product list (keeps the current search text). */
    public void refreshProducts() {
        String term = searchField.getText() == null ? "" : searchField.getText();
        runTask(new Task<List<Product>>() {
            @Override
            protected List<Product> call() throws Exception {
                return productDao.search(term);
            }
        }, products -> {
            productTable.getItems().setAll(products);
            validateQuantity();
        });
    }

    @FXML
    private void onSearch() {
        refreshProducts();
    }

    @FXML
    private void onAddToCart() {
        Product p = productTable.getSelectionModel().getSelectedItem();
        Integer qty = PosViewModel.parsePositiveInt(quantityField.getText());
        if (p != null && qty != null && vm.isValidQuantity(p, quantityField.getText())) {
            vm.addToCart(p, qty);
            quantityField.setText("1");
        }
    }

    @FXML
    private void onRemoveLine() {
        CartLine line = cartTable.getSelectionModel().getSelectedItem();
        if (line != null) {
            vm.removeLine(line);
        }
    }

    @FXML
    private void onCheckout() {
        Payment payment;                       // abstract reference: the checkout does not care which subclass
        Receipt receipt;
        try {
            payment = buildPayment();
            receipt = payment.process(vm.getTotal().doubleValue());
        } catch (IllegalArgumentException ex) {
            alert(Alert.AlertType.WARNING, ex.getMessage());
            return;
        }
        String mpesaCode = payment.method() == PaymentMethod.MPESA ? receipt.getReference() : null;
        Sale sale = new Sale(user.getUserId(), LocalDateTime.now(), payment.method(), mpesaCode, vm.getTotal());
        List<SaleItem> items = vm.toSaleItems();   // copied on the FX thread before the background task starts
        List<CartLine> receiptLines = List.copyOf(vm.getCart());

        runTask(new Task<Integer>() {
            @Override
            protected Integer call() throws Exception {
                return saleDao.saveSale(sale, items);   // one transaction; rolls back on insufficient stock
            }
        }, saleId -> {
            showReceipt(saleId, receipt, receiptLines);
            vm.clear();
            referenceField.clear();
            refreshProducts();
        });
    }

    private Payment buildPayment() {
        String text = referenceField.getText() == null ? "" : referenceField.getText().trim();
        if (methodBox.getValue() == PaymentMethod.CASH) {
            try {
                return new CashPayment(Double.parseDouble(text));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Enter the cash tendered as a number, e.g. 5000.");
            }
        }
        return new MpesaPayment(text);
    }

    private void updatePrompt() {
        referenceField.setPromptText(methodBox.getValue() == PaymentMethod.CASH
                ? "Cash tendered (KES)" : "M-Pesa code (10 characters)");
    }

    /** Quantity must be a positive whole number not exceeding the stock; invalid input gets a red border via CSS. */
    private void validateQuantity() {
        Product p = productTable.getSelectionModel().getSelectedItem();
        boolean valid = vm.isValidQuantity(p, quantityField.getText());
        if (valid) {
            quantityField.getStyleClass().remove("invalid");
        } else if (!quantityField.getStyleClass().contains("invalid")) {
            quantityField.getStyleClass().add("invalid");
        }
        addButton.setDisable(busy.get() || p == null || !valid);
        availableLabel.setText(p == null ? "Select a product" : "Available: " + vm.available(p));
    }

    /** Runs a task off the FX thread, shows the ProgressIndicator meanwhile and reports failures in an Alert. */
    private <T> void runTask(Task<T> task, Consumer<T> onSuccess) {
        busy.set(true);
        task.setOnSucceeded(e -> {
            busy.set(false);
            try {
                onSuccess.accept(task.getValue());
            } catch (RuntimeException ex) {
                alert(Alert.AlertType.ERROR, errorMessage(ex, "The operation completed, but the screen could not be updated."));
            }
        });
        task.setOnFailed(e -> {
            busy.set(false);
            Throwable ex = task.getException();
            alert(ex instanceof InsufficientStockException ? Alert.AlertType.WARNING : Alert.AlertType.ERROR,
                    errorMessage(ex, "The operation failed because of an unexpected error."));
        });
        try {
            Thread t = new Thread(task, "pos-task");
            t.setDaemon(true);
            t.start();
        } catch (RuntimeException e) {
            busy.set(false);
            alert(Alert.AlertType.ERROR, errorMessage(e, "Could not start the background operation."));
        }
    }

    private static String errorMessage(Throwable error, String fallback) {
        return error == null || error.getMessage() == null || error.getMessage().isBlank()
                ? fallback : error.getMessage();
    }

    private void alert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showReceipt(int saleId, Receipt receipt, List<CartLine> lines) {
        Label brand = new Label("NDAGANI AGROVET");
        brand.getStyleClass().add("receipt-brand");
        Label heading = new Label("PAYMENT RECEIPT");
        heading.getStyleClass().add("receipt-heading");
        Label saleNumber = new Label("SALE  #" + saleId);
        saleNumber.getStyleClass().add("receipt-sale-number");
        Label date = new Label(receipt.getIssuedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy  ·  HH:mm")));
        date.getStyleClass().add("receipt-muted");

        VBox itemRows = new VBox(10);
        for (CartLine line : lines) {
            Label name = new Label(line.getProduct().getName());
            name.getStyleClass().add("receipt-item-name");
            Label quantityAndPrice = new Label(line.getQuantity() + " × " + Money.format(line.getUnitPrice()));
            quantityAndPrice.getStyleClass().add("receipt-muted");
            VBox description = new VBox(3, name, quantityAndPrice);
            Label lineTotal = new Label(Money.format(line.getLineTotal()));
            lineTotal.getStyleClass().add("receipt-item-total");
            HBox row = new HBox(12, description, new javafx.scene.layout.Region(), lineTotal);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
            itemRows.getChildren().add(row);
        }

        String paymentLabel = receipt.getMethod().toString();
        if (receipt.getMethod() == PaymentMethod.MPESA) {
            paymentLabel += "  ·  " + receipt.getReference();
        }
        HBox payment = receiptRow("Payment", paymentLabel, false);
        HBox total = receiptRow("TOTAL PAID", Money.format(receipt.getAmountDue()), true);
        HBox tendered = receiptRow("Amount received", Money.format(receipt.getAmountPaid()), false);
        HBox change = receiptRow("Change", Money.format(receipt.getChangeDue()), false);
        Label thanks = new Label("Thank you for shopping with us.");
        thanks.getStyleClass().add("receipt-thanks");
        thanks.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(14, brand, heading, saleNumber, date, new Separator(), itemRows,
                new Separator(), payment, total, tendered, change, new Separator(), thanks);
        card.getStyleClass().add("receipt-card");
        card.setPrefWidth(390);

        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("Sale receipt");
        dialog.setHeaderText(null);
        dialog.setGraphic(null);
        dialog.setContentText(null);
        dialog.getButtonTypes().setAll(ButtonType.CLOSE);
        dialog.getDialogPane().setContent(card);
        dialog.getDialogPane().getStyleClass().add("receipt-dialog");
        java.net.URL stylesheet = PosController.class.getResource("/css/pos.css");
        if (stylesheet != null) {
            dialog.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        }
        dialog.showAndWait();
    }

    private static HBox receiptRow(String labelText, String valueText, boolean emphasized) {
        Label label = new Label(labelText);
        Label value = new Label(valueText);
        label.getStyleClass().add(emphasized ? "receipt-total-label" : "receipt-muted");
        value.getStyleClass().add(emphasized ? "receipt-total-value" : "receipt-row-value");
        HBox row = new HBox(12, label, new javafx.scene.layout.Region(), value);
        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
        return row;
    }
}
