package pharmacy.gui;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/** A simple bar chart drawn with Java2D (no external library). */
public class BarChartPanel extends JPanel {

    private String title;
    private Map<String, Double> data;
    private boolean money;

    public BarChartPanel(String title, Map<String, Double> data, boolean money) {
        this.title = title;
        this.data = data;
        this.money = money;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(420, 260));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setFont(GuiUtil.BOLD_FONT);
        g2.setColor(GuiUtil.TEXT_DARK);
        g2.drawString(title, 12, 22);

        if (data == null || data.isEmpty()) {
            g2.setFont(GuiUtil.LABEL_FONT);
            g2.setColor(Color.GRAY);
            g2.drawString("No data yet", getWidth() / 2 - 40, getHeight() / 2);
            return;
        }

        double max = 0;
        for (double v : data.values()) {
            if (v > max) {
                max = v;
            }
        }
        if (max <= 0) {
            max = 1;
        }

        int left = 14;
        int right = getWidth() - 14;
        int top = 40;
        int bottom = getHeight() - 40;
        int count = data.size();
        int slot = (right - left) / count;
        int barWidth = Math.max(10, Math.min(60, slot - 14));

        g2.setColor(new Color(0xDDDDDD));
        g2.drawLine(left, bottom, right, bottom);

        Font small = new Font(GuiUtil.FONT_NAME, Font.PLAIN, 12);
        g2.setFont(small);
        FontMetrics fm = g2.getFontMetrics();

        int i = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            double value = e.getValue();
            int height = (int) ((bottom - top - 18) * value / max);
            int x = left + i * slot + (slot - barWidth) / 2;
            int y = bottom - height;

            g2.setColor(GuiUtil.PRIMARY);
            g2.fillRoundRect(x, y, barWidth, height, 6, 6);

            String valueText = money ? String.format("%.2f", value) : String.valueOf((long) value);
            g2.setColor(GuiUtil.TEXT_DARK);
            g2.drawString(valueText, x + (barWidth - fm.stringWidth(valueText)) / 2, y - 4);

            String label = e.getKey();
            while (label.length() > 3 && fm.stringWidth(label) > slot - 2) {
                label = label.substring(0, label.length() - 2) + ".";
            }
            g2.drawString(label, left + i * slot + (slot - fm.stringWidth(label)) / 2, bottom + 16);
            i++;
        }
    }
}
