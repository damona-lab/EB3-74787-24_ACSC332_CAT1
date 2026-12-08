package ke.ndagani.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ke.ndagani.model.Role;
import ke.ndagani.model.User;

/** JDBC implementation of {@link UserDao}. Every query uses a PreparedStatement. */
public class JdbcUserDao implements UserDao {
    private static final String SELECT = "SELECT user_id, username, password_hash, role FROM users";

    /** {@inheritDoc} */
    @Override
    public Optional<User> findByUsername(String username) throws DaoException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not look up the user: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public List<User> findAll() throws DaoException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY username");
             ResultSet rs = ps.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new DaoException("Could not load users: " + e.getMessage(), e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public int insert(User user) throws DaoException {
        String sql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getRole().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not add the user: " + e.getMessage(), e);
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("username"), rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")));
    }
}
