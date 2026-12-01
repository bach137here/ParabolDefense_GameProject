package entity;

import game.GamePanel;
import game.KeyHandler;
import item.Equipment;
import item.weapon.Weapon;
import item.weapon.Hammer;
import item.weapon.MachineGun;
import entity.defense.MachineGunEmplacement;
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
    private int hammerWindupFrames, swingReach, recoil;
    private int hammerAirFrames, hammerDamage, impactFrames, muzzleFlashFrames;
    private Weapon chargingWeapon;
    private MachineGunEmplacement mannedGun;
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
        mannedGun = null;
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
        if (mannedGun != null) {
            if (mannedGun.alive) {
                dx = dy = 0;
                moving = false;
                return;
            }
            mannedGun = null;
        }
        if (menuInput || gp.crafting.isOpen() || hammerAirFrames > 0) {
            moving = false;
            dx = 0;
            dy = 0;
            return;
        }
        MachineGunEmplacement controlledGun = gp.controlledMachineGun();
        int mx = (keyH.rightPressed ? 1 : 0) - (keyH.leftPressed ? 1 : 0);
        int my = controlledGun == null ? (keyH.downPressed ? 1 : 0) - (keyH.upPressed ? 1 : 0) : 0;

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
        if (impactFrames > 0) impactFrames--;
        if (muzzleFlashFrames > 0) muzzleFlashFrames--;
        if (!inMenu && keyH.slotPressed >= 0 && !gp.crafting.isOpen() && !gp.items.isInventoryOpen()) equipment.select(keyH.slotPressed);
        if (keyH.debugDamagePressed) takeDamage(1);
        super.update();
        if (hammerAirFrames > 0 && --hammerAirFrames == 0) landHammer();
        if (inMenu) cancelAttackCharge();
        else updateAttack();
        menuInput = false;
    }

    public void cancelAttackCharge() {
        chargingWeapon = null;
        hammerWindupFrames = 0;
    }

    public MachineGunEmplacement mannedMachineGun() { return mannedGun; }

    public void mountMachineGun(MachineGunEmplacement gun) {
        mannedGun = gun;
        facingX = gun.aimX();
        facingY = gun.aimY();
        int directionIndex = Math.floorMod((int) Math.round(
                Math.atan2(facingY, facingX) / (Math.PI / 4)), 8);
        direction = List.of("right", "down_right", "down", "down_left", "left", "up_left", "up", "up_right")
                .get(directionIndex);
        positionBehindMachineGun(gun, gp.tileSize / 2.0 + 14);
        moving = false;
        cancelAttackCharge();
    }

    public void leaveMachineGun() {
        if (mannedGun == null) return;
        MachineGunEmplacement gun = mannedGun;
        positionBehindMachineGun(gun, gp.tileSize / 2.0 + 32);
        mannedGun = null;
    }

    private void positionBehindMachineGun(MachineGunEmplacement gun, double distance) {
        double centerX = gun.getCenterX() - gun.aimX() * distance;
        double centerY = gun.getCenterY() - gun.aimY() * distance;
        x = (int) Math.round(centerX - solidArea.x - solidArea.width / 2.0);
        y = (int) Math.round(centerY - solidArea.y - solidArea.height / 2.0);
    }

    private void updateAttack() {
        if (shootCooldown > 0) shootCooldown--;
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen() || gp.controlledMachineGun() != null
                || gp.stations.isFoodInputActive()) return;

        Weapon weapon = equipment.weapon();
        if (weapon instanceof MachineGun) {
            cancelAttackCharge();
            return;
        }

        if (weapon instanceof Hammer) {
            if (chargingWeapon != null && chargingWeapon != weapon) cancelAttackCharge();
            if (chargingWeapon == null) {
                if (!(keyH.attackTapped || keyH.shootPressed) || shootCooldown > 0) return;
                chargingWeapon = weapon;
            }
            if (shootCooldown > 0 || ++hammerWindupFrames < weapon.windupFrames(gp.FPS)) return;
            cancelAttackCharge();
            shootCooldown = weapon.cooldown;
            swingWeapon(weapon, equipment.damage());
            return;
        }

        cancelAttackCharge();
        boolean wantsAttack = keyH.attackTapped || (weapon.automatic() && keyH.shootPressed)
                || (weapon.melee() && keyH.shootPressed);
        if (!wantsAttack || shootCooldown > 0) return;

        shootCooldown = weapon.cooldown;
        int damage = equipment.damage();
        if (weapon.melee()) swingWeapon(weapon, damage);
        else fireProjectile(weapon, damage);
    }

    private void swingWeapon(Weapon weapon, int damage) {
        if (weapon instanceof Hammer) {
            hammerDamage = damage;
            hammerAirFrames = 22;
            swingFrames = 22;
            return;
        }
        swingFrames = 10;
        swingReach = weapon.reach;
        if (!gp.isInCourtyard()) return;
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (inSwingArc(monster)) monster.takeDamage(damage);
        }
    }

    private void landHammer() {
        impactFrames = 14;
        if (!gp.isInCourtyard()) return;
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (monster.alive && !(monster instanceof Specialist specialist && specialist.airborne())
                    && Math.hypot(monster.getCenterX() - getCenterX(), monster.getCenterY() - getCenterY()) <= 124) {
                monster.takeDamage(hammerDamage);
                if (monster.alive) monster.knockbackFrom(getCenterX(), getCenterY(), 72);
            }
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

    private void fireProjectile(Weapon weapon, int damage) {
        int level = equipment.level(weapon);
        int count = weapon.projectileCount(level);
        double centerAngle = Math.atan2(facingY, facingX);
        double spread = Math.toRadians(weapon.projectileSpreadDegrees(level));
        for (int i = 0; i < count; i++) {
            double angle = centerAngle + (i - (count - 1) / 2.0) * spread;
            Projectile shot = new Projectile(gp, x, y, Math.cos(angle), Math.sin(angle),
                    Projectile.Team.PLAYER_SIDE, weapon.projectileSprite(), true,
                    weapon.projectileSpeed(level), damage);
            shot.setSourceWeapon(weapon, level);
            gp.projectiles.addLast(shot);
        }
        recoil = 6;
        muzzleFlashFrames = 4;
    }

    @Override
    public void draw(Graphics2D g2) {
        BufferedImage[] frames = walkFrames.get(direction);
        if (frames == null) return;

        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int groundY = y + gp.tileSize - DRAW_SIZE;
        boolean sitting = gp.controlledMachineGun() != null;
        int jumpHeight = hammerAirFrames > 0 ? (int) (34 * Math.sin(Math.PI * (22 - hammerAirFrames) / 22.0)) : 0;
        int drawY = groundY + (sitting ? 14 : 0) - jumpHeight;
        int drawHeight = sitting ? 50 : DRAW_SIZE;

        if (hammerAirFrames > 0 || impactFrames > 0) {
            g2.setColor(new java.awt.Color(12, 14, 18, 90));
            int shadowSize = 42 + jumpHeight / 3;
            g2.fillOval(x + (gp.tileSize - shadowSize) / 2, y + gp.tileSize - 13, shadowSize, 13);
        }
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
            drawHeight,
            null
        );
        drawHammerWindup(playerG, drawX, drawY);
        drawHeldWeapon(playerG, drawX, drawY);
        drawSwing(playerG, drawX, drawY);
        drawHammerImpact(g2);
        playerG.dispose();
        int barX = drawX + (DRAW_SIZE - 40) / 2;
        int barY = Math.max(1, drawY - 6);
        g2.setColor(new java.awt.Color(24, 28, 32));
        g2.fillRect(barX - 1, barY - 1, 42, 7);
        g2.setColor(hp * 3 > maxHp ? new java.awt.Color(92, 222, 122) : new java.awt.Color(245, 93, 83));
        g2.fillRect(barX, barY, (int) (40 * Math.clamp((double) hp / maxHp, 0, 1)), 5);
    }

    private void drawHammerWindup(Graphics2D playerG, int drawX, int drawY) {
        if (!(chargingWeapon instanceof Hammer)) return;
        int windup = chargingWeapon.windupFrames(gp.FPS);
        playerG.setColor(new java.awt.Color(39, 33, 31));
        playerG.fillRect(drawX + 12, drawY - 15, 40, 5);
        playerG.setColor(new java.awt.Color(255, 194, 79));
        playerG.fillRect(drawX + 12, drawY - 15, Math.max(1, 40 * hammerWindupFrames / windup), 5);
    }

    private void drawHeldWeapon(Graphics2D playerG, int drawX, int drawY) {
        if (gp.controlledMachineGun() != null) return;
        Weapon weapon = equipment.weapon();
        if (weapon == null) return;
        int handX = drawX + DRAW_SIZE / 2 + (int) Math.round(facingX * 18);
        int handY = drawY + DRAW_SIZE / 2 + (int) Math.round(facingY * 18);
        Graphics2D hand = (Graphics2D) playerG.create();
        hand.rotate(Math.atan2(facingY, facingX), handX, handY);
        hand.drawImage(gp.assets.getImage(weapon.icon), handX - 15, handY - 15, 30, 30, null);
        if (muzzleFlashFrames > 0 && !weapon.melee()) {
            int muzzleX = handX + 23;
            hand.setColor(weapon.label.toLowerCase().contains("laser")
                    ? new java.awt.Color(104, 235, 255, 220)
                    : new java.awt.Color(255, 213, 95, 220));
            hand.fillOval(muzzleX - 6, handY - 6, 12, 12);
            hand.setStroke(new java.awt.BasicStroke(2f));
            hand.drawLine(muzzleX - 13, handY, muzzleX + 7, handY);
        }
        hand.dispose();
    }

    private void drawSwing(Graphics2D playerG, int drawX, int drawY) {
        if (swingFrames <= 0 || !equipment.weapon().melee() || equipment.weapon() instanceof Hammer) return;
        int radius = Math.max(24, swingReach);
        int cx = drawX + DRAW_SIZE / 2;
        int cy = drawY + DRAW_SIZE / 2;
        int angle = (int) Math.toDegrees(Math.atan2(-facingY, facingX));
        playerG.setColor(new java.awt.Color(255, 241, 180, 22 * swingFrames));
        playerG.setStroke(new java.awt.BasicStroke(7f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        playerG.drawArc(cx - radius, cy - radius, radius * 2, radius * 2, angle - 62, 124);
        playerG.setColor(new java.awt.Color(255, 255, 235, 18 * swingFrames));
        playerG.setStroke(new java.awt.BasicStroke(2f));
        playerG.drawArc(cx - radius - 5, cy - radius - 5, radius * 2 + 10, radius * 2 + 10,
                angle - 58, 116);
    }

    private void drawHammerImpact(Graphics2D g2) {
        if (impactFrames <= 0) return;
        int radius = 28 + (14 - impactFrames) * 7;
        int cx = (int) Math.round(getCenterX());
        int cy = (int) Math.round(getCenterY());
        g2.setColor(new java.awt.Color(255, 190, 89, 18 * impactFrames));
        g2.setStroke(new java.awt.BasicStroke(5f));
        g2.drawOval(cx - radius, cy - radius / 2, radius * 2, radius);
        g2.setColor(new java.awt.Color(255, 236, 177, 12 * impactFrames));
        g2.fillOval(cx - radius / 2, cy - radius / 4, radius, radius / 2);
    }
}
