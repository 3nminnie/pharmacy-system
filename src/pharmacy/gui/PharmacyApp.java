package pharmacy.gui;

import javax.swing.SwingUtilities;

/**
 * Main class. Run this to start the system.
 */
public class PharmacyApp {

    public static void main(String[] args) {
        GuiUtil.applySystemLookAndFeel();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
