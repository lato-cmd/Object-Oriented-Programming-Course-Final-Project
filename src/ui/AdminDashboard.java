package ui;

import model.*;
import model.AssetEnums.*;
import service.CheckoutManager;
import javax.swing.*;

public class AdminDashboard extends JFrame {
    private final CheckoutManager system;
    private final Ui.Table assets = Ui.assetTable();
    private final Ui.Table loans = Ui.loanTable();
    private final Ui.Table overdue = Ui.loanTable();
    private final Ui.Table users = new Ui.Table("User ID", "Name", "Email", "Role", "Type");

    public AdminDashboard(Administrator admin, CheckoutManager system) {
        super("IT Asset Checkout System - Admin: " + admin.getFullName());
        this.system = system;
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Inventory", Ui.tab(assets,
                Ui.button("Add Asset", e -> act(this::addAsset)),
                Ui.button("Update Asset", e -> act(this::updateAsset)),
                Ui.button("Remove Asset", e -> act(this::removeAsset))));
        tabs.addTab("Loans & Returns", Ui.tab(loans,
                Ui.button("Process Return", e -> act(() -> Ui.returnDialog(this, system, loans.selected())))));
        tabs.addTab("Overdue Reports", Ui.tab(overdue));
        tabs.addTab("Users", Ui.tab(users,
                Ui.button("Add User", e -> act(this::addUser)),
                Ui.button("Edit User", e -> act(this::editUser)),
                Ui.button("Remove User", e -> act(() -> {
                    User u = selectedUser();
                    if (u == admin) throw new IllegalStateException("You can't remove yourself.");
                    if (Ui.form(this, "Confirm", "Remove " + u.getFullName() + "?")) system.removeUser(u);
                }))));
        add(tabs);
        add(Ui.button("Log out", e -> { dispose(); new LoginFrame(system).setVisible(true); }), "South");
        setSize(1100, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        refresh();
    }

    private void act(Ui.Action a) { Ui.run(this, system, this::refresh, a); }

    private void refresh() {
        Ui.fillAssets(assets, system.getAssets().getAllAssets());
        loans.clear();
        overdue.clear();
        for (LoanRecord l : system.getLoans()) {
            Ui.addLoan(loans, l);
            if (l.isOverdue()) Ui.addLoan(overdue, l);
        }
        users.clear();
        for (User u : system.getUsers()) {
            users.row(u.getUserId(), u.getFullName(), u.getEmail(), u.getRole(),
                    u instanceof Borrower b ? b.getBorrowerType() : "");
        }
    }

    private static String text(JTextField f) {
        if (f.getText().isBlank()) throw new IllegalArgumentException("Please fill in every field.");
        return f.getText().trim().replace(",", ";");
    }

    private void addAsset() {
        String[] types = {"Laptop", "Projector", "Network Device"};
        String type = (String) JOptionPane.showInputDialog(this, "Asset type", "Add Asset",
                JOptionPane.PLAIN_MESSAGE, null, types, types[0]);
        if (type == null) return;
        JTextField id = new JTextField(), name = new JTextField(), place = new JTextField(),
                a = new JTextField(), b = new JTextField(), c = new JTextField(), d = new JTextField();
        Object[] extra = switch (type) {
            case "Laptop" -> new Object[]{"Processor", a, "RAM (GB)", b, "Storage (GB)", c, "Operating system", d};
            case "Projector" -> new Object[]{"Lumens", a, "Resolution", b, "Cable type", c};
            default -> new Object[]{"Device type (Router, Switch, Cable)", a, "Brand", b, "Ports (0 if none)", c};
        };
        java.util.List<Object> parts = new java.util.ArrayList<>(java.util.List.of("Asset ID", id, "Name", name, "Location", place));
        parts.addAll(java.util.List.of(extra));
        if (!Ui.form(this, "Add " + type, parts.toArray())) return;
        system.getAssets().addAsset(switch (type) {
            case "Laptop" -> new Laptop(text(id), text(name), text(place), text(a),
                    Integer.parseInt(text(b)), Integer.parseInt(text(c)), text(d));
            case "Projector" -> new Projector(text(id), text(name), text(place), Condition.NEW,
                    Integer.parseInt(text(a)), text(b), text(c));
            default -> new NetworkDevice(text(id), text(name), text(place), Condition.NEW,
                    text(a), text(b), Integer.parseInt(text(c)));
        });
    }

    private void updateAsset() {
        Asset x = system.getAssets().getAssetById(assets.selected());
        JTextField name = new JTextField(x.getName()), place = new JTextField(x.getLocation());
        JComboBox<Condition> condition = new JComboBox<>(Condition.values());
        condition.setSelectedItem(x.getCondition());
        boolean onLoan = x.getAvailability() == AssetStatus.ON_LOAN;
        JComboBox<AssetStatus> status = new JComboBox<>(onLoan ? new AssetStatus[]{AssetStatus.ON_LOAN}
                : new AssetStatus[]{AssetStatus.AVAILABLE, AssetStatus.UNDER_MAINTENANCE});
        status.setSelectedItem(x.getAvailability());
        if (!Ui.form(this, "Update " + x.getAssetID(), "Name", name, "Location", place,
                "Condition", condition, "Status", status)) return;
        system.getAssets().updateAsset(x.getAssetID(), text(name), text(place), (Condition) condition.getSelectedItem());
        x.setAvailability((AssetStatus) status.getSelectedItem());
    }

    private void removeAsset() {
        String id = assets.selected();
        // keep assets that appear in loan history, or the history would be lost on reload
        if (system.getLoans().stream().anyMatch(l -> l.getAsset().getAssetID().equals(id))) {
            throw new IllegalStateException("This asset has loan history. Set it to UNDER_MAINTENANCE to retire it.");
        }
        if (Ui.form(this, "Confirm", "Remove asset " + id + "?")) system.getAssets().removeAsset(id);
    }

    private User selectedUser() {
        String id = users.selected();
        return system.getUsers().stream().filter(u -> u.getUserId().equals(id)).findFirst().orElseThrow();
    }

    private void addUser() {
        JTextField id = new JTextField(), name = new JTextField(), email = new JTextField();
        JPasswordField pass = new JPasswordField();
        JComboBox<String> role = new JComboBox<>(new String[]{"Student", "Staff", "Administrator"});
        if (!Ui.form(this, "Add User", "User ID", id, "Full name", name, "Email", email,
                "Password", pass, "Role", role)) return;
        String r = (String) role.getSelectedItem(), p = new String(pass.getPassword());
        system.addUser(r.equals("Administrator")
                ? new Administrator(text(id), text(name), text(email), p)
                : new Borrower(text(id), text(name), text(email), p, r));
    }

    private void editUser() {
        User u = selectedUser();
        JTextField name = new JTextField(u.getFullName()), email = new JTextField(u.getEmail());
        JPasswordField pass = new JPasswordField();
        JComboBox<String> type = new JComboBox<>(new String[]{"Student", "Staff"});
        if (u instanceof Borrower b) type.setSelectedItem(b.getBorrowerType());
        else type.setEnabled(false);
        if (!Ui.form(this, "Edit " + u.getUserId(), "Full name", name, "Email", email,
                "New password (blank = keep)", pass, "Borrower type", type)) return;
        String mail = text(email);
        if (system.getUsers().stream().anyMatch(o -> o != u && o.getEmail().equalsIgnoreCase(mail))) {
            throw new IllegalArgumentException("That email is already registered.");
        }
        u.setFullName(text(name));
        u.setEmail(mail);
        if (pass.getPassword().length > 0) u.setPassword(new String(pass.getPassword()));
        if (u instanceof Borrower b) b.setBorrowerType((String) type.getSelectedItem());
    }
}
