package pharmacy.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * The HSLA Pharmacy logo, drawn with Java 2D so it stays sharp at any size
 * and needs no image file: a teal rounded square with a white medical cross,
 * next to the words "HSLA" and "PHARMACY".
 */
public class Logo extends JComponent {

    public static final String NAME = "HSLA Pharmacy";

    private static final Color TEAL_LIGHT = new Color(0x26, 0xA6, 0x9A);
    private static final Color LEAF = new Color(0x8B, 0xC3, 0x4A);

    private final int markSize;
    private final boolean onDark;     // true = white text for a dark background

    /**
     * @param markSize height of the logo in pixels
     * @param onDark   true for white text (on the teal bar), false for teal text (on white)
     */
    public Logo(int markSize, boolean onDark) {
        this.markSize = markSize;
        this.onDark = onDark;
        setOpaque(false);
        setMinimumSize(getPreferredSize());
        setToolTipText(NAME);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        smooth(g2);
        int y = (getHeight() - markSize) / 2;
        int x = getLayoutX();
        drawMark(g2, x, y, markSize);

        int textX = x + markSize + markSize / 4;
        Color main = onDark ? Color.WHITE : GuiUtil.PRIMARY_DK;
        Color sub = onDark ? new Color(0xD5, 0xEC, 0xEA) : GuiUtil.PRIMARY;

        Font big = new Font(GuiUtil.FONT_NAME, Font.BOLD, Math.round(markSize * 0.56f));
        g2.setFont(big);
        g2.setColor(main);
        FontMetrics fm = g2.getFontMetrics();
        int bigBaseline = y + Math.round(markSize * 0.58f);
        g2.drawString("HSLA", textX, bigBaseline);
        int bigWidth = fm.stringWidth("HSLA");

        // "PHARMACY" spread out to the same width as "HSLA"
        Font small = new Font(GuiUtil.FONT_NAME, Font.BOLD, Math.max(8, Math.round(markSize * 0.2f)));
        g2.setFont(small);
        g2.setColor(sub);
        drawSpaced(g2, "PHARMACY", textX, y + Math.round(markSize * 0.92f), bigWidth);
        g2.dispose();
    }

    // Centre the whole logo if the component is wider than needed
    private int getLayoutX() {
        int needed = preferredWidth();
        return Math.max(0, (getWidth() - needed) / 2);
    }

    private int preferredWidth() {
        FontMetrics fm = getFontMetrics(new Font(GuiUtil.FONT_NAME, Font.BOLD, Math.round(markSize * 0.56f)));
        return markSize + markSize / 4 + fm.stringWidth("HSLA") + 2;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(preferredWidth(), markSize);
    }

    private static void drawSpaced(Graphics2D g2, String text, int x, int baseline, int width) {
        FontMetrics fm = g2.getFontMetrics();
        int plain = fm.stringWidth(text);
        float gap = text.length() > 1 ? Math.max(0, (width - plain) / (float) (text.length() - 1)) : 0;
        float cx = x;
        for (char c : text.toCharArray()) {
            g2.drawString(String.valueOf(c), cx, baseline);
            cx += fm.charWidth(c) + gap;
        }
    }

    private static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /** Draws the square mark (teal tile, white cross, small green leaf) at x, y. */
    public static void drawMark(Graphics2D g2, int x, int y, int size) {
        float arc = size * 0.44f;
        g2.setPaint(new GradientPaint(x, y, TEAL_LIGHT, x + size, y + size, GuiUtil.PRIMARY_DK));
        g2.fill(new RoundRectangle2D.Float(x, y, size, size, arc, arc));

        // thin white ring on the tile edge, so it also stands out on the teal bar
        g2.setColor(new Color(255, 255, 255, 90));
        g2.setStroke(new BasicStroke(Math.max(1f, size * 0.03f)));
        float inset = size * 0.015f;
        g2.draw(new RoundRectangle2D.Float(x + inset, y + inset, size - 2 * inset, size - 2 * inset, arc, arc));

        // white medical cross
        float arm = size * 0.22f;
        float len = size * 0.60f;
        float cx = x + size / 2f;
        float cy = y + size / 2f;
        float r = arm * 0.35f;
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Float(cx - arm / 2, cy - len / 2, arm, len, r, r));
        g2.fill(new RoundRectangle2D.Float(cx - len / 2, cy - arm / 2, len, arm, r, r));

        // small green leaf in the corner: health and care
        if (size >= 24) {
            float leaf = size * 0.2f;
            float lx = x + size * 0.70f;
            float ly = y + size * 0.70f;
            java.awt.geom.Path2D.Float path = new java.awt.geom.Path2D.Float();
            path.moveTo(lx, ly + leaf);
            path.quadTo(lx, ly, lx + leaf, ly);
            path.quadTo(lx + leaf, ly + leaf, lx, ly + leaf);
            path.closePath();
            g2.setColor(LEAF);
            g2.fill(path);
        }
    }

    /** The square mark as an image, for window icons. */
    public static BufferedImage markImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        smooth(g2);
        drawMark(g2, 0, 0, size);
        g2.dispose();
        return img;
    }

    /** Icons in several sizes so Windows can pick the sharpest one for the title bar and taskbar. */
    public static List<Image> windowIcons() {
        List<Image> icons = new ArrayList<Image>();
        for (int size : new int[] {16, 20, 24, 32, 40, 48, 64, 128, 256}) {
            icons.add(markImage(size));
        }
        return icons;
    }

    /** The full logo (mark + words) as an image, e.g. for saving as a PNG. */
    public static BufferedImage fullImage(int height, boolean onDark) {
        Logo logo = new Logo(height, onDark);
        Dimension d = logo.getPreferredSize();
        int pad = height / 4;
        BufferedImage img = new BufferedImage(d.width + 2 * pad, d.height + 2 * pad, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        smooth(g2);
        if (onDark) {
            g2.setColor(GuiUtil.PRIMARY);
            g2.fillRect(0, 0, img.getWidth(), img.getHeight());
        }
        logo.setSize(d);
        g2.translate(pad, pad);
        logo.paintComponent(g2);
        g2.dispose();
        return img;
    }
}
