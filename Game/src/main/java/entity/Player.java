package entity;

import game.GamePanel;
import game.KeyHandler;
import item.Equipment;
import item.weapon.Weapon;
import entity.monster.Monster;
import entity.monster.Specialist;
import item.Inventory;
import item.ItemType;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Player extends Entity {

    public final Inventory inventory = new Inventory();
    public final Equipment equipment = new Equipment();

    private static final int DRAW_SIZE = 64;
    private static final int WALK_FRAME_COUNT = 4;
    private static final List<String> DIRECTIONS = List.of(
        "up",
        "up_right",
        "right",
        "down_right",
        "down",
        "down_left",
        "left",
        "up_left"
    );
    private int swingFrames;
    private int chargeAge, heldTicks, swingReach, recoil;
    private Weapon chargingWeapon;
    private boolean released;
    private boolean menuInput;
    private Map<String, BufferedImage[]> walkFrames = Map.of();

    public double facingX, facingY;
    KeyHandler keyH;

    public Player(GamePanel gp, KeyHandler keyH) {
        super(gp, WALK_FRAME_COUNT);
        this.keyH = keyH;
    }

    public void setDefaultValue() {
        x = 352;
        y = 256;
        speed = 4;
        direction = "down";
        spriteCounter = 0;
        spriteNum = 1;

        maxHp = 20;
        hp = maxHp;
        attackPower = 1;
        alive = true;
        if (walkFrames.isEmpty()) {
            getPlayerImage();
        }

        facingX = 1;
        facingY = 0;
        shootCooldown = 0;
        swingFrames = 0;
        cancelAttackCharge();

        // TODO (Shop M6): Bỏ hoặc điều chỉnh đồ khởi đầu sau khi hoàn thiện ShopScreen
        inventory.add(ItemType.SANDBAG, 2);
        inventory.add(ItemType.AUTOTURRET, 1);
        inventory.add(ItemType.PAPER, 5);
        inventory.add(ItemType.CONCRETE, 4);
    }

    public void getPlayerImage() {
        Map<String, BufferedImage[]> framesByDirection = new HashMap<>();
        for (String facing : DIRECTIONS) {
            BufferedImage[] frames = new BufferedImage[WALK_FRAME_COUNT];
            for (int frame = 0; frame < frames.length; frame++) {
                frames[frame] = loadFrame(facing, frame + 1);
            }
            framesByDirection.put(facing, frames);
        }
        walkFrames = Map.copyOf(framesByDirection);
    }

    private BufferedImage loadFrame(String facing, int frame) {
        return gp.assets.getImage("player/player_" + facing + "_" + frame);
    }

    /** Đọc bàn phím thành vector hướng đi (đi chéo được chuẩn hoá). */
    @Override
    public void setAction() {
        if (menuInput || gp.crafting.isOpen()) {
            moving = false;
            dx = 0;
            dy = 0;
            return;
        }
        int mx = (keyH.rightPressed ? 1 : 0) - (keyH.leftPressed ? 1 : 0);
        int my = (keyH.downPressed ? 1 : 0) - (keyH.upPressed ? 1 : 0);

        moving = mx != 0 || my != 0;

        if (mx != 0 && my != 0) {
            dx = mx / Math.sqrt(2);
            dy = my / Math.sqrt(2);
            String vertical = my < 0 ? "up" : "down";
            direction = vertical + (mx < 0 ? "_left" : "_right");
            if(moving){
                facingX = dx;
                facingY = dy;
            }
            return;
        }

        dx = mx;
        dy = my;
        if(moving){
            facingX = dx;
            facingY = dy;
        }

        if (mx != 0) {
            direction = mx > 0 ? "right" : "left";
        } else if (my != 0) {
            direction = my > 0 ? "down" : "up";
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (invincibleCounter > 0 || !alive) {
            return;
        }
        super.takeDamage(amount);
        invincibleCounter = 45;
    }

    @Override
    public void update() { update(false); }

    public void update(boolean inMenu) {
        menuInput = inMenu;
        if (swingFrames > 0) swingFrames--;
        if (recoil > 0) recoil--;
        if (!inMenu && keyH.slotPressed >= 0 && !gp.crafting.isOpen() && !gp.items.isInventoryOpen()) equipment.select(keyH.slotPressed);
        if (keyH.debugDamagePressed) takeDamage(1);
        super.update();
        if (inMenu) cancelAttackCharge();
        else updateAttack();
        menuInput = false;
    }

    public void cancelAttackCharge() {
        chargingWeapon = null;
        chargeAge = heldTicks = 0;
        released = false;
    }

    private void updateAttack() {
        if (shootCooldown > 0) shootCooldown--;
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen()) return;

        Weapon weapon = equipment.weapon();
        if (chargingWeapon != null && chargingWeapon != weapon) cancelAttackCharge();
        if (chargingWeapon == null) {
            boolean wantsAttack = keyH.attackTapped || (weapon.automatic() && keyH.shootPressed);
            if (!wantsAttack || shootCooldown > 0) return;
            chargingWeapon = weapon;
        } else {
            chargeAge++;
        }

        if (!keyH.shootPressed) released = true;
        if (!released) heldTicks = Math.min(heldTicks + 1, fullChargeFrames());

        boolean automaticShot = weapon.automatic() && heldTicks == fullChargeFrames();
        if (!released && !automaticShot) return;
        if (chargeAge < weapon.windupFrames(gp.FPS)) return;
        if (shootCooldown > 0) {
            if (released) cancelAttackCharge();
            return;
        }

        double power = (double) heldTicks / fullChargeFrames();
        int baseDamage = equipment.damage();
        int damage = baseDamage + (int) Math.round(baseDamage * power);
        if (!automaticShot || released) cancelAttackCharge();
        shootCooldown = weapon.cooldown;
        if (weapon.melee()) swingWeapon(weapon, power, damage);
        else fireProjectile(weapon, power, damage);
    }

    private int fullChargeFrames() {
        return 2 * gp.FPS;
    }

    private void swingWeapon(Weapon weapon, double power, int damage) {
        swingFrames = 10;
        swingReach = (int) Math.round(weapon.reach * (1 + 0.6 * power));
        if (!gp.isInCourtyard()) return;
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (inSwingArc(monster)) monster.takeDamage(damage);
        }
    }

    private boolean inSwingArc(Monster monster) {
        if (!monster.alive || monster instanceof Specialist specialist && specialist.airborne()) return false;
        double dx = monster.getCenterX() - getCenterX();
        double dy = monster.getCenterY() - getCenterY();
        double distance = Math.hypot(dx, dy);
        double forwardDistance = dx * facingX + dy * facingY;
        return distance <= swingReach && forwardDistance >= distance * 0.15;
    }

    private void fireProjectile(Weapon weapon, double power, int damage) {
        Projectile shot = new Projectile(gp, x, y, facingX, facingY, Projectile.Team.PLAYER_SIDE,
                weapon.projectileSprite(), true, weapon.projectileSpeed(), damage);
        shot.configurePlayerShot(weapon, power);
        gp.projectiles.addLast(shot);
        recoil = 6;
    }

    @Override
    public void draw(Graphics2D g2) {
        BufferedImage[] frames = walkFrames.get(direction);
        if (frames == null) return;

        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int drawY = y + gp.tileSize - DRAW_SIZE;

        Graphics2D playerG = (Graphics2D) g2.create();
        if (invincibleCounter > 0 && (invincibleCounter / 5) % 2 == 0) {
            playerG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        }
        playerG.translate(-facingX * recoil * .55, -facingY * recoil * .55);
        playerG.drawImage(
            frames[spriteNum - 1],
            drawX,
            drawY,
            DRAW_SIZE,
            DRAW_SIZE,
            null
        );
        drawChargeMeter(playerG, drawX, drawY);
        drawSwing(playerG);
        playerG.dispose();
        int barX = drawX + (DRAW_SIZE - 40) / 2;
        int barY = Math.max(1, drawY - 6);
        g2.setColor(new java.awt.Color(24, 28, 32));
        g2.fillRect(barX - 1, barY - 1, 42, 7);
        g2.setColor(hp * 3 > maxHp ? new java.awt.Color(92, 222, 122) : new java.awt.Color(245, 93, 83));
        g2.fillRect(barX, barY, (int) (40 * Math.clamp((double) hp / maxHp, 0, 1)), 5);
    }

    private void drawChargeMeter(Graphics2D playerG, int drawX, int drawY) {
        if (chargingWeapon != null) {
            playerG.setColor(new java.awt.Color(39, 33, 31));
            playerG.fillRect(drawX + 12, drawY - 15, 40, 5);
            playerG.setColor(new java.awt.Color(255, 194, 79));
            playerG.fillRect(drawX + 12, drawY - 15, Math.max(1, 40 * heldTicks / fullChargeFrames()), 5);
        }
        if (chargingWeapon != null && released && chargeAge < chargingWeapon.windupFrames(gp.FPS)) {
            playerG.setColor(java.awt.Color.WHITE);
            playerG.fillRect(drawX + 12, drawY - 10, 40 * chargeAge / chargingWeapon.windupFrames(gp.FPS), 2);
        }
    }

    private void drawSwing(Graphics2D playerG) {
        if (swingFrames > 0 && equipment.weapon().melee()) {
            int r = swingReach;
            int angle = (int) Math.toDegrees(Math.atan2(-facingY, facingX));
            playerG.setColor(new java.awt.Color(255, 224, 134, 12 * swingFrames));
            playerG.fillArc((int)getCenterX()-r, (int)getCenterY()-r, 2*r, 2*r, angle-80, (11-swingFrames)*16);
            playerG.drawImage(gp.assets.getImage(equipment.weapon().icon),
                    (int)(getCenterX()+facingX*32)-14, (int)(getCenterY()+facingY*32)-14, 28, 28, null);
        }
    }
}
