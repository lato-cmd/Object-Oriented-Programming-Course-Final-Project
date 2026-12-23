package ui;

import model.*;
import service.CheckoutManager;
import javax.swing.*;

public class BorrowerDashboard extends JFrame {
    public BorrowerDashboard(Borrower user, CheckoutManager system) {
        super("IT Asset Checkout System - " + user.getFullName() + " (" + user.getBorrowerType() + ")");
        Ui.Table assets = Ui.assetTable(), loans = Ui.loanTable();
        Runnable refresh = () -> {
            Ui.fillAssets(assets, system.getAssets().getAvailableAssets());
            loans.clear();
            for (LoanRecord l : system.getLoans()) if (l.getBorrower() == user) Ui.addLoan(loans, l);
        };
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Available Equipment", Ui.tab(assets, Ui.button("Check Out", e -> Ui.run(this, system, refresh, () -> {
            Asset a = system.getAssets().getAssetById(assets.selected());
            String days = JOptionPane.showInputDialog(this, "Loan days (1 to " + a.getMaxLoanDays() + ")");
            if (days != null) system.checkout(user, a.getAssetID(), Integer.parseInt(days.trim()));
        }))));
        tabs.addTab("My Loans", Ui.tab(loans, Ui.button("Return Item",
                e -> Ui.run(this, system, refresh, () -> Ui.returnDialog(this, system, loans.selected())))));
        add(tabs);
        add(Ui.button("Log out", e -> { dispose(); new LoginFrame(system).setVisible(true); }), "South");
        setSize(1100, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        refresh.run();
    }
}
