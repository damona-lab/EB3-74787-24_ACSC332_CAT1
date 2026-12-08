package ke.ndagani.model;

/** A system user. Only the salted password hash is ever held, never the password. */
public final class User {
    private final int userId;
    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(int userId, String username, String passwordHash, Role role) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
}
