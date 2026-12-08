package ke.ndagani.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import ke.ndagani.model.PaymentMethod;
import ke.ndagani.model.Product;
import ke.ndagani.model.ReportRow;
import ke.ndagani.model.Sale;
import ke.ndagani.model.SaleItem;

/** JDBC implementation of {@link SaleDao}. Every query uses a PreparedStatement. */
public class JdbcSaleDao implements SaleDao {

    /** {@inheritDoc} */
    @Override
    public int saveSale(Sale sale, List<SaleItem> items) throws DaoException {
        if (items == null || items.isEmpty()) {
            throw new DaoException("A sale needs at least one item.");
        }
        Connection con = null;
        try {
            con = Database.getConnection();
            con.setAutoCommit(false);                       // start the transaction

            int saleId = insertSale(con, sale);
            // The stock check and the reduction are ONE atomic statement: it only succeeds when
            // stock >= quantity, so two tills can never both sell the last bags.
            try (PreparedStatement reduce = con.prepareStatement(
                         "UPDATE products SET stock = stock - ? WHERE product_id = ? AND stock >= ?");
                 PreparedStatement insertItem = con.prepareStatement(
                         "INSERT INTO sale_items (sale_id, product_id, quantity, line_total) VALUES (?, ?, ?, ?)")) {
                for (SaleItem item : items) {
                    if (item.getQuantity() <= 0) {
                        throw new DaoException("Quantity must be a positive whole number.");
                    }
                    reduce.setInt(1, item.getQuantity());
                    reduce.setInt(2, item.getProductId());
                    reduce.setInt(3, item.getQuantity());
                    if (reduce.executeUpdate() == 0) {
                        throw new InsufficientStockException(describeShortage(con, item));
                    }
                    insertItem.setInt(1, saleId);
                    insertItem.setInt(2, item.getProductId());
                    insertItem.setInt(3, item.getQuantity());
                    insertItem.setBigDecimal(4, item.getLineTotal());
                    insertItem.executeUpdate();
                }
            }
            con.commit();                                   // every step succeeded
            sale.setSaleId(saleId);
            return saleId;
        } catch (DaoException e) {
            rollback(con);                                  // includes InsufficientStockException
            throw e;
        } catch (SQLException e) {
            rollback(con);
            throw new DaoException("Could not save the sale: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            // Keep malformed data or an unexpected driver/runtime failure from committing
            // stock changes when close() restores auto-commit.
            rollback(con);
            throw new DaoException("Could not save the sale: " + e.getMessage(), e);
        } finally {
            close(con);
        }
    }

    /** {@inheritDoc} */
    @Override
    public BigDecimal totalForDate(LocalDate date) throws DaoException {
        String sql = "SELECT COALESCE(SUM(total), 0) FROM sales WHERE sale_time >= ? AND sale_time < ?";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(date.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not total the day's sales: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public ReportRow dailyReportFor(LocalDate date, Product product) throws DaoException {
        String sql = "SELECT COALESCE(SUM(si.quantity), 0), COALESCE(SUM(si.line_total), 0) "
                + "FROM sale_items si JOIN sales s ON s.sale_id = si.sale_id "
                + "WHERE si.product_id = ? AND s.sale_time >= ? AND s.sale_time < ?";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, product.getProductId());
            ps.setTimestamp(2, Timestamp.valueOf(date.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new ReportRow(product.getName(), product.getCategory(), rs.getInt(1), rs.getBigDecimal(2));
            }
        } catch (SQLException e) {
            throw new DaoException("Could not build the sales report: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public int countSales() throws DaoException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM sales");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DaoException("Could not count sales: " + e.getMessage(), e);
        }
    }

    private int insertSale(Connection con, Sale sale) throws SQLException {
        String sql = "INSERT INTO sales (user_id, sale_time, payment_method, mpesa_code, total) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sale.getUserId());
            ps.setTimestamp(2, Timestamp.valueOf(sale.getSaleTime()));
            ps.setString(3, sale.getPaymentMethod().name());
            if (sale.getPaymentMethod() == PaymentMethod.MPESA) {
                ps.setString(4, sale.getMpesaCode());
            } else {
                ps.setNull(4, java.sql.Types.VARCHAR);
            }
            ps.setBigDecimal(5, sale.getTotal());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private String describeShortage(Connection con, SaleItem item) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT name, stock FROM products WHERE product_id = ?")) {
            ps.setInt(1, item.getProductId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return "Not enough stock for '" + rs.getString(1) + "': only " + rs.getInt(2)
                            + " left but " + item.getQuantity() + " requested. The sale was rolled back.";
                }
            }
        }
        return "Product #" + item.getProductId() + " does not exist. The sale was rolled back.";
    }

    private static void rollback(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException ignored) {
                // connection is being discarded anyway
            }
        }
    }

    private static void close(Connection con) {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException ignored) {
                // nothing more we can do
            }
        }
    }
}
