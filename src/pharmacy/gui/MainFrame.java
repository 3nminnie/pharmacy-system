package pharmacy.gui;

import pharmacy.model.Pharmacist;

import javax.swing.*;
import java.awt.*;


public class MainFrame extends JFrame {

    private final Pharmacist currentUser;
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(Pharmacist currentUser) {
        super("Pharmacy Stock & Prescription System");
        this.currentUser = currentUser;
        buildUi();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1100, 650));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(GuiUtil.BACKGROUND);

        root.add(buildTopBar(), BorderLayout.NORTH);

        
        tabs.setFont(GuiUtil.BOLD_FONT);
        tabs.addTab("Dashboard", new DashboardPanel());
        tabs.addTab("Medicine", new MedicinePanel());          
        tabs.addTab("Supplier", new SupplierPanel());
        tabs.addTab("Customer", new CustomerPanel());          
        tabs.addTab("Prescription", new PrescriptionPanel());  
        if (isAdmin()) {
            tabs.addTab("Staff", new StaffPanel(currentUser));
        }
        root.add(tabs, BorderLayout.CENTER);

        
        tabs.addChangeListener(e -> refreshSelectedTab());

        setContentPane(root);
        refreshSelectedTab();   // load the dashboard on start
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(GuiUtil.PRIMARY);
        bar.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("Pharmacy System");
        title.setFont(new Font(GuiUtil.FONT_NAME, Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        bar.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JLabel who = new JLabel("Logged in: " + currentUser.getName()
                + " (" + currentUser.getRole() + ")");
        who.setFont(GuiUtil.LABEL_FONT);
        who.setForeground(Color.WHITE);
        JButton logout = GuiUtil.createButton("Logout", GuiUtil.PRIMARY_DK);
        logout.addActionListener(e -> logout());
        right.add(who);
        right.add(logout);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(currentUser.getRole());
    }

    private void refreshSelectedTab() {
        Component selected = tabs.getSelectedComponent();
        if (selected instanceof Refreshable) {
            ((Refreshable) selected).refresh();
        }
    }

    private void logout() {
        if (GuiUtil.confirm(this, "Do you want to log out?")) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
