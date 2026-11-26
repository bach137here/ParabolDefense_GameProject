package entity.monster;

import entity.Entity;
import game.GamePanel;
import java.awt.Color;
import java.awt.Graphics2D;

public abstract class Monster extends Entity {

    protected String spriteName;

    private int attackCooldown = 0;
    protected int attackInterval = 60;

    private int attackAnimation = 0;

    private boolean enteredMap = false;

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

        maxHp = 3;
        hp = maxHp;
        speed = 2;
        attackPower = 1;

        direction = "left";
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

        if (moving) {
            java.awt.Rectangle next = getHitbox();
            next.translate((int)Math.round(dx * speed), (int)Math.round(dy * speed));
            for (var defense : gp.defenses) {
                if (defense.alive && next.intersects(defense.getHitbox())) {
                    collisionOn = true;
                    tryAttack(defense);
                    return;
                }
            }
        }
        super.move();
    }

    protected Monster(GamePanel gp, MonsterType type, int x, int y) {
        this(gp, x, y);
        this.spriteName = type.getSpritePrefix();
        this.maxHp = type.getMaxHp();
        this.hp = maxHp;
        this.speed = type.getSpeed();
        this.attackPower = type.getAttackPower();
    }

    public void attack(entity.Damageable target) { target.takeDamage(attackPower); }

    private void tryAttack(Entity target) {
        if (attackCooldown <= 0 && target.alive) {
            attack(target);

            attackCooldown = attackInterval;
            attackAnimation = 12;
        }
    }

    protected boolean prefersPlayer(){
        return false;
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
        boolean chasingPlayer = prefersPlayer();
        Entity target = chasingPlayer ? gp.player : gp.gate;
        double targetX = chasingPlayer
                ? target.x + target.solidArea.getCenterX() - solidArea.getCenterX()
                : gp.gate.getInteractZone().x + 18;
        double targetY = target.y + target.solidArea.getCenterY() - solidArea.getCenterY();

        // Chỉ đi qua hành lang khi đang tiến về cổng.
        boolean headingToCorridor = !chasingPlayer && x > 480 && (y < 200 || y > 360);
        if (headingToCorridor) {
            targetX = x;
            targetY = 280;
        }

        double diffX = targetX - x;
        double diffY = targetY - y;

        double distance = Math.hypot(diffX, diffY);

        if (distance > 0) {
            if (Math.abs(diffX) > Math.abs(diffY)) {
                direction = diffX > 0 ? "right" : "left";
            } else {
                direction = diffY > 0 ? "down" : "up";
            }
        }

        if (distance <= (chasingPlayer ? 32 : 5)) {
            dx = 0;
            dy = 0;
            moving = false;
            if (!headingToCorridor) {
                tryAttack(target);
            }
            return;
        }

        dx = diffX / distance;
        dy = diffY / distance;

        moving = true;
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
