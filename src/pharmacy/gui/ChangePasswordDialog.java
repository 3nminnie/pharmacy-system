package pharmacy.gui;

import pharmacy.service.AuthService;
import pharmacy.service.BusinessException;

import javax.swing.*;
import java.awt.*;

/** Lets the logged-in user change their own password. */
public class ChangePasswordDialog extends JDialog {

    private final JPasswordField currentField = new JPasswordField(18);
    private final JPasswordField newField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private final AuthService authService = new AuthService();

    public ChangePasswordDialog(Component parent) {
        super(SwingUtilities.getWindowAncestor(parent), "Change my password", Dialog.ModalityType.APPLICATION_MODAL);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        GuiUtil.addFormRow(form, 0, "Current password:", currentField);
        GuiUtil.addFormRow(form, 1, "New password:", newField);
        GuiUtil.addFormRow(form, 2, "Confirm new password:", confirmField);

        JLabel hint = new JLabel("6 to 30 characters, no spaces.");
        hint.setForeground(Color.GRAY);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = 3;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 5, 0, 5);
        form.add(hint, c);

        JButton save = GuiUtil.createButton("Save");
        JButton cancel = GuiUtil.createButton("Cancel", Color.GRAY);
        save.addActionListener(e -> save());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.add(cancel);
        buttons.add(save);
        getRootPane().setDefaultButton(save);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void save() {
        try {
            authService.changePassword(new String(currentField.getPassword()),
                    new String(newField.getPassword()), new String(confirmField.getPassword()));
            GuiUtil.showInfo(this, "Your password has been changed.");
            dispose();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
        }
    }
}
