package model;

/**
 * Lab staff account. Administrators manage inventory, process returns
 * and monitor overdue items. They do not borrow equipment themselves.
 */
public class Administrator extends User {

    public Administrator(String userId, String fullName, String email, String password) {
        super(userId, fullName, email, password);
    }

    @Override
    public String getRole() {
        return "Administrator";
    }

    // Administrators do not borrow items
    @Override
    public int getMaxAllowedItems() {
        return 0;
    }

    // The UI can use these to decide what to show
    public boolean canManageInventory() {
        return true;
    }

    public boolean canProcessReturns() {
        return true;
    }

    public boolean canViewOverdueReports() {
        return true;
    }
}
