package entity;

import item.weapon.Weapons;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public final class WeaponArtPreview {
    public static void main(String[] args) throws Exception {
        var sheet = new BufferedImage(520, 160 * Weapons.CATALOG.size(), BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        int y = 0;
        for (var weapon : Weapons.CATALOG) {
            g.setColor(new Color(51, 69, 88));
            g.fillRect(0, y, 520, 159);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
            g.drawString(weapon.getClass().getSimpleName(), 20, y + 52);
            var sprite = new BufferedImage(64, 36, BufferedImage.TYPE_INT_ARGB);
            var hand = sprite.createGraphics();
            hand.translate(20, 18);
            WeaponArt.draw(hand, weapon);
            hand.dispose();
            g.drawImage(sprite, 47, y + 76, null);
            g.drawImage(sprite, 200, y + 8, 256, 144, null);
            y += 160;
        }
        g.dispose();
        var output = new File("weapon-preview.png");
        ImageIO.write(sheet, "png", output);
        System.out.println(output.getAbsolutePath());
    }
}
