package pharmacy.gui;

import pharmacy.dao.PharmacistDAO;
import pharmacy.model.Pharmacist;
import pharmacy.service.PasswordUtil;

import pharmacy.service.AuthService;
import pharmacy.service.Validator;
import pharmacy.service.BusinessException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;


public class StaffPanel extends JPanel implements Refreshable {

    private static final String[] ROLES = {"PHARMACIST", "ADMIN"};

    private final PharmacistDAO pharmacistDAO = new PharmacistDAO();
    private final Pharmacist currentUser;

    private final DefaultTableModel tableModel = GuiUtil.createReadOnlyModel("ID", "Name", "Phone", "Username", "Role");
    private final JTable table = new JTable(tableModel);

    private final JTextField searchField = new JTextField(20);
    private final JTextField nameField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JComboBox<String> roleBox = new JComboBox<>(ROLES);

    
    private Pharmacist selected = null;

    public StaffPanel(Pharmacist currentUser) {
        this.currentUser = currentUser;
        setLayout(new BorderLayout(10, 10));
        setBackground(GuiUtil.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(buildTop(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.EAST);
    }

    // ---------- UI building ----------

    private JPanel buildTop() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(GuiUtil.createTitle("Staff Management"), BorderLayout.WEST);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        search.setOpaque(false);
        search.add(GuiUtil.createLabel("Search:"));
        search.add(searchField);
        top.add(search, BorderLayout.EAST);

        GuiUtil.onTextChange(searchField, this::applyFilter);
        return top;
    }

    private JScrollPane buildTable() {
        GuiUtil.styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedRowIntoForm();
            }
        });
        return new JScrollPane(table);
    }

    private JPanel buildForm() {
        JPanel form = GuiUtil.titledPanel("Staff details", new BorderLayout(0, 10));
        form.setPreferredSize(new Dimension(430, 0));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GuiUtil.addFormRow(fields, 0, "Name *", nameField);
        GuiUtil.addFormRow(fields, 1, "Phone *", phoneField);
        GuiUtil.addFormRow(fields, 2, "Username *", usernameField);
        GuiUtil.addFormRow(fields, 3, "Password", passwordField);
        GuiUtil.addFormRow(fields, 4, "Role", roleBox);

        JLabel hint = new JLabel("<html><i>When updating, leave Password blank<br>to keep the current one.</i></html>");
        hint.setFont(GuiUtil.LABEL_FONT);
        hint.setForeground(Color.GRAY);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 5; c.gridwidth = 2; c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(6, 5, 0, 5);
        fields.add(hint, c);
        form.add(fields, BorderLayout.NORTH);

        JButton addBtn = GuiUtil.createButton("Add");
        JButton updateBtn = GuiUtil.createButton("Update");
        JButton deleteBtn = GuiUtil.createButton("Delete", GuiUtil.DANGER);
        JButton clearBtn = GuiUtil.createButton("Clear", Color.GRAY);

        addBtn.addActionListener(e -> addStaff());
        updateBtn.addActionListener(e -> updateStaff());
        deleteBtn.addActionListener(e -> deleteStaff());
        clearBtn.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new GridLayout(2, 2, 8, 8));
        buttons.setOpaque(false);
        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(deleteBtn);
        buttons.add(clearBtn);
        form.add(buttons, BorderLayout.CENTER);
        return form;
    }

    // ---------- Refreshable ----------

    private List<Pharmacist> staffCache = new java.util.ArrayList<>();

    @Override
    public void refresh() {
        try {
            staffCache = pharmacistDAO.findAll();
            tableModel.setRowCount(0);
            for (Pharmacist p : staffCache) {
                tableModel.addRow(new Object[]{
                        p.getId(), p.getName(), p.getPhone(), p.getUsername(), p.getRole()});
            }
            clearForm();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not load staff: " + ex.getMessage());
        }
    }

    // ---------- Actions ----------

    private void addStaff() {
        if (!validateForm(true)) {
            return;
        }
        try {
            String hash = PasswordUtil.hash(new String(passwordField.getPassword()));
            pharmacistDAO.insert(new Pharmacist(0,
                    nameField.getText().trim(),
                    phoneField.getText().trim(),
                    usernameField.getText().trim(),
                    hash,
                    (String) roleBox.getSelectedItem()));
            GuiUtil.showInfo(this, "Staff account added.");
            AuthService.log("ADD STAFF", usernameField.getText().trim());
            refresh();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not add staff: " + ex.getMessage());
        }
    }

    private void updateStaff() {
        if (selected == null) {
            GuiUtil.showError(this, "Please select a staff member in the table first.");
            return;
        }
        if (!validateForm(false)) {
            return;
        }
        try {
            String typed = new String(passwordField.getPassword());
            // blank password = keep the existing hash
            String hash = typed.isEmpty() ? selected.getPasswordHash() : PasswordUtil.hash(typed);
            pharmacistDAO.update(new Pharmacist(selected.getId(),
                    nameField.getText().trim(),
                    phoneField.getText().trim(),
                    usernameField.getText().trim(),
                    hash,
                    (String) roleBox.getSelectedItem()));
            GuiUtil.showInfo(this, "Staff account updated.");
            AuthService.log("UPDATE STAFF", usernameField.getText().trim());
            refresh();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not update staff: " + ex.getMessage());
        }
    }

    private void deleteStaff() {
        if (selected == null) {
            GuiUtil.showError(this, "Please select a staff member in the table first.");
            return;
        }
        if (selected.getId() == currentUser.getId()) {
            GuiUtil.showError(this, "You cannot delete the account you are logged in with.");
            return;
        }
        if (!GuiUtil.confirm(this, "Delete staff account \"" + selected.getUsername() + "\"?\n"
                + "They will no longer be able to log in. Their past prescriptions are kept.")) {
            return;
        }
        try {
            AuthService.requireAdmin();
            pharmacistDAO.delete(selected.getId());
            AuthService.log("DELETE STAFF", selected.getUsername());
            GuiUtil.showInfo(this, "Staff account deleted.");
            refresh();
        } catch (Exception ex) {
            GuiUtil.showError(this, "Could not delete staff: " + ex.getMessage());
        }
    }

    // ---------- Helpers ----------

    private boolean validateForm(boolean passwordRequired) {
        try {
            AuthService.requireAdmin();
            Validator.checkPersonName(nameField.getText(), "Name");
            Validator.checkPhone(phoneField.getText());
            Validator.checkUsername(usernameField.getText());
            String password = new String(passwordField.getPassword());
            if (passwordRequired || password.length() > 0) {
                Validator.checkPassword(password);
            }
            checkUsernameNotUsed();
        } catch (BusinessException ex) {
            GuiUtil.showError(this, ex.getMessage());
            return false;
        }
        return true;
    }

    // Two staff cannot have the same username
    private void checkUsernameNotUsed() throws BusinessException {
        String typed = usernameField.getText().trim();
        try {
            // Also checks deleted accounts: their usernames stay reserved so old records are not mixed up
            int exceptId = selected == null ? 0 : selected.getId();
            if (pharmacistDAO.isUsernameTaken(typed, exceptId)) {
                throw new BusinessException("Username \"" + typed + "\" is already used (also by deleted accounts).");
            }
        } catch (java.sql.SQLException e) {
            throw new BusinessException(pharmacy.dao.DBConnection.friendlyMessage(e));
        }
    }

    private void loadSelectedRowIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        int id = (Integer) tableModel.getValueAt(row, 0);
        selected = null;
        for (Pharmacist p : staffCache) {
            if (p.getId() == id) {
                selected = p;
                break;
            }
        }
        if (selected == null) {
            return;
        }
        nameField.setText(selected.getName());
        phoneField.setText(selected.getPhone());
        usernameField.setText(selected.getUsername());
        passwordField.setText("");
        roleBox.setSelectedItem(selected.getRole().toUpperCase());
    }

    private void clearForm() {
        selected = null;
        nameField.setText("");
        phoneField.setText("");
        usernameField.setText("");
        passwordField.setText("");
        roleBox.setSelectedIndex(0);
        table.clearSelection();
    }

    private void applyFilter() {
        TableRowSorter<?> sorter = (TableRowSorter<?>) table.getRowSorter();
        String text = searchField.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
        }
    }
}
