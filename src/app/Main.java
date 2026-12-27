package app;

import model.Asset;
import model.LoanRecord;
import model.User;
import service.AssetManager;
import service.CheckoutManager;
import service.FileStorageManager;
import ui.LoginFrame;
import ui.SITTheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Entry point for the Shaggar Institute of Technology (SIT)
 * IT Asset Checkout System.
 *
 * Motto: "Integrity First • Excellence Always"
 * Course: CS 2010 - Object-Oriented Programming (Electrical Group 3)
 * Package: app
 */
public class Main {

    // Relative folder inside the project root so paths work on every teammate's laptop
    private static final Path DATA_DIRECTORY = Paths.get("data");

    public static void main(String[] args) {
        // 1. Apply the shared SIT Swing styling before creating any windows
        SITTheme.applyTheme();

        // 2. Always construct and display Swing GUIs on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            try {
                // Step A: Initialize storage and seed default SIT admin + sample assets if missing
                FileStorageManager storageManager = new FileStorageManager(DATA_DIRECTORY);
                storageManager.initializeStorage();

                // Step B: Load users and assets FIRST, then rebuild LoanRecord object links
                List<User> users = storageManager.loadUsers();
                List<Asset> assets = storageManager.loadAssets();
                List<LoanRecord> loanRecords = storageManager.loadLoans(users, assets);

                // Step C: Create the service layer with shared live data in memory
                AssetManager assetManager = new AssetManager(assets, storageManager);
                CheckoutManager checkoutManager = new CheckoutManager(
                        users,
                        loanRecords,
                        assetManager,
                        storageManager
                );

                // Helpful startup check in IntelliJ's Run console
                System.out.println("===================================================");
                System.out.println("Shaggar Institute of Technology - IT Asset Checkout");
                System.out.println("Integrity First | Excellence Always");
                System.out.println("Loaded: " + users.size() + " users, "
                        + assets.size() + " assets, "
                        + loanRecords.size() + " loan records.");
                System.out.println("===================================================");

                // Step D: Launch the Login window with the shared services
                LoginFrame loginFrame = new LoginFrame(assetManager, checkoutManager);
                loginFrame.setVisible(true);

            } catch (IOException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Failed to load system data from the '" + DATA_DIRECTORY + "' folder.\n"
                                + "Details: " + ex.getMessage(),
                        "SIT Asset Checkout - Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
                ex.printStackTrace();
            }
        });
    }
}