package ui;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.text.AttributedString;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nguồn font UI thống nhất cho toàn bộ game:
 * ưu tiên Segoe UI giúp hiển thị dấu tiếng Việt (Ô, Ổ, Ộ, Đ, Ư...) rõ nét ở mọi cỡ chữ,
 * đồng thời tự động fallback sang SansSerif cho các ký hiệu đặc biệt (✓, ⚠, ◀, ▶).
 */
public final class UIFont {
    private static final String PRIMARY = resolvePrimaryFamily();
    private static final ConcurrentHashMap<Long, Font> PRIMARY_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Font> FALLBACK_CACHE = new ConcurrentHashMap<>();

    private UIFont() {}

    private static String resolvePrimaryFamily() {
        Set<String> installed = Set.of(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        if (installed.contains("Segoe UI")) return "Segoe UI";
        if (installed.contains("Tahoma")) return "Tahoma";
        return Font.SANS_SERIF;
    }

    public static Font of(int style, int size) {
        long key = (((long) style) << 32) | (size & 0xffffffffL);
        return PRIMARY_CACHE.computeIfAbsent(key, k -> new Font(PRIMARY, style, size));
    }

    public static Font fallback(int style, int size) {
        long key = (((long) style) << 32) | (size & 0xffffffffL);
        return FALLBACK_CACHE.computeIfAbsent(key, k -> new Font(Font.SANS_SERIF, style, size));
    }

    public static Font bold(int size) {
        return of(Font.BOLD, size);
    }

    public static Font plain(int size) {
        return of(Font.PLAIN, size);
    }

    public static void enableTextAntialiasing(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    public static int stringWidth(Graphics2D g, String text, int style, int size) {
        if (text == null || text.isEmpty()) return 0;
        Font primary = of(style, size);
        if (primary.canDisplayUpTo(text) == -1) {
            return g.getFontMetrics(primary).stringWidth(text);
        }
        Font fb = fallback(style, size);
        FontMetrics pm = g.getFontMetrics(primary);
        FontMetrics fm = g.getFontMetrics(fb);
        int width = 0;
        int len = text.length();
        int i = 0;
        while (i < len) {
            boolean usePrimary = primary.canDisplay(text.charAt(i));
            int start = i;
            while (i < len && primary.canDisplay(text.charAt(i)) == usePrimary) {
                i++;
            }
            String run = text.substring(start, i);
            width += (usePrimary ? pm : fm).stringWidth(run);
        }
        return width;
    }

    public static void draw(Graphics2D g, String text, int x, int baseline, int style, int size) {
        if (text == null || text.isEmpty()) return;
        enableTextAntialiasing(g);
        Font primary = of(style, size);
        if (primary.canDisplayUpTo(text) == -1) {
            g.setFont(primary);
            g.drawString(text, x, baseline);
            return;
        }
        Font fb = fallback(style, size);
        AttributedString as = new AttributedString(text);
        as.addAttribute(TextAttribute.FONT, primary);
        int len = text.length();
        int i = 0;
        while (i < len) {
            if (!primary.canDisplay(text.charAt(i))) {
                int start = i;
                while (i < len && !primary.canDisplay(text.charAt(i))) {
                    i++;
                }
                as.addAttribute(TextAttribute.FONT, fb, start, i);
            } else {
                i++;
            }
        }
        g.drawString(as.getIterator(), x, baseline);
    }

    public static void drawCentered(Graphics2D g, String text, int cx, int baseline, int style, int size) {
        int w = stringWidth(g, text, style, size);
        draw(g, text, cx - w / 2, baseline, style, size);
    }
}
