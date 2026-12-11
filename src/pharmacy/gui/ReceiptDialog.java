package pharmacy.gui;

import pharmacy.model.Bill;
import pharmacy.service.ReceiptService;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;

/** Shows the receipt text. The cashier can print it or save it as a .txt file. */
public class ReceiptDialog extends JDialog {

    private JTextArea area;
    private Bill bill;

    public ReceiptDialog(Component parent, Bill bill) {
        super(SwingUtilities.getWindowAncestor(parent), "Receipt " + bill.getReceiptNo(),
                Dialog.ModalityType.APPLICATION_MODAL);
        this.bill = bill;

        area = new JTextArea(new ReceiptService().build(bill));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        area.setEditable(false);
        area.setMargin(new Insets(12, 16, 12, 16));

        JButton btnPrint = GuiUtil.createButton("Print");
        JButton btnSave = GuiUtil.createButton("Save as .txt");
        JButton btnClose = GuiUtil.createButton("Close", Color.GRAY);

        btnPrint.addActionListener(e -> print());
        btnSave.addActionListener(e -> save());
        btnClose.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.add(btnPrint);
        buttons.add(btnSave);
        buttons.add(btnClose);

        setLayout(new BorderLayout());
        add(new JScrollPane(area), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(520, 640);
        setLocationRelativeTo(parent);
    }

    private void print() {
        try {
            area.print();
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not print: " + e.getMessage());
        }
    }

    private void save() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(bill.getReceiptNo() + ".txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(chooser.getSelectedFile()))) {
            out.print(area.getText());
            GuiUtil.showInfo(this, "Receipt saved.");
        } catch (Exception e) {
            GuiUtil.showError(this, "Could not save: " + e.getMessage());
        }
    }
}
