package pharmacy.gui;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/** A simple pie chart with a legend, drawn with Java2D. */
public class PieChartPanel extends JPanel {

    private static final Color[] COLOURS = {
        new Color(0x1B, 0x7F, 0x79), new Color(0xE6, 0x7E, 0x22), new Color(0x34, 0x6F, 0xB5),
        new Color(0xC0, 0x39, 0x2B), new Color(0x8E, 0x6B, 0xBF), new Color(0x7F, 0x8C, 0x8D)
    };

    private String title;
    private Map<String, Double> data;

    public PieChartPanel(String title, Map<String, Double> data) {
        this.title = title;
        this.data = data;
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

        double total = 0;
        if (data != null) {
            for (double v : data.values()) {
                total = total + v;
            }
        }
        if (total <= 0) {
            g2.setFont(GuiUtil.LABEL_FONT);
            g2.setColor(Color.GRAY);
            g2.drawString("No data yet", getWidth() / 2 - 40, getHeight() / 2);
            return;
        }

        int size = Math.min(getHeight() - 60, getWidth() / 2 - 20);
        int x = 20;
        int y = 40;
        double start = 90;
        int i = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            double angle = 360.0 * e.getValue() / total;
            g2.setColor(COLOURS[i % COLOURS.length]);
            g2.fillArc(x, y, size, size, (int) Math.round(start), (int) -Math.round(angle));
            start = start - angle;
            i++;
        }

        // legend
        g2.setFont(new Font(GuiUtil.FONT_NAME, Font.PLAIN, 13));
        int lx = x + size + 24;
        int ly = y + 14;
        i = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            g2.setColor(COLOURS[i % COLOURS.length]);
            g2.fillRect(lx, ly - 10, 12, 12);
            g2.setColor(GuiUtil.TEXT_DARK);
            long percent = Math.round(100.0 * e.getValue() / total);
            String value = e.getValue() == Math.floor(e.getValue())
                    ? String.valueOf(e.getValue().longValue()) : String.format("%.2f", e.getValue());
            g2.drawString(e.getKey() + ": " + value + " (" + percent + "%)", lx + 18, ly);
            ly = ly + 22;
            i++;
        }
    }
}
