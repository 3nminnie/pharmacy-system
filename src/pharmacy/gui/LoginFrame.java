package pharmacy.gui;

import pharmacy.model.Pharmacist;
import pharmacy.service.AuthService;
import pharmacy.service.BusinessException;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;


public class LoginFrame extends JFrame {

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JButton loginButton = GuiUtil.createButton("Login");
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        super("Pharmacy System - Login");
        buildUi();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(540, 440);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(GuiUtil.BACKGROUND);

        // Header banner
        JPanel header = new JPanel(new GridLayout(3, 1));
        header.setBackground(GuiUtil.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(18, 10, 18, 10));
        JLabel title = new JLabel("Pharmacy Stock & Prescription System", SwingConstants.CENTER);
        title.setFont(new Font(GuiUtil.FONT_NAME, Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Please log in to continue", SwingConstants.CENTER);
        subtitle.setFont(GuiUtil.LABEL_FONT);
        subtitle.setForeground(Color.WHITE);
        header.add(title);
        header.add(subtitle);
        JLabel target = new JLabel("Database: " + pharmacy.dao.DBConnection.describeTarget(), SwingConstants.CENTER);
        target.setFont(new Font(GuiUtil.FONT_NAME, Font.PLAIN, 12));
        target.setForeground(new Color(0xD5, 0xEC, 0xEA));
        header.add(target);
        root.add(header, BorderLayout.NORTH);

        // Form
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(GuiUtil.BACKGROUND);
        form.setBorder(BorderFactory.createEmptyBorder(20, 30, 10, 30));
        GuiUtil.addFormRow(form, 0, "Username:", usernameField);
        GuiUtil.addFormRow(form, 1, "Password:", passwordField);
        root.add(form, BorderLayout.CENTER);

        // Button
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.setBackground(GuiUtil.BACKGROUND);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        buttons.add(loginButton);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);

        loginButton.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(loginButton);   // Enter key = click Login

        passwordField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    doLogin();
                }
            }
        });
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            GuiUtil.showError(this, "Please enter both username and password.");
            return;
        }

        try {
            Pharmacist user = authService.login(username, password);
            MainFrame main = new MainFrame(user);
            main.setVisible(true);
            dispose();
        } catch (BusinessException ex) {
            // e.g. "Invalid username or password"
            GuiUtil.showError(this, ex.getMessage());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not log in: " + pharmacy.dao.DBConnection.friendlyMessage(ex));
        }
    }
}
