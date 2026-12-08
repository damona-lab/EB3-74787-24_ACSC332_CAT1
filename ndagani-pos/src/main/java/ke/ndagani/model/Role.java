package ke.ndagani.model;

/** The three user roles of the system (matches users.role in the database). */
public enum Role {
    CASHIER, SUPERVISOR, ADMIN;

    /** @return true if this role may view stock levels (supervisor and administrator) */
    public boolean canViewStock() { return this != CASHIER; }

    /** @return true if this role may synchronise with head office (supervisor and administrator) */
    public boolean canSync() { return this != CASHIER; }

    /** @return true if this role may open the back-office application (administrator only) */
    public boolean canOpenBackOffice() { return this == ADMIN; }
}
