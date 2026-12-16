
package ui;

import model.Administrator;
import model.Asset;
import service.AssetManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class AdminDashboard extends JFrame {

    private Administrator administrator;
    private AssetManager assetManager;

    private JTable assetTable;
    private DefaultTableModel tableModel;

    public AdminDashboard(Administrator administrator,
                          AssetManager assetManager) {

        this.administrator = administrator;
        this.assetManager = assetManager;

        setTitle("IT Asset Checkout System - Admin Dashboard");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        createDashboard();
        refreshAssetTable();
    }

    private void createDashboard() {

        JPanel mainPanel = new JPanel(new BorderLayout());

        JLabel heading = new JLabel(
                "Administrator Dashboard",
                SwingConstants.CENTER
        );
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        mainPanel.add(heading, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Inventory", createInventoryPanel());
        tabs.addTab("Returns", createReturnsPanel());
        tabs.addTab("Overdue Reports", createOverduePanel());

        mainPanel.add(tabs, BorderLayout.CENTER);

        add(mainPanel);
    }

    // INVENTORY MANAGEMENT

    private JPanel createInventoryPanel() {

        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {
                "Asset ID", "Name", "Category",
                "Location", "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        assetTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(assetTable);

        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttons = new JPanel();

        JButton addButton = new JButton("Add Asset");
        JButton updateButton = new JButton("Update Asset");
        JButton removeButton = new JButton("Remove Asset");
        JButton refreshButton = new JButton("Refresh");

        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(removeButton);
        buttons.add(refreshButton);

        panel.add(buttons, BorderLayout.SOUTH);

        addButton.addActionListener(e -> addAsset());
        updateButton.addActionListener(e -> updateAsset());
        removeButton.addActionListener(e -> removeAsset());
        refreshButton.addActionListener(e -> refreshAssetTable());

        return panel;
    }

    private void refreshAssetTable() {

        tableModel.setRowCount(0);

        for (Asset asset : assetManager.getAllAssets()) {

            tableModel.addRow(new Object[]{
                    asset.getAssetID(),
                    asset.getName(),
                    asset.getCategory(),
                    asset.getLocation(),
                    asset.getAvailability()
            });
        }
    }

    private void addAsset() {

        JOptionPane.showMessageDialog(
                this,
                "The Add Asset form will be connected to the asset subclasses."
        );
    }

    private void updateAsset() {

        JOptionPane.showMessageDialog(
                this,
                "Select an asset to update. The update form will be added next."
        );
    }

    private void removeAsset() {

        int selectedRow = assetTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select an asset first."
            );
            return;
        }

        String assetId = tableModel.getValueAt(selectedRow, 0).toString();

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to remove this asset?",
                "Confirm Removal",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {

            try {
                boolean removed = assetManager.removeAsset(assetId);

                if (removed) {
                    JOptionPane.showMessageDialog(this, "Asset removed.");
                    refreshAssetTable();
                } else {
                    JOptionPane.showMessageDialog(this, "Asset not found.");
                }

            } catch (IllegalStateException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    // RETURN PROCESSING

    private JPanel createReturnsPanel() {

        JPanel panel = new JPanel(new BorderLayout());

        JLabel message = new JLabel(
                "Return Processing",
                SwingConstants.CENTER
        );

        JButton processButton = new JButton("Process Return");

        processButton.addActionListener(e ->
                JOptionPane.showMessageDialog(
                        this,
                        "Return processing will be connected to CheckoutManager."
                )
        );

        panel.add(message, BorderLayout.CENTER);
        panel.add(processButton, BorderLayout.SOUTH);

        return panel;
    }

    // OVERDUE REPORTS

    private JPanel createOverduePanel() {

        JPanel panel = new JPanel(new BorderLayout());

        JLabel message = new JLabel(
                "Overdue Loan Reports",
                SwingConstants.CENTER
        );

        JButton viewButton = new JButton("View Overdue Loans");

        viewButton.addActionListener(e ->
                JOptionPane.showMessageDialog(
                        this,
                        "Overdue tracking will be connected to LoanRecord."
                )
        );

        panel.add(message, BorderLayout.CENTER);
        panel.add(viewButton, BorderLayout.SOUTH);

        return panel;
    }
}

