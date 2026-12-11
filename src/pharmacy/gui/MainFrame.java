package pharmacy.gui;

import pharmacy.model.Pharmacist;

import javax.swing.*;
import java.awt.*;


public class MainFrame extends JFrame {

    private final Pharmacist currentUser;
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(Pharmacist currentUser) {
        super(Logo.NAME + " - Stock & Prescription System");
        setIconImages(Logo.windowIcons());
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
        tabs.addTab("Stock In", new StockInPanel());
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

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brand.setOpaque(false);
        brand.add(new Logo(48, true));
        JLabel subtitle = new JLabel("Stock & Prescription System");
        subtitle.setFont(new Font(GuiUtil.FONT_NAME, Font.PLAIN, 16));
        subtitle.setForeground(new Color(0xD5, 0xEC, 0xEA));
        brand.add(subtitle);
        bar.add(brand, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JLabel who = new JLabel("Logged in: " + currentUser.getName()
                + " (" + currentUser.getRole() + ")");
        who.setFont(GuiUtil.LABEL_FONT);
        who.setForeground(Color.WHITE);
        JButton changePassword = GuiUtil.createButton("Change password", GuiUtil.PRIMARY_DK);
        changePassword.addActionListener(e -> new ChangePasswordDialog(this).setVisible(true));
        JButton logout = GuiUtil.createButton("Logout", GuiUtil.PRIMARY_DK);
        logout.addActionListener(e -> logout());
        right.add(who);
        right.add(changePassword);
        right.add(logout);
        // keep the buttons vertically centred next to the taller logo
        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(right);
        right = rightWrap;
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
            pharmacy.service.AuthService.logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
