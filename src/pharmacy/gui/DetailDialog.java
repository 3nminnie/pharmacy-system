package pharmacy.gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** The window opened when a dashboard card is clicked: charts on top, a table below. */
public class DetailDialog extends JDialog {

    public DetailDialog(Component parent, String title, List<JComponent> charts,
                        String[] columns, List<Object[]> rows) {
        super(SwingUtilities.getWindowAncestor(parent), title, Dialog.ModalityType.APPLICATION_MODAL);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBackground(GuiUtil.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JLabel heading = GuiUtil.createTitle(title);
        content.add(heading, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);

        if (charts != null && !charts.isEmpty()) {
            JPanel chartRow = new JPanel(new GridLayout(1, charts.size(), 10, 0));
            chartRow.setOpaque(false);
            for (JComponent c : charts) {
                chartRow.add(c);
            }
            center.add(chartRow, BorderLayout.NORTH);
        }

        DefaultTableModel model = GuiUtil.createReadOnlyModel(columns);
        for (Object[] row : rows) {
            model.addRow(row);
        }
        JTable table = new JTable(model);
        GuiUtil.styleTable(table);
        table.setAutoCreateRowSorter(true);
        fitColumns(table);
        JScrollPane scroll = new JScrollPane(table);
        if (rows.isEmpty()) {
            scroll.setPreferredSize(new Dimension(300, 80));
        }
        center.add(scroll, BorderLayout.CENTER);
        content.add(center, BorderLayout.CENTER);

        JButton close = GuiUtil.createButton("Close", Color.GRAY);
        close.addActionListener(e -> dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(close);
        content.add(south, BorderLayout.SOUTH);

        setContentPane(content);
        int width = charts != null && charts.size() > 1 ? 900 : 760;
        setSize(width, 640);
        setLocationRelativeTo(parent);
    }

    /** Makes each column as wide as its longest text (up to 300 pixels). */
    private void fitColumns(JTable table) {
        for (int c = 0; c < table.getColumnCount(); c++) {
            int width = table.getTableHeader().getFontMetrics(table.getTableHeader().getFont())
                    .stringWidth(table.getColumnName(c)) + 30;
            for (int r = 0; r < table.getRowCount(); r++) {
                Object value = table.getValueAt(r, c);
                if (value != null) {
                    width = Math.max(width, table.getFontMetrics(table.getFont()).stringWidth(value.toString()) + 24);
                }
            }
            table.getColumnModel().getColumn(c).setMaxWidth(1000);
            table.getColumnModel().getColumn(c).setPreferredWidth(Math.min(width, 300));
            table.getColumnModel().getColumn(c).setMaxWidth(1000);
            table.getColumnModel().getColumn(c).setMinWidth(Math.min(width, 300));
        }
    }
}
