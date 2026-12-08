package ke.ndagani.dao;

import java.util.List;
import java.util.Optional;
import ke.ndagani.model.User;

/** Data access for the users table. */
public interface UserDao {
    /**
     * Finds a user by username.
     *
     * @param username the login name
     * @return the user, or empty if no such user exists
     * @throws DaoException on database failure
     */
    Optional<User> findByUsername(String username) throws DaoException;

    /**
     * Lists all users.
     *
     * @return every user ordered by username
     * @throws DaoException on database failure
     */
    List<User> findAll() throws DaoException;

    /**
     * Inserts a user. The user must already carry a salted hash, never a plain password.
     *
     * @param user the user to add (its userId is ignored)
     * @return the generated user_id
     * @throws DaoException on database failure (e.g. duplicate username)
     */
    int insert(User user) throws DaoException;
}
