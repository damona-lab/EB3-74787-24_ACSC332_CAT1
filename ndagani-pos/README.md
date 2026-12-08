# Ndagani Agrovet - Point-of-Sale System (ACSC332 CAT 1)

A desktop system for Ndagani Agrovet (Chuka). Three programs share one MySQL database:

| Program | Technology | Main class |
|---|---|---|
| Point-of-sale client (cashier / supervisor / admin) | JavaFX + FXML, MVVM | `ke.ndagani.view.Launcher` |
| Back-office application (administrator) | Swing | `ke.ndagani.backoffice.BackOfficeApp` |
| Head-office service | Java RMI, port 1099 | `ke.ndagani.rmi.HeadOfficeServer` |

## 1. Requirements
* JDK 17 or later, Maven 3.8+ (JavaFX 17 and MySQL Connector/J 8 are downloaded by Maven)
* MySQL 8 running on `localhost:3306`

## 2. Setup
1. **Database** - from the project folder run: `mysql -u root -p < schema.sql`
   (creates `ndagani_pos`, the four tables, 17 sample products in 4 categories, and one user per role).
   Re-running it resets the data.
2. **Connection settings** - open `db.properties` and set `db.user` / `db.password`. Nothing is hard-coded in Java.
3. **Build** - `mvn clean compile`

## 3. Running (always start from the project folder so `db.properties` is found)
| Step | Command |
|---|---|
| Test `saveSale()` from a plain `main` (shows the rollback) | `mvn exec:java -Dexec.mainClass=ke.ndagani.tools.SaveSaleSmokeTest` |
| Head-office server (start first for the sync demo) | `mvn exec:java -Dexec.mainClass=ke.ndagani.rmi.HeadOfficeServer` |
| JavaFX point-of-sale client | `mvn javafx:run` |
| Swing back office | `mvn exec:java -Dexec.mainClass=ke.ndagani.backoffice.BackOfficeApp` (or **Admin > Open Back Office** inside the client) |

In an IDE (NetBeans / IntelliJ) just run the `main` methods above; use `Launcher`, not `PosApp`, for the JavaFX client.

### Sample accounts
The seed script creates cashier, supervisor, and admin accounts with salted PBKDF2 password hashes. Set credentials for your installation before using it.

## 4. Architecture
```
 +--------------------------+   +---------------------------+
 | JavaFX POS client        |   | Swing back office         |
 | LoginController          |   | BackOfficeApp (JFrame)    |
 | MainController (menus)   |   | ProductCellRenderer       |
 | PosController -> PosViewModel (MVVM, no SQL in controller)|   SalesReportWorker (SwingWorker)
 | payment: Payment / CashPayment / MpesaPayment / Receipt   |
 +-----------+--------------+   +-------------+-------------+
             |   Task (background)            |   SwingWorker (background)
             v                                v
        +------------------------------------------------+        RMI (port 1099)
        |  DAO layer: UserDao / ProductDao / SaleDao     | <----------------------+
        |  JDBC implementations, PreparedStatement only  |                        |
        |  Database.getConnection() reads db.properties  |      +-----------------+----------------+
        +----------------------+-------------------------+      | HeadOfficeServer (registry 1099) |
                               | JDBC (Connector/J)             | HeadOfficeService.getPriceUpdates|
                               v                                | HeadOfficeService.submitDailyTotal|
                      +------------------+                      +----------------------------------+
                      |  MySQL ndagani_pos |   ^ the POS client calls the service from "Sync with Head Office"
                      +------------------+
```
Packages: `model` (entities) - `dao` (interfaces + JDBC) - `security` (PBKDF2) - `payment` - `viewmodel` (MVVM) -
`view` (JavaFX controllers) - `backoffice` (Swing) - `rmi` (service, server, client) - `util` - `tools`.

## 5. Where each task is implemented
| Task | Where |
|---|---|
| 1 (a) schema + sample data | `schema.sql` |
| 1 (b) DAOs with JDBC / PreparedStatement / `db.properties` | `dao/*Dao.java`, `dao/Jdbc*Dao.java`, `dao/Database.java` |
| 1 (c) transactional `saveSale()` | `dao/JdbcSaleDao.saveSale` - one connection, `setAutoCommit(false)`, commit only when every step succeeds, rollback on any failure. Stock is reduced with `UPDATE ... SET stock = stock - ? WHERE product_id = ? AND stock >= ?`, so the check and the reduction are one atomic statement (two tills cannot both sell the last bags). |
| 2 (a) login + hashed passwords | `login.fxml`, `LoginController`, `security/PasswordHasher` |
| 2 (b) role-based menus, 3 failed attempts -> 30 s lock | `MainController.init`, `LoginController.lock` |
| 3 (a) MVVM sales screen | `pos.fxml`, `PosViewModel` (ObservableList cart + total property), `PosController` |
| 3 (b) bindings, quantity validation, red border | `PosController.initialize/validateQuantity`, `pos.css` (`.invalid`) |
| 3 (c) Tasks, ProgressIndicator, Alert on DB error | `PosController.runTask` |
| 4 payment design | `payment/` - `Payment` (abstract), `CashPayment`, `MpesaPayment`, immutable `Receipt`; `PosController.onCheckout` uses a `Payment` reference |
| 5 (a) BackOfficeApp, EDT, GridBagLayout in BorderLayout, add/edit/delete | `backoffice/BackOfficeApp` |
| 5 (b) renderer `KES 1,250.00`, red low stock | `backoffice/ProductCellRenderer` |
| 5 (c) daily report with SwingWorker publish/process/done | `backoffice/SalesReportWorker` |
| 6 (a) remote interface, server on port 1099, immutable Serializable `PriceUpdate` | `rmi/HeadOfficeService`, `HeadOfficeServer`, `HeadOfficeServiceImpl`, `PriceUpdate` |
| 6 (b) Sync menu item (supervisor + admin), background Task, "Head office offline" | `MainController.onSync` |

## 6. Demonstration script (10 minutes)
1. `mvn exec:java -Dexec.mainClass=ke.ndagani.tools.SaveSaleSmokeTest` - shows a committed sale and an oversell that **rolls back everything** (the first line of the bad sale is undone too).
2. Start `HeadOfficeServer`, then `mvn javafx:run`.
3. Log in as `cashier1`: only the Sales menu. Enter a wrong password 3 times: Login is disabled for 30 s.
4. Cash sale: select a product, quantity `0` / `abc` / more than stock -> red border and the Add button stays disabled. Add items, choose CASH, tender an amount, Checkout -> receipt with change.
5. Log out, log in as `supervisor1`: Stock and Head Office menus. **Stock > View stock levels** (low stock in red). **Head Office > Sync** -> prices change (`price-updates.csv`), `daily-totals.csv` appears on the server side.
6. M-Pesa sale: choose MPESA, enter a 10-character code (e.g. `SLK4F7Q2XM`); a 9-character code is rejected.
7. Show the rollback in the UI: open two clients; put 4 DAP bags in the cart in both; check out in client A, then in client B -> "Not enough stock ... The sale was rolled back." Alert and the cart is kept.
8. Stop the server and press Sync -> "Head office offline" and the POS keeps working.
9. Log in as `admin` > **Admin > Open Back Office**: add/edit/delete a product, low stock in red, Daily sales report with the progress bar.

## 7. ORM (Hibernate / JPA) or plain JDBC?
For *this* system plain JDBC is the better fit:
* **The core operation is a hand-controlled transaction.** `saveSale()` needs an atomic conditional stock update (`stock >= ?`) and an explicit commit/rollback. With JPA this needs pessimistic/optimistic locking configuration to get the same guarantee, and the generated SQL is harder to explain and verify.
* **Tiny schema** - four tables, a handful of queries. An ORM's mapping, session and caching machinery would be more code and configuration than the DAOs it replaces.
* **Transparency and teaching** - JDBC with `PreparedStatement` makes SQL injection protection and resource handling visible, which the assignment asks to demonstrate.
* **Footprint** - a shop till should start quickly on modest hardware; Hibernate adds many dependencies and startup time.

An ORM would pay off if the model grew (many entities and relationships, reporting graphs, several databases, schema migrations), because it removes boilerplate mapping code and gives caching, lazy loading and database portability. Because the application talks only to the DAO interfaces, a JPA implementation could replace `Jdbc*Dao` later without changing any screen.

## 8. Notes
* All three programs find `db.properties` in the folder they are started from (or at `-Ddb.properties=<path>`).
* Head-office registry host/port, advertised RMI host/service port, and branch code are in `db.properties`.
  The registry listens on TCP 1099 and the service on TCP 1100; allow both through the head-office firewall.
  For remote tills, set `headoffice.host` on each client and `headoffice.rmi.host` on the server to the head-office LAN address.
* Price updates the server sends come from `price-updates.csv` (edit it live); totals received are appended to `daily-totals.csv`.
* Javadoc: every public DAO and service method is documented; generate it with `mvn javadoc:javadoc`.
