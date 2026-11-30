package game;

import item.Equipment;
import item.EquipmentType;
import item.weapon.Weapon;
import item.weapon.Weapons;
import java.util.List;
import item.ItemType;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Physical stations on the workshop floor. The wave clock keeps running while shopping. */
public final class BaseStations {
    private static final Rectangle HEAL = new Rectangle(740, 305, 64, 64);
    private static final Rectangle BENCH = new Rectangle(484, 170, 102, 46);
    private static final List<Weapon> OFFERS = Weapons.CATALOG;
    private final GamePanel gp;
    private boolean open;
    private int selected;
    private int healTicks;
    private String feedback = "";

    BaseStations(GamePanel gp) { this.gp = gp; }
    static Rectangle weaponBench() { return new Rectangle(BENCH); }
    public boolean isOpen() { return open && gp.gameState == GameState.WORKSHOP; }

    void reset() {
        open = false;
        selected = 0;
        healTicks = 0;
        feedback = "";
    }

    private boolean nearBench() {
        Rectangle reach = weaponBench();
        reach.grow(30, 32);
        return reach.intersects(gp.player.getHitbox());
    }

    void updateHealing() {
        if (gp.gameState != GameState.WORKSHOP || !gp.player.alive || gp.player.hp >= gp.player.maxHp
                || !HEAL.contains(gp.player.getCenterX(), gp.player.getCenterY())) {
            healTicks = 0;
            return;
        }
        if (++healTicks >= gp.FPS) {
            int heal = 2 + gp.player.equipment.count(EquipmentType.MEDICAL_KIT);
            gp.player.hp = Math.min(gp.player.maxHp, gp.player.hp + heal);
            healTicks = 0;
        }
    }

    void handleInput() {
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen()) return;
        var keys = gp.keyH;
        if (!open) {
            if (keys.interactPressed && nearBench()) {
                open = true;
                feedback = "";
                keys.interactPressed = false;
            }
            return;
        }
        if (keys.navDownPressed || keys.pausePressed) {
            open = false;
            keys.pausePressed = false;
            return;
        }
        if (keys.navLeftPressed || keys.navRightPressed || keys.navUpPressed || keys.navDownPressed) {
            selected = Math.floorMod(selected + (keys.navUpPressed || keys.navLeftPressed ? -1 : 1), OFFERS.size());
            feedback = "";
        }
        if (keys.slotPressed >= 0 && gp.player.equipment.level(OFFERS.get(selected)) > 0) {
            gp.player.equipment.assign(OFFERS.get(selected), keys.slotPressed);
            feedback = "Đã gán ô " + (keys.slotPressed + 1);
        }
        if (keys.interactPressed) {
            keys.interactPressed = false;
            transact();
        }
    }

    private void transact() {
        Weapon weapon = OFFERS.get(selected);
        var gear = gp.player.equipment;
        if (gear.level(weapon) == 0) {
            if (!gp.waveManager.spendAtArmory(weapon.price, weapon.melee())) {
                feedback = gp.waveManager.getScore()<weapon.price ? "Thiếu điểm" : "Giữ điểm mua kiếm để phá khiên";
                return;
            }
            gear.acquire(weapon);
            feedback = "Đã mua · Ô " + (gear.activeSlot() + 1);
        } else if (gear.level(weapon) == Equipment.MAX_WEAPON_LEVEL) {
            feedback = "Đã đạt cấp tối đa";
        } else {
            feedback = gear.upgrade(weapon, gp) ? "Đã nâng cấp" : "Thiếu điểm hoặc vật liệu";
        }
    }

    void drawFloor(Graphics2D g) {
        g.setColor(new Color(32, 67, 60));
        g.fillRect(HEAL.x, HEAL.y, 64, 64);
        g.setColor(new Color(89, 167, 137));
        g.fillRect(HEAL.x + 4, HEAL.y + 4, 56, 56);
        g.setColor(new Color(218, 253, 223));
        g.fillRect(HEAL.x + 26, HEAL.y + 15, 12, 34);
        g.fillRect(HEAL.x + 15, HEAL.y + 26, 34, 12);
        g.setColor(new Color(52, 36, 31));
        g.fillRect(BENCH.x + 5, BENCH.y + 23, 9, 23);
        g.fillRect(BENCH.x + 88, BENCH.y + 23, 9, 23);
        g.fillRect(BENCH.x, BENCH.y, BENCH.width, 31);
        g.setColor(new Color(174, 125, 77));
        g.fillRect(BENCH.x + 3, BENCH.y + 3, BENCH.width - 6, 20);
        g.drawImage(gp.assets.getImage("items/electric_gun"), BENCH.x + 35, BENCH.y - 15, 38, 38, null);
        label(g, "Ô hồi máu", HEAL.x + 32, HEAL.y + 82);
        label(g, nearBench() ? "[E]  Bàn vũ khí" : "Bàn vũ khí", BENCH.x + 51, BENCH.y - 20);
    }

    private void label(Graphics2D g, String text, int cx, int baseline) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        int width = g.getFontMetrics().stringWidth(text);
        g.setColor(new Color(24, 28, 34, 220));
        g.fillRect(cx - width / 2 - 6, baseline - 16, width + 12, 21);
        g.setColor(Color.WHITE);
        g.drawString(text, cx - width / 2, baseline);
    }

    void drawShop(Graphics2D g) {
        if (!isOpen()) return;
        int x = (gp.screenWidth - 600) / 2, y = (gp.screenHeight - 246) / 2;
        g.setColor(new Color(9, 15, 22, 170));
        g.fillRect(0, 0, gp.screenWidth, gp.screenHeight);
        g.setColor(new Color(32, 44, 53));
        g.fillRect(x, y, 600, 246);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.setColor(Color.WHITE);
        g.drawString("Kho vũ khí", x+20, y+31);
        g.setFont(g.getFont().deriveFont(15f));
        g.drawImage(gp.assets.getImage("items/coin"), x+470, y+9, 23, 23, null);
        g.drawString(String.valueOf(gp.waveManager.getScore()), x+500, y+28);
        var gear = gp.player.equipment;
        for (int i=0; i<OFFERS.size(); i++) {
            Weapon w = OFFERS.get(i);
            int cx=x+17+i*114, cy=y+48;
            g.setColor(i==selected ? new Color(248,198,101) : new Color(90,107,113));
            g.fillRect(cx,cy,108,98);
            g.setColor(new Color(49,64,74));
            g.fillRect(cx+2,cy+2,104,94);
            g.drawImage(gp.assets.getImage(w.icon),cx+30,cy+4,49,49,null);
            g.setColor(Color.WHITE);
            g.drawString(w.label,cx+(108-g.getFontMetrics().stringWidth(w.label))/2,cy+72);
            for (int n=0;n < Equipment.MAX_WEAPON_LEVEL;n++) {
                g.setColor(n<gear.level(w) ? new Color(246,199,102) : new Color(98,110,117));
                g.fillRect(cx+19+n*18,cy+81,15,4);
            }
        }
        var w=OFFERS.get(selected);
        int lv=gear.level(w);
        g.setColor(Color.WHITE);
        g.drawString(lv==0 ? "E  Mua" : lv == Equipment.MAX_WEAPON_LEVEL ? "Cấp tối đa" : "E  Nâng cấp",x+19,y+178);
        if (lv < Equipment.MAX_WEAPON_LEVEL) {
            cost(g, "items/coin", lv==0?w.price:gear.upgradePrice(w), gp.waveManager.getScore(), x+144,y+159);
            if (lv>0) cost(g, ItemType.CIRCUIT.iconName(), gear.chipsRequired(w), gp.player.inventory.count(ItemType.CIRCUIT),x+239,y+159);
            if (lv>1) cost(g, ItemType.CORE.iconName(), gear.coresRequired(w), gp.player.inventory.count(ItemType.CORE),x+323,y+159);
        }
        g.setColor(new Color(252,210,132));
        g.drawString(feedback,x+18,y+205);
        g.setColor(new Color(202,216,221));
        g.drawString("A/D  Chọn       1–3  Gán ô       S  Đóng",x+18,y+232);
    }

    private void cost(Graphics2D g,String icon,int needed,int have,int x,int y) {
        g.drawImage(gp.assets.getImage(icon),x,y,24,24,null);
        g.setColor(have>=needed ? Color.WHITE : new Color(255,155,134));
        g.drawString(String.valueOf(needed),x+29,y+19);
    }
}
