package ke.ndagani.view;

import java.math.BigDecimal;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import ke.ndagani.backoffice.BackOfficeApp;
import ke.ndagani.dao.JdbcProductDao;
import ke.ndagani.dao.JdbcSaleDao;
import ke.ndagani.dao.ProductDao;
import ke.ndagani.dao.SaleDao;
import ke.ndagani.model.Product;
import ke.ndagani.model.Role;
import ke.ndagani.model.User;
import ke.ndagani.rmi.HeadOfficeClient;
import ke.ndagani.rmi.HeadOfficeService;
import ke.ndagani.rmi.PriceUpdate;
import ke.ndagani.util.AppConfig;
import ke.ndagani.util.Money;

/** Controller of main.fxml: menus are shown or disabled according to the signed-in user's role. */
public class MainController {
    @FXML private Menu stockMenu;
    @FXML private Menu headOfficeMenu;
    @FXML private Menu adminMenu;
    @FXML private MenuItem stockLevelsItem;
    @FXML private MenuItem syncItem;
    @FXML private MenuItem backOfficeItem;
    @FXML private Label userLabel;
    @FXML private Label statusLabel;
    @FXML private ProgressIndicator syncProgress;
    @FXML private PosController posController;   // injected from <fx:include fx:id="pos">

    private final ProductDao productDao = new JdbcProductDao();
    private final SaleDao saleDao = new JdbcSaleDao();
    private User user;

    /** Called by PosApp right after the FXML is loaded. */
    public void init(User signedIn) {
        this.user = signedIn;
        Role role = signedIn.getRole();
        userLabel.setText("Signed in as " + signedIn.getUsername() + " (" + role + ")");
        setAllowed(stockMenu, stockLevelsItem, role.canViewStock());          // supervisor + administrator
        setAllowed(headOfficeMenu, syncItem, role.canSync());                 // supervisor + administrator
        setAllowed(adminMenu, backOfficeItem, role.canOpenBackOffice());      // administrator only
        posController.setUser(signedIn);
    }

    private static void setAllowed(Menu menu, MenuItem item, boolean allowed) {
        item.setDisable(!allowed);
        menu.setDisable(!allowed);
        menu.setVisible(allowed);
    }

    @FXML
    private void onNewSale() {
        posController.refreshProducts();
    }

    @FXML
    private void onLogout() {
        PosApp.showLogin();
    }

    @FXML
    private void onStockLevels() {
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() throws Exception {
                return productDao.findAll();
            }
        };
        syncProgress.visibleProperty().bind(task.runningProperty());
        task.setOnSucceeded(e -> {
            try {
                showStockWindow(task.getValue());
            } catch (RuntimeException ex) {
                showError("Could not display stock levels", ex);
            }
        });
        task.setOnFailed(e -> showError("Could not load stock levels", task.getException()));
        start(task);
    }

    private void showStockWindow(List<Product> products) {
        TableView<Product> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getColumns().add(column("Product", 240, p -> p.getName()));
        table.getColumns().add(column("Category", 120, p -> p.getCategory()));
        table.getColumns().add(column("Price", 100, p -> Money.format(p.getUnitPrice())));
        table.getColumns().add(column("Stock", 70, p -> String.valueOf(p.getStock())));
        table.getColumns().add(column("Reorder level", 100, p -> String.valueOf(p.getReorderLevel())));
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Product p, boolean empty) {
                super.updateItem(p, empty);
                setStyle(!empty && p != null && p.isLowStock() ? "-fx-background-color: #ffd6d6;" : "");
            }
        });
        table.getItems().setAll(products);
        Stage stage = new Stage();
        stage.setTitle("Stock levels (red = at or below reorder level)");
        stage.setScene(new Scene(table, 720, 480));
        stage.show();
    }

    private static TableColumn<Product, String> column(String title, double width,
                                                       java.util.function.Function<Product, String> getter) {
        TableColumn<Product, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(getter.apply(c.getValue())));
        return col;
    }

    /**
     * Sync with Head Office: in a background Task, fetch price updates over RMI, apply them through the
     * product DAO and submit today's sales total. If the server cannot be reached the client says
     * "Head office offline" and carries on working.
     */
    @FXML
    private void onSync() {
        syncItem.setDisable(true);
        statusLabel.setText("Synchronising with head office...");
        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                HeadOfficeService service = HeadOfficeClient.connect();          // RemoteException / NotBoundException
                List<PriceUpdate> updates = service.getPriceUpdates();
                int applied = 0;
                LocalDate today = LocalDate.now();
                for (PriceUpdate update : updates) {
                    if (update.getEffectiveDate().isAfter(today)) {
                        continue; // Keep scheduled price changes pending until their effective day.
                    }
                    if (productDao.updatePrice(update.getProductId(), update.getNewPrice())) {
                        applied++;
                    }
                }
                BigDecimal total = saleDao.totalForDate(today);
                service.submitDailyTotal(AppConfig.get("branch.code", "CHUKA-SHOP"), today, total);
                return applied;
            }
        };
        syncProgress.visibleProperty().bind(task.runningProperty());
        task.setOnSucceeded(e -> {
            syncItem.setDisable(false);
            statusLabel.setText("Sync complete: " + task.getValue() + " price(s) updated, daily total sent.");
            try {
                posController.refreshProducts();
            } catch (RuntimeException ex) {
                showError("Sync completed, but products could not be refreshed", ex);
            }
        });
        task.setOnFailed(e -> {
            syncItem.setDisable(false);
            Throwable ex = task.getException();
            if (ex instanceof RemoteException || ex instanceof NotBoundException) {
                statusLabel.setText("Head office offline - working locally.");
                String detail = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                new Alert(Alert.AlertType.WARNING,
                        "Head office is unreachable (" + detail + ").\n\n"
                        + "Start ke.ndagani.rmi.HeadOfficeServer on the head-office computer. "
                        + "For this computer, run: mvn exec:java -Dexec.mainClass=ke.ndagani.rmi.HeadOfficeServer\n"
                        + "For a remote head office, set headoffice.host in db.properties to its LAN IP, "
                        + "and allow TCP ports 1099 and 1100 through its firewall.").show();   // client keeps working
            } else if (ex instanceof IllegalStateException) {
                statusLabel.setText("Check the head office settings in db.properties.");
                showError("Invalid head office configuration", ex);
            } else {
                statusLabel.setText("Sync failed.");
                showError("Head office sync failed", ex);
            }
        });
        if (!start(task)) {
            syncItem.setDisable(false);
        }
    }

    /** Opens the Swing back-office window for an administrator. */
    @FXML
    private void onOpenBackOffice() {
        try {
            BackOfficeApp.openBackOffice();
            statusLabel.setText("Back Office opened - sign in with the administrator account.");
        } catch (RuntimeException e) {
            showError("Could not start the back office", e);
        }
    }

    private static boolean start(Task<?> task) {
        try {
            Thread t = new Thread(task, "main-task");
            t.setDaemon(true);
            t.start();
            return true;
        } catch (RuntimeException e) {
            showError("Could not start background work", e);
            return false;
        }
    }

    private static void showError(String context, Throwable error) {
        String detail = error == null || error.getMessage() == null || error.getMessage().isBlank()
                ? "Unexpected error." : error.getMessage();
        new Alert(Alert.AlertType.ERROR, context + ": " + detail).showAndWait();
    }
}
