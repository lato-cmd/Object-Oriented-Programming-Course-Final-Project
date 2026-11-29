package service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import model.Administrator;
import model.Asset;
import model.AssetEnums.AssetStatus;
import model.AssetEnums.Condition;
import model.Borrower;
import model.Laptop;
import model.LoanRecord;
import model.NetworkDevice;
import model.Projector;
import model.User;

// Saves and loads users, assets and loans from CSV files in the data folder
public class FileStorageManager {

    private final Path dataDir;
    private final Path usersFile;
    private final Path assetsFile;
    private final Path loansFile;

    public FileStorageManager() {
        this("data");
    }

    public FileStorageManager(String directory) {
        this.dataDir = Paths.get(directory);
        this.usersFile = dataDir.resolve("users.csv");
        this.assetsFile = dataDir.resolve("assets.csv");
        this.loansFile = dataDir.resolve("loans.csv");
    }

    // Users

    // line format: Type,userId,fullName,email,password
    public void saveUsers(List<User> users) throws IOException {
        Files.createDirectories(dataDir);
        try (BufferedWriter w = Files.newBufferedWriter(usersFile)) {
            for (User u : users) {
                String type = (u instanceof Administrator) ? "Administrator" : "Borrower";
                w.write(type + "," + clean(u.getUserId()) + "," + clean(u.getFullName()) + ","
                        + clean(u.getEmail()) + "," + clean(u.getPassword()));
                w.newLine();
            }
        }
    }

    public List<User> loadUsers() throws IOException {
        List<User> users = new ArrayList<>();
        if (!Files.exists(usersFile)) {
            return users;
        }
        try (BufferedReader r = Files.newBufferedReader(usersFile)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] t = line.split(",", -1);
                if (t.length < 5) {
                    System.out.println("Skipping bad user line: " + line);
                    continue;
                }
                if (t[0].equals("Administrator")) {
                    users.add(new Administrator(t[1], t[2], t[3], t[4]));
                } else {
                    users.add(new Borrower(t[1], t[2], t[3], t[4]));
                }
            }
        }
        return users;
    }

    // Assets

    // line format
    public void saveAssets(List<Asset> assets) throws IOException {
        Files.createDirectories(dataDir);
        try (BufferedWriter w = Files.newBufferedWriter(assetsFile)) {
            for (Asset a : assets) {
                w.write(a.getClass().getSimpleName() + "," + a.toCSV());
                w.newLine();
            }
        }
    }

    public List<Asset> loadAssets() throws IOException {
        List<Asset> assets = new ArrayList<>();
        if (!Files.exists(assetsFile)) {
            return assets;
        }
        try (BufferedReader r = Files.newBufferedReader(assetsFile)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] t = line.split(",", -1);
                try {
                    assets.add(createAsset(t));
                } catch (RuntimeException e) {
                    System.out.println("Skipping bad asset line: " + line);
                }
            }
        }
        return assets;
    }

    // t: 0=type 1=id 2=name 3=category 4=location 5=condition 6=status 7+=extras
    private Asset createAsset(String[] t) {
        String id = t[1];
        String name = t[2];
        String location = t[4];
        Condition condition = Condition.valueOf(t[5].trim().toUpperCase());
        AssetStatus status = AssetStatus.valueOf(t[6].trim().toUpperCase());

        switch (t[0]) {
            case "Laptop":
                return new Laptop(id, name, location, condition, status,
                        extra(t, 7), extra(t, 8), extra(t, 9));   // ram, os, serial
            case "Projector":
                return new Projector(id, name, location, condition, status,
                        extra(t, 7), extra(t, 8), extra(t, 9));   // lumens, resolution, cable
            case "NetworkDevice":
                return new NetworkDevice(id, name, location, condition, status,
                        extra(t, 7), extra(t, 8));                 // adjust to match the class
            default:
                throw new IllegalArgumentException("Unknown asset type: " + t[0]);
        }
    }

    // returns "" if the column isn't there
    private String extra(String[] t, int index) {
        return index < t.length ? t[index] : "";
    }

    // Loans

    // line format: loanId,borrowerId,assetId,checkoutDate,dueDate,returnDate,notes
    public void saveLoans(List<LoanRecord> loans) throws IOException {
        Files.createDirectories(dataDir);
        try (BufferedWriter w = Files.newBufferedWriter(loansFile)) {
            for (LoanRecord l : loans) {
                String returned = l.getReturnDate() == null ? "" : l.getReturnDate().toString();
                String notes = l.getConditionNotes() == null ? "" : l.getConditionNotes();
                w.write(clean(l.getLoanId()) + "," + clean(l.getBorrower().getUserId()) + ","
                        + clean(l.getAsset().getAssetID()) + "," + l.getCheckoutDate() + ","
                        + l.getDueDate() + "," + returned + "," + clean(notes));
                w.newLine();
            }
        }
    }

    // needs users and assets loaded first so we can link each loan to the real objects
    public List<LoanRecord> loadLoans(List<User> users, List<Asset> assets) throws IOException {
        List<LoanRecord> loans = new ArrayList<>();
        if (!Files.exists(loansFile)) {
            return loans;
        }
        try (BufferedReader r = Files.newBufferedReader(loansFile)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] t = line.split(",", -1);
                if (t.length < 7) {
                    System.out.println("Skipping bad loan line: " + line);
                    continue;
                }
                Borrower borrower = findBorrower(users, t[1]);
                Asset asset = findAsset(assets, t[2]);
                if (borrower == null || asset == null) {
                    System.out.println("Skipping loan, unknown user or asset: " + line);
                    continue;
                }
                LoanRecord loan = new LoanRecord(t[0], borrower, asset,
                        LocalDate.parse(t[3]), LocalDate.parse(t[4]));
                if (!t[5].isEmpty()) {
                    loan.setReturnDate(LocalDate.parse(t[5]));
                }
                loan.setConditionNotes(t[6]);
                loans.add(loan);
            }
        }
        return loans;
    }

    // Helpers

    private Borrower findBorrower(List<User> users, String id) {
        for (User u : users) {
            if (u instanceof Borrower && u.getUserId().equals(id)) {
                return (Borrower) u;
            }
        }
        return null;
    }

    private Asset findAsset(List<Asset> assets, String id) {
        for (Asset a : assets) {
            if (a.getAssetID().equals(id)) {
                return a;
            }
        }
        return null;
    }

    // commas would break the CSV, so swap them for semicolons
    private String clean(String s) {
        return s == null ? "" : s.replace(",", ";").replace("\n", " ");
    }
}
