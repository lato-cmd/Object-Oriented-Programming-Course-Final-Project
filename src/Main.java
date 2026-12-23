import service.CheckoutManager;
import service.FileStorageManager;
import ui.LoginFrame;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new LoginFrame(new CheckoutManager(new FileStorageManager())).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Could not load data: " + e.getMessage());
            }
        });
    }
}
