package service;
import exception.InvalidReturnException;
import exception.AssetUnavailableException;
import exception.LoanLimitExceededException;
import model.Administrator;
import model.Asset;
import model.AssetEnums.AssetStatus;
import model.AssetEnums.BorrowerRole;
import model.AssetEnums.Condition;
import model.Borrower;
import model.LoanRecord;
import model.User;
import util.PasswordUtil;
import util.ValidationUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Coordinates authentication, borrower registration, checkout/return workflows,
 * overdue tracking, and loan history queries for the Shaggar Institute of
 * Technology (SIT) IT Asset Checkout System.
 *
 * Package: service
 * Group: Electrical Group 3 (CS 2010)
 */
public class CheckoutManager {

    private final List<User> users;
    private final List<LoanRecord> loanRecords;
    private final AssetManager assetManager;
    private final FileStorageManager storageManager;

    public CheckoutManager(List<User> users,
                           List<LoanRecord> loanRecords,
                           AssetManager assetManager,
                           FileStorageManager storageManager) {
        Objects.requireNonNull(users, "Users list cannot be null.");
        Objects.requireNonNull(loanRecords, "Loan records list cannot be null.");
        this.assetManager = Objects.requireNonNull(assetManager, "Asset manager cannot be null.");
        this.storageManager = Objects.requireNonNull(storageManager, "Storage manager cannot be null.");

        // Wrap in fresh lists so callers cannot bypass service-layer rules,
        // while keeping the exact same live User/Borrower/LoanRecord references.
        this.users = new ArrayList<>(users);
        this.loanRecords = new ArrayList<>(loanRecords);
    }

    // -------------------------------------------------------------------------
    // Authentication & user management
    // -------------------------------------------------------------------------

    /**
     * Authenticates a user using a Swing JPasswordField char[].
     * Does not erase rawPassword; callers should clear it with Arrays.fill afterwards.
     *
     * @return the matching User (Borrower or Administrator), or null if credentials fail.
     */
    public synchronized User authenticate(String userId, char[] rawPassword) {
        if (userId == null || userId.trim().isEmpty() || rawPassword == null || rawPassword.length == 0) {
            return null;
        }
        User user = findUserById(userId);
        if (user == null) {
            return null;
        }
        try {
            String candidateHash = PasswordUtil.hashPassword(rawPassword);
            return user.verifyPasswordHash(candidateHash) ? user : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * Convenience overload for authenticating with a plain String (e.g., console smoke tests).
     */
    public synchronized User authenticate(String userId, String rawPassword) {
        if (rawPassword == null) {
            return null;
        }
        return authenticate(userId, rawPassword.toCharArray());
    }

    /**
     * Registers a new Student or Staff borrower account, validating SIT ID format,
     * email uniqueness, and password length before persisting users.csv.
     */
    public synchronized Borrower registerBorrower(String userId,
                                                  String fullName,
                                                  String email,
                                                  char[] rawPassword,
                                                  BorrowerRole role,
                                                  String department) throws IOException {
        Objects.requireNonNull(role, "Borrower role cannot be null.");
        String normalizedId = ValidationUtil.validateBorrowerId(userId, role == BorrowerRole.STAFF);
        String cleanedName = ValidationUtil.requireNonBlank(fullName, "Full name");
        String cleanedEmail = ValidationUtil.validateEmail(email);
        ValidationUtil.validatePassword(rawPassword);
        String cleanedDepartment = ValidationUtil.requireNonBlank(department, "Department");

        if (findUserById(normalizedId) != null) {
            throw new IllegalArgumentException(
                    "An account with ID '" + normalizedId + "' is already registered."
            );
        }
        if (findUserByEmail(cleanedEmail) != null) {
            throw new IllegalArgumentException(
                    "An account with email '" + cleanedEmail + "' is already registered."
            );
        }

        String passwordHash = PasswordUtil.hashPassword(rawPassword);
        Borrower borrower = new Borrower(
                normalizedId,
                cleanedName,
                cleanedEmail,
                passwordHash,
                role,
                cleanedDepartment
        );

        users.add(borrower);
        try {
            storageManager.saveUsers(users);
        } catch (IOException ex) {
            users.remove(users.size() - 1);
            throw ex;
        }
        return borrower;
    }

    /**
     * Convenience overload for registering a borrower with a String password.
     */
    public synchronized Borrower registerBorrower(String userId,
                                                  String fullName,
                                                  String email,
                                                  String rawPassword,
                                                  BorrowerRole role,
                                                  String department) throws IOException {
        ValidationUtil.validatePassword(rawPassword);
        return registerBorrower(userId, fullName, email, rawPassword.toCharArray(), role, department);
    }

    public synchronized User findUserById(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        String normalized = userId.trim();
        for (User user : users) {
            if (user.getUserId().equalsIgnoreCase(normalized)) {
                return user;
            }
        }
        return null;
    }

    public synchronized User findUserByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        String normalized = email.trim().toLowerCase(Locale.US);
        for (User user : users) {
            if (user.getEmail().equalsIgnoreCase(normalized)) {
                return user;
            }
        }
        return null;
    }

    public synchronized List<User> getAllUsers() {
        return Collections.unmodifiableList(new ArrayList<>(users));
    }

    public synchronized List<Borrower> getAllBorrowers() {
        List<Borrower> borrowers = new ArrayList<>();
        for (User user : users) {
            if (user instanceof Borrower) {
                borrowers.add((Borrower) user);
            }
        }
        return borrowers;
    }

    public synchronized List<Administrator> getAllAdministrators() {
        List<Administrator> admins = new ArrayList<>();
        for (User user : users) {
            if (user instanceof Administrator) {
                admins.add((Administrator) user);
            }
        }
        return admins;
    }

    // -------------------------------------------------------------------------
    // Checkout workflow (enforces polymorphic loan limits & loan durations)
    // -------------------------------------------------------------------------

    /**
     * Checks out an asset today using the asset's polymorphic getMaxLoanDays()
     * and the borrower's polymorphic getMaxAllowedItems().
     */
    public synchronized LoanRecord checkoutAsset(String borrowerId,
                                                 String assetId,
                                                 boolean integrityPledgeAccepted,
                                                 String conditionNotes)
            throws AssetUnavailableException, LoanLimitExceededException, IOException {
        return checkoutAsset(borrowerId, assetId, integrityPledgeAccepted, conditionNotes, LocalDate.now());
    }

    /**
     * Core checkout workflow accepting an explicit checkout date (useful for unit
     * or console smoke tests simulating past checkouts and overdue items).
     */
    public synchronized LoanRecord checkoutAsset(String borrowerId,
                                                 String assetId,
                                                 boolean integrityPledgeAccepted,
                                                 String conditionNotes,
                                                 LocalDate checkoutDate)
            throws AssetUnavailableException, LoanLimitExceededException, IOException {
        Objects.requireNonNull(checkoutDate, "Checkout date cannot be null.");

        String cleanBorrowerId = ValidationUtil.requireNonBlank(borrowerId, "Borrower ID");
        User user = findUserById(cleanBorrowerId);
        if (user == null) {
            throw new IllegalArgumentException("No user found with ID '" + cleanBorrowerId + "'.");
        }
        if (!(user instanceof Borrower) || !user.canBorrow()) {
            throw new IllegalArgumentException(
                    "Account '" + user.getUserId() + "' (" + user.getRoleDisplayName()
                            + ") is not permitted to borrow equipment."
            );
        }
        Borrower borrower = (Borrower) user;

        if (!integrityPledgeAccepted) {
            throw new IllegalArgumentException(
                    "You must accept the SIT 'Integrity First' checkout pledge before borrowing an asset."
            );
        }

        Asset asset = assetManager.requireAssetById(assetId);

        // Rule 1: asset must be AVAILABLE and in a borrowable condition
        if (!asset.isAvailableForCheckout()) {
            String state = !asset.getCondition().isBorrowable()
                    ? asset.getCondition().name()
                    : asset.getStatus().name();
            throw new AssetUnavailableException(
                    asset.getAssetId(),
                    state,
                    "Asset '" + asset.getAssetId() + "' (" + asset.getName()
                            + ") is unavailable for checkout. Status: "
                            + asset.getStatus().getDisplayName()
                            + ", Condition: " + asset.getCondition().getDisplayName() + "."
            );
        }

        // Rule 2: borrower must be below their polymorphic active-loan limit
        if (borrower.hasReachedLoanLimit()) {
            throw new LoanLimitExceededException(
                    borrower.getUserId(),
                    borrower.getActiveLoanCount(),
                    borrower.getMaxAllowedItems(),
                    "Loan limit reached for " + borrower.getFullName() + " ("
                            + borrower.getActiveLoanCount() + " of " + borrower.getMaxAllowedItems()
                            + " active items). Return an item before borrowing another."
            );
        }

        // Rule 3: polymorphic due date from Laptop (7d), Tablet (5d), or NetworkDevice (2d)
        String loanId = generateNextLoanId();
        LocalDate dueDate = checkoutDate.plusDays(asset.getMaxLoanDays());
        Condition checkoutCondition = asset.getCondition();

        LoanRecord record = new LoanRecord(
                loanId,
                borrower,
                asset,
                checkoutDate,
                dueDate,
                checkoutCondition,
                true,
                conditionNotes
        );

        // Apply state transitions in memory, then persist both CSV files with rollback on error
        asset.markAsCheckedOut();
        borrower.addActiveLoan(loanId);
        loanRecords.add(record);

        boolean assetsSaved = false;
        try {
            assetManager.saveAllAssets();
            assetsSaved = true;
            storageManager.saveLoans(loanRecords);
        } catch (IOException ex) {
            loanRecords.remove(loanRecords.size() - 1);
            borrower.removeActiveLoan(loanId);
            // Revert ON_LOAN -> AVAILABLE while preserving the original borrowable checkoutCondition
            asset.markAsReturned(checkoutCondition);
            if (assetsSaved) {
                try {
                    assetManager.saveAllAssets();
                } catch (IOException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        }

        return record;
    }

    // -------------------------------------------------------------------------
    // Return workflow (enforces active-loan match & condition logging)
    // -------------------------------------------------------------------------

    /**
     * Processes a return by loan ID using today's date.
     */
    public synchronized LoanRecord returnAsset(String loanId,
                                               Condition returnCondition,
                                               String returnNote)
            throws InvalidReturnException, IOException {
        return returnAsset(loanId, null, returnCondition, returnNote, LocalDate.now());
    }

    /**
     * Processes a return by loan ID while verifying it matches expectedAssetId.
     */
    public synchronized LoanRecord returnAsset(String loanId,
                                               String expectedAssetId,
                                               Condition returnCondition,
                                               String returnNote)
            throws InvalidReturnException, IOException {
        return returnAsset(loanId, expectedAssetId, returnCondition, returnNote, LocalDate.now());
    }

    /**
     * Convenience method for processing a return directly from an asset ID.
     */
    public synchronized LoanRecord returnAssetByAssetId(String assetId,
                                                        Condition returnCondition,
                                                        String returnNote)
            throws InvalidReturnException, IOException {
        String cleanAssetId = ValidationUtil.requireNonBlank(assetId, "Asset ID");
        LoanRecord activeLoan = getActiveLoanForAsset(cleanAssetId);
        if (activeLoan == null) {
            throw new InvalidReturnException(
                    null,
                    cleanAssetId.toUpperCase(Locale.US),
                    "Asset '" + cleanAssetId.toUpperCase(Locale.US)
                            + "' does not have an active loan record to return."
            );
        }
        return returnAsset(activeLoan.getLoanId(), cleanAssetId, returnCondition, returnNote, LocalDate.now());
    }

    /**
     * Core return workflow. Validates rules and writes the updated loans.csv
     * snapshot before mutating live in-memory objects so an I/O failure on
     * loans.csv leaves all state unchanged.
     */
    public synchronized LoanRecord returnAsset(String loanId,
                                               String expectedAssetId,
                                               Condition returnCondition,
                                               String returnNote,
                                               LocalDate returnDate)
            throws InvalidReturnException, IOException {
        String cleanLoanId = ValidationUtil.requireNonBlank(loanId, "Loan ID").toUpperCase(Locale.US);
        Objects.requireNonNull(returnCondition, "Return condition cannot be null.");
        Objects.requireNonNull(returnDate, "Return date cannot be null.");

        LoanRecord record = findLoanById(cleanLoanId);
        if (record == null) {
            throw new InvalidReturnException(
                    cleanLoanId,
                    expectedAssetId,
                    "No loan record found with ID '" + cleanLoanId + "'."
            );
        }

        Asset asset = record.getAsset();
        if (expectedAssetId != null && !expectedAssetId.trim().isEmpty()
                && !asset.getAssetId().equalsIgnoreCase(expectedAssetId.trim())) {
            throw new InvalidReturnException(
                    record.getLoanId(),
                    expectedAssetId.trim().toUpperCase(Locale.US),
                    "Loan '" + record.getLoanId() + "' belongs to asset '" + asset.getAssetId()
                            + "', not '" + expectedAssetId.trim().toUpperCase(Locale.US) + "'."
            );
        }

        if (record.isReturned()) {
            throw new InvalidReturnException(
                    record.getLoanId(),
                    asset.getAssetId(),
                    "Loan '" + record.getLoanId() + "' was already returned on "
                            + record.getReturnDate() + "."
            );
        }

        if (asset.getStatus() != AssetStatus.ON_LOAN) {
            throw new InvalidReturnException(
                    record.getLoanId(),
                    asset.getAssetId(),
                    "Asset '" + asset.getAssetId() + "' is not marked as On Loan (current status: "
                            + asset.getStatus().getDisplayName() + ")."
            );
        }

        // Validate and stage closed snapshot before mutating live objects
        String mergedNotes = mergeReturnNote(record.getConditionNotes(), returnNote);
        LoanRecord closedSnapshot = new LoanRecord(
                record.getLoanId(),
                record.getBorrower(),
                asset,
                record.getCheckoutDate(),
                record.getDueDate(),
                returnDate,
                record.getCheckoutCondition(),
                returnCondition,
                record.isIntegrityPledgeAccepted(),
                mergedNotes
        );

        List<LoanRecord> stagedLoans = new ArrayList<>(loanRecords);
        int recordIndex = stagedLoans.indexOf(record);
        stagedLoans.set(recordIndex, closedSnapshot);

        // Persist loans.csv first so a failure leaves memory and both CSV files untouched
        storageManager.saveLoans(stagedLoans);

        // Now apply the validated transitions to the live in-memory objects
        record.markAsReturned(returnDate, returnCondition, returnNote);
        asset.markAsReturned(returnCondition);
        record.getBorrower().removeActiveLoan(record.getLoanId());

        // Persist updated asset condition & status (AVAILABLE, or UNDER_MAINTENANCE if DAMAGED)
        assetManager.saveAllAssets();

        return record;
    }

    // -------------------------------------------------------------------------
    // Loan history, overdue reports & referential-integrity queries
    // -------------------------------------------------------------------------

    public synchronized List<LoanRecord> getAllLoanRecords() {
        return Collections.unmodifiableList(new ArrayList<>(loanRecords));
    }

    public synchronized LoanRecord findLoanById(String loanId) {
        if (loanId == null || loanId.trim().isEmpty()) {
            return null;
        }
        String normalized = loanId.trim();
        for (LoanRecord record : loanRecords) {
            if (record.getLoanId().equalsIgnoreCase(normalized)) {
                return record;
            }
        }
        return null;
    }

    public synchronized List<LoanRecord> getActiveLoans() {
        List<LoanRecord> active = new ArrayList<>();
        for (LoanRecord record : loanRecords) {
            if (record.isActive()) {
                active.add(record);
            }
        }
        return active;
    }

    public synchronized List<LoanRecord> getOverdueLoans() {
        return getOverdueLoans(LocalDate.now());
    }

    public synchronized List<LoanRecord> getOverdueLoans(LocalDate asOfDate) {
        Objects.requireNonNull(asOfDate, "Reference date cannot be null.");
        List<LoanRecord> overdue = new ArrayList<>();
        for (LoanRecord record : loanRecords) {
            if (record.isOverdue(asOfDate)) {
                overdue.add(record);
            }
        }
        return overdue;
    }

    public synchronized List<LoanRecord> getReturnedLoans() {
        List<LoanRecord> returned = new ArrayList<>();
        for (LoanRecord record : loanRecords) {
            if (record.isReturned()) {
                returned.add(record);
            }
        }
        return returned;
    }

    public synchronized List<LoanRecord> getLoansForBorrower(String borrowerId) {
        List<LoanRecord> result = new ArrayList<>();
        if (borrowerId == null || borrowerId.trim().isEmpty()) {
            return result;
        }
        String normalized = borrowerId.trim();
        for (LoanRecord record : loanRecords) {
            if (record.getBorrowerId().equalsIgnoreCase(normalized)) {
                result.add(record);
            }
        }
        return result;
    }

    public synchronized List<LoanRecord> getActiveLoansForBorrower(String borrowerId) {
        List<LoanRecord> result = new ArrayList<>();
        for (LoanRecord record : getLoansForBorrower(borrowerId)) {
            if (record.isActive()) {
                result.add(record);
            }
        }
        return result;
    }

    public synchronized List<LoanRecord> getPastLoansForBorrower(String borrowerId) {
        List<LoanRecord> result = new ArrayList<>();
        for (LoanRecord record : getLoansForBorrower(borrowerId)) {
            if (record.isReturned()) {
                result.add(record);
            }
        }
        return result;
    }

    public synchronized List<LoanRecord> getLoanHistoryForAsset(String assetId) {
        List<LoanRecord> result = new ArrayList<>();
        if (assetId == null || assetId.trim().isEmpty()) {
            return result;
        }
        String normalized = assetId.trim();
        for (LoanRecord record : loanRecords) {
            if (record.getAssetId().equalsIgnoreCase(normalized)) {
                result.add(record);
            }
        }
        return result;
    }

    public synchronized LoanRecord getActiveLoanForAsset(String assetId) {
        if (assetId == null || assetId.trim().isEmpty()) {
            return null;
        }
        String normalized = assetId.trim();
        for (LoanRecord record : loanRecords) {
            if (record.isActive() && record.getAssetId().equalsIgnoreCase(normalized)) {
                return record;
            }
        }
        return null;
    }

    /**
     * Returns true if any active or closed loan references this asset.
     * AdminDashboard checks this before calling AssetManager.removeAsset(...)
     * so loans.csv never loses its linked Asset on reload.
     */
    public synchronized boolean hasLoanHistoryForAsset(String assetId) {
        return !getLoanHistoryForAsset(assetId).isEmpty();
    }

    public synchronized boolean hasActiveLoanForAsset(String assetId) {
        return getActiveLoanForAsset(assetId) != null;
    }

    public synchronized Borrower getResponsibleBorrowerForAsset(String assetId) {
        LoanRecord active = getActiveLoanForAsset(assetId);
        return active == null ? null : active.getBorrower();
    }

    // -------------------------------------------------------------------------
    // Dashboard summary counts
    // -------------------------------------------------------------------------

    public synchronized int getTotalLoanCount() {
        return loanRecords.size();
    }

    public synchronized int getActiveLoanCount() {
        int count = 0;
        for (LoanRecord record : loanRecords) {
            if (record.isActive()) {
                count++;
            }
        }
        return count;
    }

    public synchronized int getOverdueLoanCount() {
        return getOverdueLoans().size();
    }

    public synchronized int getTotalUserCount() {
        return users.size();
    }

    public synchronized int getBorrowerCount() {
        int count = 0;
        for (User user : users) {
            if (user instanceof Borrower) {
                count++;
            }
        }
        return count;
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private String generateNextLoanId() {
        int maxNumber = 0;
        for (LoanRecord record : loanRecords) {
            String id = record.getLoanId().toUpperCase(Locale.US);
            if (!id.startsWith("LOAN-")) {
                continue;
            }
            String suffix = id.substring("LOAN-".length());
            try {
                int parsed = Integer.parseInt(suffix);
                if (parsed > maxNumber) {
                    maxNumber = parsed;
                }
            } catch (NumberFormatException ignored) {
                // Skip non-numeric custom loan IDs
            }
        }
        return String.format(Locale.US, "LOAN-%04d", maxNumber + 1);
    }

    private String mergeReturnNote(String existingNotes, String returnNote) {
        String base = existingNotes == null ? "" : existingNotes.trim();
        String cleanedReturn = ValidationUtil.sanitizeForStorage(returnNote);
        if (cleanedReturn.isEmpty()) {
            return base;
        }
        if (base.isEmpty()) {
            return "Return: " + cleanedReturn;
        }
        return base + " ; Return: " + cleanedReturn;
    }
}