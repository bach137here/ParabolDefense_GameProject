package entity;

import game.GamePanel;
import game.KeyHandler;
import game.SoundEffect;
import item.Equipment;
import item.weapon.Weapon;
import item.weapon.Hammer;
import item.weapon.MachineGun;
import item.weapon.Sabre;
import entity.defense.BattleMecha;
import entity.defense.MachineGunEmplacement;
import entity.monster.Monster;
import entity.monster.Specialist;
import item.Inventory;
import item.ItemType;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private static final int SWORD_DASH_FRAMES = 8;
    private static final int SWORD_DASH_SPEED = 11;
    private static final int DODGE_DASH_FRAMES = 10;
    private static final double DODGE_DASH_SPEED = 9.5;
    private static final int DODGE_DASH_COOLDOWN = 45;
    public static final int POST_DODGE_DASH_INVULN_FRAMES = 24;
    public static final int POST_SWORD_DASH_INVULN_FRAMES = 18;
    private int dashFrames, dashDamage;
    private double dashDirX, dashDirY;
    private int dodgeDashFrames, dodgeDashCooldown;
    private double dodgeDirX = 1.0, dodgeDirY = 0.0;
    private final Set<Monster> dashHits = new HashSet<>();
    private int hammerWindupFrames, recoil;
    private int hammerAirFrames, hammerDamage, impactFrames, muzzleFlashFrames;
    private Weapon chargingWeapon;
    private MachineGunEmplacement mannedGun;
    private BattleMecha pilotedMecha;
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
        pilotedMecha = null;
        shootCooldown = 0;
        dashFrames = 0;
        dodgeDashFrames = 0;
        dodgeDashCooldown = 0;
        dashInvulnFrames = 0;
        dodgeFeedbackFrames = 0;
        dodgeRewardCooldown = 0;
        stunTimer = 0;
        airborneTimer = 0;
        dashHits.clear();
        cancelAttackCharge();

        inventory.add(ItemType.SANDBAG, 2);
        inventory.add(ItemType.SNIPER_TOWER, 3);
        inventory.add(ItemType.AUTOTURRET, 1);
        inventory.add(ItemType.SLOW_TOWER, 1);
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
        if (pilotedMecha != null) {
            if (pilotedMecha.alive && pilotedMecha.isPiloted()) {
                dx = dy = 0;
                moving = false;
                return;
            }
            pilotedMecha = null;
        }
        if (mannedGun != null) {
            if (mannedGun.alive) {
                dx = dy = 0;
                moving = false;
                return;
            }
            mannedGun = null;
        }
        if (menuInput || gp.crafting.isOpen() || hammerAirFrames > 0 || isStunned() || isAirborne()) {
            if (menuInput) {
                dashFrames = 0;
                dodgeDashFrames = 0;
            }
            moving = false;
            dx = 0;
            dy = 0;
            return;
        }
        if (dodgeDashFrames > 0) {
            dx = dodgeDirX;
            dy = dodgeDirY;
            moving = true;
            return;
        }
        if (dashFrames > 0) {
            dx = dashDirX;
            dy = dashDirY;
            moving = true;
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
    public boolean isDashing() {
        return dodgeDashFrames > 0 || dashFrames > 0;
    }

    @Override
    protected double movementSpeed() {
        if (dodgeDashFrames > 0) return DODGE_DASH_SPEED * speedMultiplier;
        return dashFrames > 0 ? SWORD_DASH_SPEED * speedMultiplier : super.movementSpeed();
    }

    @Override
    public void move() {
        if (dodgeDashFrames > 0) {
            super.move();
            dodgeDashFrames--;
            if (collisionOn) dodgeDashFrames = 0;
            if (dodgeDashFrames == 0) {
                grantPostDashInvulnerability(POST_DODGE_DASH_INVULN_FRAMES);
            }
            return;
        }
        if (dashFrames <= 0) {
            super.move();
            return;
        }
        int previousX = x;
        int previousY = y;
        super.move();
        damageAlongSwordDash(previousX, previousY);
        dashFrames--;
        if (collisionOn) dashFrames = 0;
        if (dashFrames == 0) {
            grantPostDashInvulnerability(POST_SWORD_DASH_INVULN_FRAMES);
        }
    }

    private void damageAlongSwordDash(int previousX, int previousY) {
        if (!gp.isInCourtyard()) return;
        double startX = previousX + solidArea.x + solidArea.width / 2.0;
        double startY = previousY + solidArea.y + solidArea.height / 2.0;
        double endX = getCenterX();
        double endY = getCenterY();
        Line2D path = new Line2D.Double(startX, startY, endX, endY);
        for (Monster monster : gp.waveManager.getMonsters()) {
            if (!monster.alive || dashHits.contains(monster)
                    || monster instanceof Specialist specialist && specialist.airborne()) continue;
            Rectangle hitbox = monster.getHitbox();
            hitbox.grow(solidArea.width / 2, solidArea.height / 2);
            if (path.intersects(hitbox) || hitbox.contains(startX, startY) || hitbox.contains(endX, endY)) {
                dashHits.add(monster);
                monster.takeDamage(dashDamage);
            }
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (pilotedMecha != null && pilotedMecha.isPiloted()) {
            pilotedMecha.takeDamage(amount);
            return;
        }
        if (gp.isBossTestLocked()) {
            return;
        }
        if (isDodgeInvulnerable() || !alive) {
            return;
        }
        super.takeDamage(amount);
        invincibleCounter = 45;
    }

    @Override
    public void update() { update(false); }

    public void update(boolean inMenu) {
        menuInput = inMenu;
        if (recoil > 0) recoil--;
        if (impactFrames > 0) impactFrames--;
        if (muzzleFlashFrames > 0) muzzleFlashFrames--;
        if (dodgeDashCooldown > 0) dodgeDashCooldown--;
        if (!inMenu && keyH.slotPressed >= 0 && !gp.crafting.isOpen() && !gp.items.isInventoryOpen()) equipment.select(keyH.slotPressed);
        if (keyH.debugDamagePressed && !gp.isBossTestLocked()) takeDamage(1);
        if (pilotedMecha == null && !inMenu && !isStunned() && !isAirborne()
                && keyH.dashPressed && dodgeDashCooldown == 0
                && !gp.crafting.isOpen() && !gp.items.isInventoryOpen() && gp.controlledMachineGun() == null) {
            startDodgeDash();
        }
        super.update();
        if (hammerAirFrames > 0 && --hammerAirFrames == 0) landHammer();
        if (inMenu || isStunned() || isAirborne()) cancelAttackCharge();
        else updateAttack();
        menuInput = false;
    }

    private void startDodgeDash() {
        int mx = (keyH.rightPressed ? 1 : 0) - (keyH.leftPressed ? 1 : 0);
        int my = (keyH.downPressed ? 1 : 0) - (keyH.upPressed ? 1 : 0);
        if (mx != 0 || my != 0) {
            double len = Math.hypot(mx, my);
            dodgeDirX = mx / len;
            dodgeDirY = my / len;
        } else {
            double len = Math.hypot(facingX, facingY);
            dodgeDirX = len > 0.001 ? facingX / len : 1.0;
            dodgeDirY = len > 0.001 ? facingY / len : 0.0;
        }
        dodgeDashFrames = DODGE_DASH_FRAMES;
        dodgeDashCooldown = DODGE_DASH_COOLDOWN;
        dashInvulnFrames = Math.max(dashInvulnFrames, DODGE_DASH_FRAMES + POST_DODGE_DASH_INVULN_FRAMES + 1);
        invincibleCounter = Math.max(invincibleCounter, DODGE_DASH_FRAMES + POST_DODGE_DASH_INVULN_FRAMES + 1);
        SoundEffect.play("ui_click");
    }

    public void cancelAttackCharge() {
        chargingWeapon = null;
        hammerWindupFrames = 0;
    }

    public MachineGunEmplacement mannedMachineGun() { return mannedGun; }

    public BattleMecha pilotedMecha() { return pilotedMecha; }

    public void mountMecha(BattleMecha mecha) {
        pilotedMecha = mecha;
        mannedGun = null;
        dx = dy = 0;
        moving = false;
        dashFrames = 0;
        cancelAttackCharge();
        syncToMecha(mecha);
    }

    public void leaveMecha() {
        pilotedMecha = null;
    }

    public void syncToMecha(BattleMecha mecha) {
        if (mecha == null) return;
        x = (int) Math.round(mecha.getCenterX() - solidArea.x - solidArea.width / 2.0);
        y = (int) Math.round(mecha.getCenterY() - solidArea.y - solidArea.height / 2.0);
    }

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
                || gp.controlledMecha() != null || gp.stations.isFoodInputActive()) return;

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
            startHammerLeap(equipment.damage());
            return;
        }

        cancelAttackCharge();
        boolean wantsAttack = keyH.attackTapped || (weapon.automatic() && keyH.shootPressed)
                || (weapon.melee() && keyH.shootPressed);
        if (!wantsAttack || shootCooldown > 0) return;

        shootCooldown = weapon.cooldown;
        int damage = equipment.damage();
        if (weapon instanceof Sabre) startSwordDash(damage);
        else if (weapon.melee()) return;
        else fireProjectile(weapon, damage);
    }

    private void startHammerLeap(int damage) {
        hammerDamage = damage;
        hammerAirFrames = 22;
    }

    private void startSwordDash(int damage) {
        if (!gp.isInCourtyard()) return;
        double length = Math.hypot(facingX, facingY);
        dashDirX = length > 0.001 ? facingX / length : 1;
        dashDirY = length > 0.001 ? facingY / length : 0;
        dashDamage = damage;
        dashFrames = SWORD_DASH_FRAMES;
        dashInvulnFrames = Math.max(dashInvulnFrames, SWORD_DASH_FRAMES + POST_SWORD_DASH_INVULN_FRAMES);
        invincibleCounter = Math.max(invincibleCounter, SWORD_DASH_FRAMES + POST_SWORD_DASH_INVULN_FRAMES);
        dashHits.clear();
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
        if (gp.controlledMecha() != null) return;
        BufferedImage[] frames = walkFrames.get(direction);
        if (frames == null) return;

        int drawX = x + (gp.tileSize - DRAW_SIZE) / 2;
        int groundY = y + gp.tileSize - DRAW_SIZE;
        boolean sitting = gp.controlledMachineGun() != null;
        int jumpHeight = hammerAirFrames > 0 ? (int) (34 * Math.sin(Math.PI * (22 - hammerAirFrames) / 22.0)) : 0;
        int airOffset = getAirborneVisualOffsetY();
        int drawY = groundY + (sitting ? 14 : 0) - jumpHeight + airOffset;
        int drawHeight = sitting ? 50 : DRAW_SIZE;

        drawSwordDashTrail(g2, drawX, drawY);
        if (isDodgeActive()) {
            Graphics2D dg = (Graphics2D) g2.create();
            int cx = drawX + DRAW_SIZE / 2;
            int cy = drawY + DRAW_SIZE / 2;
            if (isDashing()) {
                dg.setColor(new java.awt.Color(92, 242, 255, 150));
                dg.setStroke(new java.awt.BasicStroke(3.5f));
                dg.drawOval(cx - 24, cy - 24, 48, 48);
            } else {
                int alpha = Math.clamp(dashInvulnFrames * 7, 35, 165);
                dg.setColor(new java.awt.Color(92, 242, 255, alpha / 5));
                dg.fillOval(cx - 23, cy - 23, 46, 46);
                dg.setColor(new java.awt.Color(92, 242, 255, alpha));
                dg.setStroke(new java.awt.BasicStroke(2.5f));
                dg.drawOval(cx - 23, cy - 23, 46, 46);
            }
            dg.dispose();
        }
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
        drawHammerImpact(g2);
        playerG.dispose();
        int barX = drawX + (DRAW_SIZE - 40) / 2;
        int barY = Math.max(1, drawY - 14);
        g2.setColor(new java.awt.Color(24, 28, 32));
        g2.fillRect(barX - 1, barY - 1, 42, 7);
        g2.setColor(hp * 3 > maxHp ? new java.awt.Color(92, 222, 122) : new java.awt.Color(245, 93, 83));
        g2.fillRect(barX, barY, (int) (40 * Math.clamp((double) hp / maxHp, 0, 1)), 5);
        if (equipment.weapon() instanceof item.weapon.ElectricGun laser) {
            int reloadY = barY + 7;
            double loaded = 1 - Math.clamp((double) shootCooldown / laser.cooldown, 0, 1);
            g2.setColor(new java.awt.Color(18, 24, 33));
            g2.fillRect(barX - 1, reloadY - 1, 42, 5);
            g2.setColor(new java.awt.Color(69, 91, 101));
            g2.fillRect(barX, reloadY, 40, 3);
            g2.setColor(new java.awt.Color(91, 225, 255));
            g2.fillRect(barX, reloadY, (int) (40 * loaded), 3);
        }
        if (isStunned()) {
            drawStunIndicator(g2, getCenterX(), drawY);
        }
        if (dodgeFeedbackFrames > 0) {
            Graphics2D df = (Graphics2D) g2.create();
            df.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 12));
            df.setColor(new java.awt.Color(92, 245, 255, Math.min(255, dodgeFeedbackFrames * 14)));
            df.drawString("DODGE!", (int) Math.round(getCenterX()) - 22, barY - 6);
            df.dispose();
        }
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

    private void drawSwordDashTrail(Graphics2D graphics, int drawX, int drawY) {
        if (dashFrames <= 0) return;
        Graphics2D trail = (Graphics2D) graphics.create();
        int centerX = drawX + DRAW_SIZE / 2;
        int centerY = drawY + DRAW_SIZE / 2;
        int tailX = (int) Math.round(centerX - dashDirX * 46);
        int tailY = (int) Math.round(centerY - dashDirY * 46);
        trail.setColor(new java.awt.Color(116, 223, 255, 115));
        trail.setStroke(new java.awt.BasicStroke(12f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        trail.drawLine(tailX, tailY, centerX, centerY);
        trail.setColor(new java.awt.Color(235, 250, 255, 165));
        trail.setStroke(new java.awt.BasicStroke(3f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        trail.drawLine(tailX, tailY, centerX, centerY);
        trail.dispose();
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
