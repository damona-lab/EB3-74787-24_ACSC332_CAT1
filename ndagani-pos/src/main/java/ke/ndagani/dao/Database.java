package ke.ndagani.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import ke.ndagani.util.AppConfig;

/** Opens JDBC connections using the settings in db.properties (no credentials are hard-coded). */
public final class Database {
    private Database() { }

    /**
     * Opens a new connection. The caller must close it (use try-with-resources).
     *
     * @return an open connection to the ndagani_pos database
     * @throws DaoException if the settings are missing or MySQL cannot be reached
     */
    public static Connection getConnection() throws DaoException {
        try {
            Properties p = AppConfig.properties();
            String url = p.getProperty("db.url");
            String user = p.getProperty("db.user");
            if (url == null || url.isBlank() || user == null || user.isBlank()) {
                throw new IllegalStateException("db.url and db.user must be set in db.properties.");
            }
            return DriverManager.getConnection(url.trim(), user.trim(), p.getProperty("db.password", ""));
        } catch (SQLException | IllegalStateException | SecurityException e) {
            throw new DaoException("Cannot connect to the database: " + e.getMessage(), e);
        }
    }
}
