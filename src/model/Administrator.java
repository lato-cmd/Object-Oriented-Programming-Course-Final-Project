package model;

/**
 * Concrete User subclass representing lab staff and system administrators at
 * Shaggar Institute of Technology (SIT).
 *
 * Administrators manage the equipment catalog, process returns, and monitor
 * overdue loans rather than checking out assets under student/staff quotas.
 *
 * Package: model
 * Group: Electrical Group 3 (CS 2010)
 */
public class Administrator extends User {

    public static final String TYPE_TAG = "ADMINISTRATOR";
    public static final int MAX_ALLOWED_ITEMS = 0;

    private String staffTitle;   // e.g., "Lab Coordinator", "IT Support Officer"
    private String assignedLab;  // e.g., "Electrical Engineering Lab"

    /**
     * Full constructor used for default admin seeding, staff creation, and CSV reloading.
     */
    public Administrator(String userId,
                         String fullName,
                         String email,
                         String passwordHash,
                         String staffTitle,
                         String assignedLab) {
        super(userId, fullName, email, passwordHash);
        this.staffTitle = requireNonBlank(staffTitle, "Staff title");
        this.assignedLab = requireNonBlank(assignedLab, "Assigned lab");
    }

    // -------------------------------------------------------------------------
    // Polymorphic overrides from User
    // -------------------------------------------------------------------------

    @Override
    public int getMaxAllowedItems() {
        return MAX_ALLOWED_ITEMS;
    }

    @Override
    public String getRoleDisplayName() {
        return "Administrator";
    }

    /**
     * Pipe-delimited format (7 fields):
     * ADMINISTRATOR|userId|fullName|email|passwordHash|staffTitle|assignedLab
     */
    @Override
    public String toFileString() {
        return String.join(
                FIELD_DELIMITER,
                TYPE_TAG,
                toBaseFileString(),
                cleanField(staffTitle),
                cleanField(assignedLab)
        );
    }

    /**
     * Reconstructs an Administrator object from a split pipe-delimited line.
     */
    public static Administrator fromFileParts(String[] parts) {
        if (parts == null || parts.length != 7) {
            throw new IllegalArgumentException(
                    "Invalid Administrator record: expected 7 fields, found "
                            + (parts == null ? 0 : parts.length) + "."
            );
        }
        String userId = parts[1];
        String fullName = parts[2];
        String email = parts[3];
        String passwordHash = parts[4];
        String staffTitle = parts[5];
        String assignedLab = parts[6];

        return new Administrator(userId, fullName, email, passwordHash, staffTitle, assignedLab);
    }

    // -------------------------------------------------------------------------
    // Administrative privilege helpers
    // -------------------------------------------------------------------------

    /**
     * Indicates that administrators can add, update, and remove assets.
     * Kept as explicit methods so permission checks can expand later if needed.
     */
    public boolean canManageInventory() {
        return true;
    }

    public boolean canProcessReturns() {
        return true;
    }

    public boolean canViewOverdueReports() {
        return true;
    }

    // -------------------------------------------------------------------------
    // Getters and validated setters
    // -------------------------------------------------------------------------

    public String getStaffTitle() {
        return staffTitle;
    }

    public void setStaffTitle(String staffTitle) {
        this.staffTitle = requireNonBlank(staffTitle, "Staff title");
    }

    public String getAssignedLab() {
        return assignedLab;
    }

    public void setAssignedLab(String assignedLab) {
        this.assignedLab = requireNonBlank(assignedLab, "Assigned lab");
    }
}
