package ui;

import model.*;
import model.AssetEnums.Condition;
import service.CheckoutManager;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;
import java.util.regex.Pattern;

// shared widgets so both dashboards stay short
class Ui {
    interface Action { void run() throws Exception; }

    // searchable, sortable, read-only table
    static class Table extends JPanel {
        private final DefaultTableModel model;
        private final JTable table;

        Table(String... columns) {
            super(new BorderLayout());
            model = new DefaultTableModel(columns, 0) {
                public boolean isCellEditable(int r, int c) { return false; }
            };
            table = new JTable(model);
            TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
            table.setRowSorter(sorter);
            JTextField search = new JTextField(25);
            search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                void apply() { sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(search.getText()))); }
                public void insertUpdate(javax.swing.event.DocumentEvent e) { apply(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { apply(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { apply(); }
            });
            JPanel top = new JPanel();
            top.add(new JLabel("Search / filter:"));
            top.add(search);
            add(top, BorderLayout.NORTH);
            add(new JScrollPane(table));
        }

        void clear() { model.setRowCount(0); }
        void row(Object... values) { model.addRow(values); }

        String selected() {
            int r = table.getSelectedRow();
            if (r < 0) throw new IllegalStateException("Please select a row first.");
            return model.getValueAt(table.convertRowIndexToModel(r), 0).toString();
        }
    }

    // runs an action, saves, refreshes and shows any error
    static void run(Component parent, CheckoutManager system, Runnable refresh, Action action) {
        try {
            action.run();
            system.save();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(parent, "Please enter a whole number.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent, e.getMessage());
        }
        refresh.run();
    }

    static JPanel tab(Table table, JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(table);
        JPanel bar = new JPanel();
        for (JButton b : buttons) bar.add(b);
        panel.add(bar, BorderLayout.SOUTH);
        return panel;
    }

    static JButton button(String text, java.awt.event.ActionListener listener) {
        JButton b = new JButton(text);
        b.addActionListener(listener);
        return b;
    }

    // label, field, label, field...
    static boolean form(Component parent, String title, Object... parts) {
        return JOptionPane.showConfirmDialog(parent, parts, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static void fillAssets(Table t, List<Asset> assets) {
        t.clear();
        for (Asset a : assets) {
            t.row(a.getAssetID(), a.getName(), a.getCategory(), a.getLocation(), a.getCondition(),
                    a.getAvailability(), a.getMaxLoanDays());
        }
    }

    static Table assetTable() {
        return new Table("Asset ID", "Name", "Category", "Location", "Condition", "Status", "Max days");
    }

    static Table loanTable() {
        return new Table("Loan", "User ID", "Borrower", "Asset ID", "Asset", "Out", "Due", "Returned", "Notes", "State");
    }

    static void addLoan(Table t, LoanRecord l) {
        t.row(l.getLoanId(), l.getBorrower().getUserId(), l.getBorrower().getFullName(), l.getAsset().getAssetID(),
                l.getAsset().getName(), l.getCheckoutDate(), l.getDueDate(),
                l.getReturnDate() == null ? "" : l.getReturnDate(), l.getConditionNotes(),
                l.isOverdue() ? "OVERDUE" : l.isActive() ? "Active" : "Returned");
    }

    static void returnDialog(Component parent, CheckoutManager system, String loanId) throws Exception {
        JComboBox<Condition> condition = new JComboBox<>(Condition.values());
        condition.setSelectedItem(Condition.GOOD);
        JTextField notes = new JTextField();
        if (form(parent, "Return item", "Condition", condition, "Notes / damage", notes)) {
            system.processReturn(loanId, (Condition) condition.getSelectedItem(), notes.getText());
        }
    }
}
