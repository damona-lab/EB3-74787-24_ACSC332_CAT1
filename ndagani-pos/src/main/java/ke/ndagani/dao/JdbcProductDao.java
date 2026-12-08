package ke.ndagani.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ke.ndagani.model.Product;

/** JDBC implementation of {@link ProductDao}. Every query uses a PreparedStatement. */
public class JdbcProductDao implements ProductDao {
    private static final String SELECT =
            "SELECT product_id, name, category, unit_price, stock, reorder_level FROM products";

    /** {@inheritDoc} */
    @Override
    public List<Product> findAll() throws DaoException {
        return query(SELECT + " ORDER BY name");
    }

    /** {@inheritDoc} */
    @Override
    public List<Product> search(String term) throws DaoException {
        String like = "%" + (term == null ? "" : term.trim()) + "%";
        return query(SELECT + " WHERE name LIKE ? OR category LIKE ? ORDER BY name", like, like);
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Product> findById(int productId) throws DaoException {
        List<Product> list = query(SELECT + " WHERE product_id = ?", productId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    /** {@inheritDoc} */
    @Override
    public int insert(Product p) throws DaoException {
        validateProduct(p);
        String sql = "INSERT INTO products (name, category, unit_price, stock, reorder_level) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setBigDecimal(3, p.getUnitPrice());
            ps.setInt(4, p.getStock());
            ps.setInt(5, p.getReorderLevel());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not add the product: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public void update(Product p) throws DaoException {
        validateProduct(p);
        if (p.getProductId() <= 0) {
            throw new DaoException("A valid product ID is required for update.");
        }
        String sql = "UPDATE products SET name = ?, category = ?, unit_price = ?, stock = ?, reorder_level = ? "
                + "WHERE product_id = ?";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setBigDecimal(3, p.getUnitPrice());
            ps.setInt(4, p.getStock());
            ps.setInt(5, p.getReorderLevel());
            ps.setInt(6, p.getProductId());
            if (ps.executeUpdate() == 0) {
                throw new DaoException("Product #" + p.getProductId() + " no longer exists.");
            }
        } catch (SQLException e) {
            throw new DaoException("Could not update the product: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public void delete(int productId) throws DaoException {
        if (productId <= 0) {
            throw new DaoException("A valid product ID is required for delete.");
        }
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM products WHERE product_id = ?")) {
            ps.setInt(1, productId);
            ps.executeUpdate();
        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            throw new DaoException("This product appears in past sales and cannot be deleted. "
                    + "Set its stock to 0 instead.", e);
        } catch (SQLException e) {
            throw new DaoException("Could not delete the product: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean updatePrice(int productId, BigDecimal newPrice) throws DaoException {
        if (productId <= 0 || newPrice == null || newPrice.signum() < 0) {
            throw new DaoException("A valid product ID and non-negative price are required.");
        }
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE products SET unit_price = ? WHERE product_id = ?")) {
            ps.setBigDecimal(1, newPrice);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Could not update the price: " + e.getMessage(), e);
        }
    }

    private List<Product> query(String sql, Object... params) throws DaoException {
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Product(rs.getInt("product_id"), rs.getString("name"), rs.getString("category"),
                            rs.getBigDecimal("unit_price"), rs.getInt("stock"), rs.getInt("reorder_level")));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not load products: " + e.getMessage(), e);
        }
    }

    private static void validateProduct(Product p) throws DaoException {
        if (p == null || p.getName() == null || p.getName().isBlank() || p.getName().length() > 80
                || p.getCategory() == null || p.getCategory().isBlank() || p.getCategory().length() > 40
                || p.getUnitPrice() == null || p.getUnitPrice().signum() < 0
                || p.getStock() < 0 || p.getReorderLevel() < 0) {
            throw new DaoException("Product needs a name, category, non-negative price, stock, and reorder level.");
        }
    }
}
