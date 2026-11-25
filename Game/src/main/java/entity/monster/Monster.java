package entity.monster;

import entity.Damageable;
import entity.Entity;
import game.GamePanel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

public abstract class Monster extends Entity {

    protected String spriteName;

    private int attackCooldown = 0;
    protected int attackInterval = 60;

    private int attackAnimation = 0;

    private boolean enteredMap = false;
    private final Rectangle gateOpening;

    @Override
    public void takeDamage(int amount) {
        boolean wasAlive = alive;
        super.takeDamage(amount);
        if (wasAlive && !alive) dropLoot();
    }

    protected void dropLoot() { }

    public Monster(GamePanel gp, int x, int y) {
        super(gp);

        this.x = x;
        this.y = y;
        this.gateOpening = gp.gate.getInteractZone();

        maxHp = 3;
        hp = maxHp;
        speed = 2;
        attackPower = 1;

        direction = "left";
    }

    protected Monster(GamePanel gp, MonsterType type, int x, int y) {
        this(gp, x, y);
        this.spriteName = type.getSpritePrefix();
        this.maxHp = type.getMaxHp();
        this.hp = maxHp;
        this.speed = type.getSpeed();
        this.attackPower = type.getAttackPower();
    }

    @Override
    public void move() {

        // Cho phép quái từ ngoài màn hình đi vào sân.
        if (!enteredMap) {

            if (!gp.cChecker.willCollide(this, 0, 0)) {
                enteredMap = true;
            } else {
                x += (int) Math.round(dx * speed);
                y += (int) Math.round(dy * speed);
                return;
            }
        }

        super.move();
    }

    public void attack(Damageable target) {
        if (target != null && target.isAlive()) {
            target.takeDamage(attackPower);
        }
    }

    public void attack() {
        if (attackCooldown <= 0 && gp.gate.alive) {

            attack(gp.gate);

            attackCooldown = attackInterval;
            attackAnimation = 12;
        }
    }

    @Override
    public void update() {
        if (!alive) {
            return;
        }

        if (attackCooldown > 0) {
            attackCooldown--;
        }

        if (attackAnimation > 0) {
            attackAnimation--;
        }

        super.update();
    }

    @Override
    public void setAction() {

        double targetX = gateOpening.x;
        double targetY = gateOpening.getCenterY() - solidArea.getCenterY();

        // Quái phía trên và dưới đi vào hành lang giữa sân
        // trước khi tiến về cổng.
        if (x > 480 && (y < 200 || y > 360)) {
            targetX = x;
        }

        double diffX = targetX - x;
        double diffY = targetY - y;

        double distance = Math.hypot(diffX, diffY);

        if (distance <= 5) {
            dx = 0;
            dy = 0;
            moving = false;
            direction = "left";

            attack();
            return;
        }

        dx = diffX / distance;
        dy = diffY / distance;

        moving = true;

        if (Math.abs(diffX) > Math.abs(diffY)) {
            direction = diffX > 0 ? "right" : "left";
        } else {
            direction = diffY > 0 ? "down" : "up";
        }
    }

    @Override
    public void draw(Graphics2D g2) {

        if (!alive) {
            return;
        }

        String imageName = "monster/" + spriteName
                + "_" + direction + "_" + spriteNum;

        int drawX = x;

        if (attackAnimation > 0) {
            drawX -= (int) (
                15 * Math.sin(
                    Math.PI * attackAnimation / 12.0
                )
            );
        }

        g2.drawImage(
            gp.assets.getImage(imageName),
            drawX, y,
            gp.tileSize, gp.tileSize,
            null
        );

        drawHealthBar(g2);
    }

    private void drawHealthBar(Graphics2D g2) {

        int width = gp.tileSize;
        int height = 5;

        double ratio = (double) hp / maxHp;

        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(x, y - 8, width, height);

        g2.setColor(Color.RED);
        g2.fillRect(
            x, y - 8,
            (int) (width * ratio),
            height
        );
    }
}
