package game;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Small silhouettes shared by drops, recipes and the inventory. */
final class RelicIcons {
    private RelicIcons() {}

    static BufferedImage create(String key) {
        if (!key.startsWith("items/")) return null;
        String symbol = key.substring(6);
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            switch (symbol) {
                case "calculus_heart", "hust_heart" -> {
                    g.setColor(symbol.equals("hust_heart") ? new Color(237,161,50) : new Color(226,73,110));
                    g.fillPolygon(new int[]{2,7,12,16,21,26,30,29,16,3}, new int[]{10,5,5,9,5,5,10,17,29,17},10);
                    g.setColor(Color.WHITE);
                    g.fillRect(7,9,5,3);
                    if (symbol.equals("hust_heart")) g.drawString("H",12,21);
                }
                case "grade_a", "spellbook" -> {
                    g.setColor(symbol.equals("grade_a") ? new Color(242,220,171) : new Color(88,193,163));
                    g.fillRoundRect(5,3,23,26,4,4);
                    g.setColor(new Color(49,68,80));
                    g.fillRect(6,4,3,24);
                    g.setFont(new Font("Serif",Font.BOLD,18));
                    g.drawString(symbol.equals("grade_a") ? "A" : "Σ",11,23);
                }
                case "pendant" -> {
                    g.setColor(new Color(255,201,105));
                    g.setStroke(new BasicStroke(2));
                    g.drawArc(5,-6,22,26,180,180);
                    g.setColor(new Color(161,123,238));
                    g.fillPolygon(new int[]{16,24,16,8},new int[]{14,21,30,21},4);
                    g.setColor(Color.WHITE); g.drawLine(12,21,16,17);
                }
                case "dice" -> {
                    g.setColor(new Color(174,218,242)); g.fillRoundRect(4,4,24,24,7,7);
                    g.setColor(new Color(47,62,92));
                    for (int[] dot : new int[][]{{8,8},{20,8},{14,14},{8,20},{20,20}}) g.fillOval(dot[0],dot[1],4,4);
                }
                case "companion" -> {
                    g.setColor(new Color(228,157,116)); g.fillOval(3,3,16,17);
                    g.setColor(new Color(81,55,71)); g.fillArc(2,2,18,17,0,190);
                    g.setColor(new Color(235,105,126)); g.fillRoundRect(3,18,18,12,5,5);
                    g.setColor(new Color(116,203,224)); g.fillPolygon(new int[]{15,29,27,22,17},new int[]{15,15,24,30,24},5);
                }
                case "artillery" -> {
                    g.setColor(new Color(148,177,188)); g.setStroke(new BasicStroke(8)); g.drawLine(11,22,24,7);
                    g.setColor(new Color(64,79,91)); g.fillRoundRect(3,20,24,8,4,4);
                    g.setColor(new Color(234,172,74)); g.fillOval(6,21,9,9); g.fillOval(18,21,9,9);
                }
                case "bomb" -> {
                    g.setColor(new Color(45,60,68)); g.fillRoundRect(2,13,28,14,9,9);
                    g.setColor(new Color(138,158,143)); g.fillOval(4,8,24,15);
                    g.setColor(new Color(229,180,79)); g.fillOval(9,10,14,9);
                    g.setColor(new Color(203,66,69)); g.fillOval(13,11,6,5);
                }
                default -> { return null; }
            }
        } finally { g.dispose(); }
        return image;
    }
}
