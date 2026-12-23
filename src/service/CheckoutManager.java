package service;

import exception.*;
import model.*;
import model.AssetEnums.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

// users, loans and the checkout rules
public class CheckoutManager {
    private final FileStorageManager storage;
    private final AssetManager assets;
    private final List<User> users;
    private final List<LoanRecord> loans;

    public CheckoutManager(FileStorageManager storage) throws IOException {
        this.storage = storage;
        users = storage.loadUsers();
        List<Asset> saved = storage.loadAssets();
        assets = new AssetManager(saved);
        loans = storage.loadLoans(users, saved);
        if (users.stream().noneMatch(u -> u instanceof Administrator)) {
            users.add(new Administrator("admin", "Lab Administrator", "admin@lab.local", "admin123"));
        }
    }

    public AssetManager getAssets() { return assets; }
    public List<User> getUsers() { return new ArrayList<>(users); }
    public List<LoanRecord> getLoans() { return new ArrayList<>(loans); }

    public void save() throws IOException {
        storage.saveUsers(users);
        storage.saveAssets(assets.getAllAssets());
        storage.saveLoans(loans);
    }

    public User login(String id, String password) {
        return users.stream().filter(u -> u.validateCredentials(id, password)).findFirst().orElse(null);
    }

    public void addUser(User user) {
        for (User u : users) {
            if (u.getUserId().equalsIgnoreCase(user.getUserId()) || u.getEmail().equalsIgnoreCase(user.getEmail())) {
                throw new IllegalArgumentException("That user ID or email is already registered.");
            }
        }
        users.add(user);
    }

    public void removeUser(User user) {
        if (loans.stream().anyMatch(l -> l.getBorrower() == user)) {
            throw new IllegalStateException("This user has loan history and can't be removed.");
        }
        users.remove(user);
    }

    public LoanRecord checkout(Borrower borrower, String assetId, int days)
            throws AssetUnavailableException, LoanLimitExceededException {
        Asset a = assets.getAssetById(assetId);
        if (a == null || !a.isAvailable()) {
            throw new AssetUnavailableException("This asset is on loan, damaged or under maintenance.");
        }
        if (days < 1 || days > a.getMaxLoanDays()) {
            throw new IllegalArgumentException("Loan period must be 1 to " + a.getMaxLoanDays() + " days.");
        }
        int next = loans.stream().mapToInt(l -> Integer.parseInt(l.getLoanId().substring(1))).max().orElse(0) + 1;
        LoanRecord loan = new LoanRecord("L" + next, borrower, a, LocalDate.now(), LocalDate.now().plusDays(days));
        borrower.addLoan(loan);
        a.markAsCheckedOut();
        loans.add(loan);
        return loan;
    }

    public void processReturn(String loanId, Condition condition, String notes) throws InvalidReturnException {
        LoanRecord loan = loans.stream().filter(l -> l.getLoanId().equals(loanId) && l.isActive()).findFirst()
                .orElseThrow(() -> new InvalidReturnException("That loan is not active."));
        loan.setReturnDate(LocalDate.now());
        loan.setConditionNotes(condition + (notes.isBlank() ? "" : ": " + notes.trim()));
        loan.getBorrower().removeLoan(loan);
        Asset a = loan.getAsset();
        a.setCondition(condition);
        a.setAvailability(condition == Condition.DAMAGED ? AssetStatus.UNDER_MAINTENANCE : AssetStatus.AVAILABLE);
    }
}
