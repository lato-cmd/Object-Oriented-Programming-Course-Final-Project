package ui;

import model.*;
import service.CheckoutManager;
import javax.swing.*;
import java.awt.GridLayout;

public class LoginFrame extends JFrame {
    public LoginFrame(CheckoutManager system) {
        super("IT Asset Checkout System - Login");
        JTextField id = new JTextField(15);
        JPasswordField pass = new JPasswordField(15);
        JPanel p = new JPanel(new GridLayout(3, 2, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JButton login = Ui.button("Log in", e -> {
            User u = system.login(id.getText(), new String(pass.getPassword()));
            if (u == null) {
                JOptionPane.showMessageDialog(this, "Wrong ID/email or password.");
                return;
            }
            dispose();
            (u instanceof Administrator a ? new AdminDashboard(a, system)
                    : new BorrowerDashboard((Borrower) u, system)).setVisible(true);
        });
        JButton register = Ui.button("Create account", e -> Ui.run(this, system, () -> { }, () -> {
            JTextField uid = new JTextField(), name = new JTextField(), email = new JTextField();
            JPasswordField pw = new JPasswordField();
            JComboBox<String> type = new JComboBox<>(new String[]{"Student", "Staff"});
            if (Ui.form(this, "Create account", "User ID", uid, "Full name", name, "Email", email,
                    "Password", pw, "I am", type)) {
                system.addUser(new Borrower(uid.getText(), name.getText(), email.getText(),
                        new String(pw.getPassword()), (String) type.getSelectedItem()));
                JOptionPane.showMessageDialog(this, "Account created. You can log in now.");
            }
        }));
        for (java.awt.Component c : new java.awt.Component[]{new JLabel("User ID or email"), id,
                new JLabel("Password"), pass, register, login}) p.add(c);
        add(p);
        getRootPane().setDefaultButton(login);
        pack();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
    }
}
