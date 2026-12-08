package ke.ndagani.dao;

/** Any data-access failure (connection problem, SQL error, business rule). Shown to the user in an Alert. */
public class DaoException extends Exception {
    private static final long serialVersionUID = 1L;

    public DaoException(String message) { super(message); }

    public DaoException(String message, Throwable cause) { super(message, cause); }
}
