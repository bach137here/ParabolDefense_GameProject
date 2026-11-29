package entity;

import game.GamePanel;
import game.KeyHandler;
import item.Equipment;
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
    private int swordCharge;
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
        swordCharge = 0;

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
        if (!inMenu && keyH.slotPressed >= 0 && !gp.crafting.isOpen() && !gp.items.isInventoryOpen()) equipment.select(keyH.slotPressed);
        if (keyH.debugDamagePressed) takeDamage(1);
        super.update();
        if (inMenu) cancelSwordCharge();
        else tryShoot();
        menuInput = false;
    }

    public void cancelSwordCharge() { swordCharge = 0; }

    private void tryShoot() {
        if (shootCooldown > 0) {
            shootCooldown -= 1;
        }
        if (gp.crafting.isOpen() || gp.items.isInventoryOpen()) return;
        var weapon = equipment.weapon();
        boolean strike;
        if (weapon == item.Weapon.SABRE) {
            if (swordCharge == 0) {
                if (keyH.attackTapped && shootCooldown == 0) swordCharge = 2 * gp.FPS;
                return;
            }
            strike = --swordCharge == 0;
        } else {
            cancelSwordCharge();
            strike = keyH.shootPressed && shootCooldown == 0;
        }
        if (strike) {
            shootCooldown = weapon.cooldown;
            if (weapon.melee()) {
                swingFrames = 10;
                if (!gp.isInCourtyard()) return;
                for (var monster : gp.waveManager.getMonsters()) {
                    double vx = monster.getCenterX() - getCenterX(), vy = monster.getCenterY() - getCenterY();
                    double distance = Math.hypot(vx, vy);
                    if (monster instanceof entity.monster.Specialist specialist && specialist.airborne()) continue;
                    if (monster.alive && distance <= weapon.reach && vx * facingX + vy * facingY >= distance * .15)
                        monster.takeDamage(equipment.damage());
                }
                return;
            }
            Projectile projectile = new Projectile(
                    gp,
                    x,
                    y,
                    facingX,
                    facingY,
                    Projectile.Team.PLAYER_SIDE,
                    equipment.projectileSprite(),
                    true,
                    equipment.projectileSpeed(),
                    equipment.damage()
            );
            gp.projectiles.addLast(projectile);

        }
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
        playerG.drawImage(
            frames[spriteNum - 1],
            drawX,
            drawY,
            DRAW_SIZE,
            DRAW_SIZE,
            null
        );
        if (swordCharge > 0) {
            playerG.setColor(new java.awt.Color(39, 33, 31));
            playerG.fillRect(drawX + 12, drawY - 15, 40, 5);
            playerG.setColor(new java.awt.Color(255, 194, 79));
            playerG.fillRect(drawX + 12, drawY - 15, 40 * (2 * gp.FPS - swordCharge) / (2 * gp.FPS), 5);
        }
        if (swingFrames > 0 && equipment.weapon().melee()) {
            int r = equipment.weapon().reach;
            int angle = (int) Math.toDegrees(Math.atan2(-facingY, facingX));
            playerG.setColor(new java.awt.Color(255, 224, 134, 95));
            playerG.fillArc((int)getCenterX()-r, (int)getCenterY()-r, 2*r, 2*r, angle-80, 160);
            playerG.drawImage(gp.assets.getImage(equipment.weapon().icon),
                    (int)(getCenterX()+facingX*32)-14, (int)(getCenterY()+facingY*32)-14, 28, 28, null);
        }
        playerG.dispose();
        int barX = drawX + (DRAW_SIZE - 40) / 2;
        int barY = Math.max(1, drawY - 6);
        g2.setColor(new java.awt.Color(24, 28, 32));
        g2.fillRect(barX - 1, barY - 1, 42, 7);
        g2.setColor(hp * 3 > maxHp ? new java.awt.Color(92, 222, 122) : new java.awt.Color(245, 93, 83));
        g2.fillRect(barX, barY, (int) (40 * Math.clamp((double) hp / maxHp, 0, 1)), 5);
    }
}
