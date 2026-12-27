package service;

import model.Administrator;
import model.Asset;
import model.AssetEnums.AssetStatus;
import model.AssetEnums.BorrowerRole;
import model.AssetEnums.Condition;
import model.Borrower;
import model.Laptop;
import model.LoanRecord;
import model.NetworkDevice;
import model.Tablet;
import model.User;
import util.PasswordUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Handles persistent storage for users, IT assets, and loan records using
 * UTF-8 pipe-delimited CSV files inside the configured data directory.
 *
 * Files managed:
 *   - users.csv   (Administrator & Borrower records)
 *   - assets.csv  (Laptop, Tablet, & NetworkDevice records)
 *   - loans.csv   (Active & historical LoanRecord entries)
 *
 * Package: service
 * Group: Electrical Group 3 (CS 2010)
 */
public class FileStorageManager {

    public static final String USERS_FILE_NAME = "users.csv";
    public static final String ASSETS_FILE_NAME = "assets.csv";
    public static final String LOANS_FILE_NAME = "loans.csv";

    private static final String DELIMITER = "|";
    private static final String SPLIT_REGEX = Pattern.quote(DELIMITER);

    private static final String USERS_HEADER =
            "TYPE|userId|fullName|email|passwordHash|ROLE_OR_TITLE|DEPT_OR_LAB";
    private static final String ASSETS_HEADER =
            "TYPE|assetId|name|category|location|CONDITION|STATUS|SPEC_1|SPEC_2|SPEC_3";
    private static final String LOANS_HEADER =
            "loanId|borrowerId|assetId|checkoutDate|dueDate|returnDate|CHECKOUT_COND|RETURN_COND|pledgeAccepted|conditionNotes";

    // Default seeded accounts for first-run grading and demos (document in README.md)
    public static final String DEFAULT_ADMIN_ID = "SIT-AD-2026-00001";
    public static final String DEFAULT_ADMIN_PASSWORD = "Admin@2026";
    public static final String DEMO_STUDENT_ID = "SIT-ST-2026-99001";
    public static final String DEMO_STUDENT_PASSWORD = "Student@2026";
    public static final String DEMO_STAFF_ID = "SIT-SF-2026-99001";
    public static final String DEMO_STAFF_PASSWORD = "Staff@2026";

    private final Path dataDirectory;
    private final Path usersFile;
    private final Path assetsFile;
    private final Path loansFile;

    public FileStorageManager(Path dataDirectory) {
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "Data directory cannot be null.");
        this.usersFile = this.dataDirectory.resolve(USERS_FILE_NAME);
        this.assetsFile = this.dataDirectory.resolve(ASSETS_FILE_NAME);
        this.loansFile = this.dataDirectory.resolve(LOANS_FILE_NAME);
    }

    // -------------------------------------------------------------------------
    // Initialization & first-run seeding
    // -------------------------------------------------------------------------

    /**
     * Ensures the data directory and CSV files exist.
     * On a clean first run (all three files missing or empty), seeds default SIT
     * accounts, sample lab equipment, one returned loan, and one active overdue
     * loan so every dashboard tab has realistic data immediately.
     */
    public void initializeStorage() throws IOException {
        Files.createDirectories(dataDirectory);

        boolean usersEmpty = isMissingOrEmptyDataFile(usersFile, USERS_HEADER);
        boolean assetsEmpty = isMissingOrEmptyDataFile(assetsFile, ASSETS_HEADER);
        boolean loansEmpty = isMissingOrEmptyDataFile(loansFile, LOANS_HEADER);

        if (usersEmpty && assetsEmpty && loansEmpty) {
            List<User> seedUsers = createDefaultUsers();
            List<Asset> seedAssets = createDefaultAssets(true);
            List<LoanRecord> seedLoans = createDefaultLoans(seedUsers, seedAssets);

            saveUsers(seedUsers);
            saveAssets(seedAssets);
            saveLoans(seedLoans);
            return;
        }

        // Partial recovery if only one or two files were deleted or emptied
        if (usersEmpty) {
            saveUsers(createDefaultUsers());
        }
        if (assetsEmpty) {
            saveAssets(createDefaultAssets(false));
        }
        if (loansEmpty) {
            saveLoans(new ArrayList<LoanRecord>());
        }
    }

    // -------------------------------------------------------------------------
    // Loading methods (call loadUsers + loadAssets BEFORE loadLoans)
    // -------------------------------------------------------------------------

    /**
     * Reads all Administrator and Borrower accounts from users.csv.
     */
    public List<User> loadUsers() throws IOException {
        List<User> users = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        List<String> lines = readDataLines(usersFile, USERS_HEADER);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String[] parts = line.split(SPLIT_REGEX, -1);
            String typeTag = parts[0].trim().toUpperCase(Locale.US);

            User user;
            try {
                if (Borrower.TYPE_TAG.equals(typeTag)) {
                    user = Borrower.fromFileParts(parts);
                } else if (Administrator.TYPE_TAG.equals(typeTag)) {
                    user = Administrator.fromFileParts(parts);
                } else {
                    throw new IllegalArgumentException("Unknown user type tag: " + parts[0]);
                }
            } catch (IllegalArgumentException ex) {
                throw new IOException("Corrupt row in " + USERS_FILE_NAME
                        + " (entry " + (i + 1) + "): " + ex.getMessage(), ex);
            }

            if (!PasswordUtil.isValidHash(user.getPasswordHash())) {
                System.err.println("Warning: user " + user.getUserId()
                        + " in " + USERS_FILE_NAME + " does not have a valid SHA-256 hash.");
            }

            String idKey = user.getUserId().toUpperCase(Locale.US);
            if (!seenIds.add(idKey)) {
                throw new IOException("Duplicate user ID '" + user.getUserId()
                        + "' found in " + USERS_FILE_NAME + ".");
            }
            users.add(user);
        }
        return users;
    }

    /**
     * Reads all Laptop, Tablet, and NetworkDevice inventory items from assets.csv.
     */
    public List<Asset> loadAssets() throws IOException {
        List<Asset> assets = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        List<String> lines = readDataLines(assetsFile, ASSETS_HEADER);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String[] parts = line.split(SPLIT_REGEX, -1);
            String typeTag = parts[0].trim().toUpperCase(Locale.US);

            Asset asset;
            try {
                if (Laptop.TYPE_TAG.equals(typeTag)) {
                    asset = Laptop.fromFileParts(parts);
                } else if (Tablet.TYPE_TAG.equals(typeTag)) {
                    asset = Tablet.fromFileParts(parts);
                } else if (NetworkDevice.TYPE_TAG.equals(typeTag)) {
                    asset = NetworkDevice.fromFileParts(parts);
                } else {
                    throw new IllegalArgumentException("Unknown asset type tag: " + parts[0]);
                }
            } catch (IllegalArgumentException ex) {
                throw new IOException("Corrupt row in " + ASSETS_FILE_NAME
                        + " (entry " + (i + 1) + "): " + ex.getMessage(), ex);
            }

            String idKey = asset.getAssetId().toUpperCase(Locale.US);
            if (!seenIds.add(idKey)) {
                throw new IOException("Duplicate asset ID '" + asset.getAssetId()
                        + "' found in " + ASSETS_FILE_NAME + ".");
            }
            assets.add(asset);
        }
        return assets;
    }

    /**
     * Reads loan history from loans.csv, reconnects each LoanRecord to the live
     * Borrower and Asset objects already loaded into memory, and rebuilds each
     * Borrower's activeLoanIds list.
     */
    public List<LoanRecord> loadLoans(List<User> users, List<Asset> assets) throws IOException {
        Objects.requireNonNull(users, "Loaded users list cannot be null.");
        Objects.requireNonNull(assets, "Loaded assets list cannot be null.");

        Map<String, Borrower> borrowerMap = new HashMap<>();
        for (User user : users) {
            if (user instanceof Borrower) {
                borrowerMap.put(user.getUserId().toUpperCase(Locale.US), (Borrower) user);
            }
        }

        Map<String, Asset> assetMap = new HashMap<>();
        for (Asset asset : assets) {
            assetMap.put(asset.getAssetId().toUpperCase(Locale.US), asset);
        }

        List<LoanRecord> records = new ArrayList<>();
        Set<String> seenLoanIds = new HashSet<>();

        List<String> lines = readDataLines(loansFile, LOANS_HEADER);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String[] parts = line.split(SPLIT_REGEX, -1);

            if (parts.length != 10) {
                throw new IOException("Corrupt row in " + LOANS_FILE_NAME
                        + " (entry " + (i + 1) + "): expected 10 fields, found " + parts.length + ".");
            }

            String loanId = parts[0].trim();
            String borrowerIdKey = parts[1].trim().toUpperCase(Locale.US);
            String assetIdKey = parts[2].trim().toUpperCase(Locale.US);

            Borrower borrower = borrowerMap.get(borrowerIdKey);
            if (borrower == null) {
                throw new IOException("Loan '" + loanId + "' in " + LOANS_FILE_NAME
                        + " references missing borrower '" + parts[1] + "'.");
            }

            Asset asset = assetMap.get(assetIdKey);
            if (asset == null) {
                throw new IOException("Loan '" + loanId + "' in " + LOANS_FILE_NAME
                        + " references missing asset '" + parts[2] + "'.");
            }

            LoanRecord record;
            try {
                record = LoanRecord.fromFileParts(parts, borrower, asset);
            } catch (IllegalArgumentException ex) {
                throw new IOException("Corrupt row in " + LOANS_FILE_NAME
                        + " (entry " + (i + 1) + "): " + ex.getMessage(), ex);
            }

            String loanKey = record.getLoanId().toUpperCase(Locale.US);
            if (!seenLoanIds.add(loanKey)) {
                throw new IOException("Duplicate loan ID '" + record.getLoanId()
                        + "' found in " + LOANS_FILE_NAME + ".");
            }

            if (record.isActive()) {
                try {
                    if (!borrower.hasActiveLoan(record.getLoanId())) {
                        borrower.addActiveLoan(record.getLoanId());
                    }
                } catch (IllegalStateException ex) {
                    throw new IOException("Active loan inconsistency for borrower "
                            + borrower.getUserId() + ": " + ex.getMessage(), ex);
                }

                // Keep asset state consistent with active loan records
                if (asset.isAvailableForCheckout()) {
                    asset.markAsCheckedOut();
                } else if (asset.getStatus() != AssetStatus.ON_LOAN) {
                    System.err.println("Warning: active loan " + record.getLoanId()
                            + " references asset " + asset.getAssetId()
                            + " with status " + asset.getStatus() + ".");
                }
            }

            records.add(record);
        }
        return records;
    }

    // -------------------------------------------------------------------------
    // Saving methods (call immediately after any mutation)
    // -------------------------------------------------------------------------

    public synchronized void saveUsers(List<User> users) throws IOException {
        Objects.requireNonNull(users, "Users list cannot be null.");
        List<String> lines = new ArrayList<>(users.size() + 1);
        lines.add(USERS_HEADER);
        for (User user : users) {
            lines.add(user.toFileString());
        }
        writeLinesSafely(usersFile, lines);
    }

    public synchronized void saveAssets(List<Asset> assets) throws IOException {
        Objects.requireNonNull(assets, "Assets list cannot be null.");
        List<String> lines = new ArrayList<>(assets.size() + 1);
        lines.add(ASSETS_HEADER);
        for (Asset asset : assets) {
            lines.add(asset.toFileString());
        }
        writeLinesSafely(assetsFile, lines);
    }

    public synchronized void saveLoans(List<LoanRecord> loanRecords) throws IOException {
        Objects.requireNonNull(loanRecords, "Loan records list cannot be null.");
        List<String> lines = new ArrayList<>(loanRecords.size() + 1);
        lines.add(LOANS_HEADER);
        for (LoanRecord record : loanRecords) {
            lines.add(record.toFileString());
        }
        writeLinesSafely(loansFile, lines);
    }

    // -------------------------------------------------------------------------
    // File path getters
    // -------------------------------------------------------------------------

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public Path getUsersFilePath() {
        return usersFile;
    }

    public Path getAssetsFilePath() {
        return assetsFile;
    }

    public Path getLoansFilePath() {
        return loansFile;
    }

    // -------------------------------------------------------------------------
    // Internal file I/O helpers
    // -------------------------------------------------------------------------

    private boolean isMissingOrEmptyDataFile(Path file, String expectedHeader) throws IOException {
        if (!Files.exists(file)) {
            return true;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()
                        && !trimmed.startsWith("#")
                        && !trimmed.equalsIgnoreCase(expectedHeader)) {
                    return false;
                }
            }
        }
        return true;
    }

    private List<String> readDataLines(Path file, String expectedHeader) throws IOException {
        List<String> dataLines = new ArrayList<>();
        if (!Files.exists(file)) {
            return dataLines;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()
                        || trimmed.startsWith("#")
                        || trimmed.equalsIgnoreCase(expectedHeader)) {
                    continue;
                }
                dataLines.add(trimmed);
            }
        }
        return dataLines;
    }

    /**
     * Writes to a sibling temporary file first, then swaps it into place so
     * an interrupted write does not leave behind a half-written CSV file.
     */
    private void writeLinesSafely(Path targetFile, List<String> lines) throws IOException {
        Files.createDirectories(dataDirectory);
        Path tempFile = targetFile.resolveSibling(targetFile.getFileName().toString() + ".tmp");

        try {
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            try {
                Files.move(tempFile, targetFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Preserve the original I/O failure
            }
            throw ex;
        }
    }

    // -------------------------------------------------------------------------
    // Default SIT seed data (for first-run convenience & live demonstrations)
    // -------------------------------------------------------------------------

    private List<User> createDefaultUsers() {
        List<User> users = new ArrayList<>();

        users.add(new Administrator(
                DEFAULT_ADMIN_ID,
                "SIT Lab Administrator",
                "admin@sit.edu.et",
                PasswordUtil.hashPassword(DEFAULT_ADMIN_PASSWORD),
                "Lab Coordinator",
                "Electrical Engineering Lab"
        ));

        // Non-colliding demo IDs matching ValidationUtil's SIT patterns
        users.add(new Borrower(
                DEMO_STUDENT_ID,
                "Demo Student",
                "demo.student@sit.edu.et",
                PasswordUtil.hashPassword(DEMO_STUDENT_PASSWORD),
                BorrowerRole.STUDENT,
                "Electrical Engineering"
        ));

        users.add(new Borrower(
                DEMO_STAFF_ID,
                "Demo Lab Staff",
                "demo.staff@sit.edu.et",
                PasswordUtil.hashPassword(DEMO_STAFF_PASSWORD),
                BorrowerRole.STAFF,
                "Electrical Engineering"
        ));

        return users;
    }

    private List<Asset> createDefaultAssets(boolean includeLoanedSample) {
        List<Asset> assets = new ArrayList<>();

        assets.add(new Laptop(
                "LAP-001", "HP ZBook 14u G5", "Electrical Engineering Lab",
                Condition.GOOD, AssetStatus.AVAILABLE,
                16, "Windows 11 Pro", "SIT-ZBK-1001"
        ));
        assets.add(new Laptop(
                "LAP-002", "Dell Latitude 5420", "CS Programming Lab",
                Condition.NEW, AssetStatus.AVAILABLE,
                16, "Ubuntu 24.04 LTS", "SIT-LAT-1002"
        ));
        assets.add(new Laptop(
                "LAP-003", "Lenovo ThinkPad T14", "Digital Logic Lab",
                Condition.GOOD, includeLoanedSample ? AssetStatus.ON_LOAN : AssetStatus.AVAILABLE,
                8, "Windows 11 Pro", "SIT-THK-1003"
        ));

        assets.add(new Tablet(
                "TAB-001", "Samsung Galaxy Tab S9", "Electrical Engineering Lab",
                Condition.GOOD, AssetStatus.AVAILABLE,
                11.0, 128, true
        ));
        assets.add(new Tablet(
                "TAB-002", "iPad Air (M2)", "CS Programming Lab",
                Condition.NEW, AssetStatus.AVAILABLE,
                10.9, 256, true
        ));
        assets.add(new Tablet(
                "TAB-003", "Samsung Galaxy Tab A9", "Digital Logic Lab",
                Condition.DAMAGED, AssetStatus.UNDER_MAINTENANCE,
                8.7, 64, false
        ));

        assets.add(new NetworkDevice(
                "NET-001", "Cisco Catalyst 2960 Switch", "Networking Lab",
                Condition.GOOD, AssetStatus.AVAILABLE,
                "Managed Switch", 24, "1 Gbps Gigabit"
        ));
        assets.add(new NetworkDevice(
                "NET-002", "TP-Link Archer AX55 Router", "Networking Lab",
                Condition.NEW, AssetStatus.AVAILABLE,
                "Wireless Router", 5, "Dual-Band Wi-Fi 6"
        ));
        assets.add(new NetworkDevice(
                "NET-003", "Cat6 Patch Cable (5m)", "Electrical Engineering Lab",
                Condition.FAIR, AssetStatus.AVAILABLE,
                "Ethernet Cable", 0, "Cat6 / 10 Gbps"
        ));

        return assets;
    }

    private List<LoanRecord> createDefaultLoans(List<User> users, List<Asset> assets) {
        List<LoanRecord> loans = new ArrayList<>();
        Borrower demoStudent = (Borrower) findUserById(users, DEMO_STUDENT_ID);
        Borrower demoStaff = (Borrower) findUserById(users, DEMO_STAFF_ID);
        Asset loanedLaptop = findAssetById(assets, "LAP-003");
        Asset returnedTablet = findAssetById(assets, "TAB-001");

        if (demoStudent == null || demoStaff == null || loanedLaptop == null || returnedTablet == null) {
            return loans;
        }

        LocalDate today = LocalDate.now();

        // Active overdue laptop loan (checked out 10 days ago, 7-day limit -> 3 days overdue)
        loans.add(new LoanRecord(
                "LOAN-0001",
                demoStudent,
                loanedLaptop,
                today.minusDays(10),
                today.minusDays(3),
                null,
                Condition.GOOD,
                null,
                true,
                "Checked out for microcontroller lab simulation"
        ));

        // Completed on-time tablet loan (checked out 12 days ago, 5-day limit, returned 8 days ago)
        loans.add(new LoanRecord(
                "LOAN-0002",
                demoStaff,
                returnedTablet,
                today.minusDays(12),
                today.minusDays(7),
                today.minusDays(8),
                Condition.GOOD,
                Condition.GOOD,
                true,
                "Used for circuit diagram review ; Return: Returned with stylus intact"
        ));

        return loans;
    }

    private User findUserById(List<User> users, String userId) {
        for (User user : users) {
            if (user.getUserId().equalsIgnoreCase(userId)) {
                return user;
            }
        }
        return null;
    }

    private Asset findAssetById(List<Asset> assets, String assetId) {
        for (Asset asset : assets) {
            if (asset.getAssetId().equalsIgnoreCase(assetId)) {
                return asset;
            }
        }
        return null;
    }
}