package entity.monster;


import view.Viewport;
import entity.Damageable;
import entity.Ally;
import entity.Entity;
import entity.defense.Defense;
import game.GamePanel;
import game.SoundEffect;
import item.weapon.Weapon;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Lớp cha trừu tượng của toàn bộ quái vật trong game.
 *
 * <p>Kiến trúc AI chuẩn mỗi frame ({@link #setAction()}):
 * <ol>
 *     <li>Chạm {@code Player} -> gây sát thương va chạm lên người chơi (tôn trọng bất tử tạm thời).</li>
 *     <li>Bị {@code Defense} chặn đường -> dừng lại, xoay mặt và đánh theo {@code attackCooldown} (có nhân {@code defenseDamageMultiplier}).</li>
 *     <li>Tới sát {@code ParabolGate} -> dừng lại và đánh cổng theo {@code attackCooldown}.</li>
 *     <li>Chưa bị chặn -> di chuyển về điểm mục tiêu động trên mép cổng kèm lực tách đàn nhẹ ({@link #applySeparation(double, double)}) để không chồng khít lên nhau.</li>
 * </ol>
 *
 * <p>Lớp con như {@link PointFMonster} hay {@link BulletHellBoss} override {@link #setAction()} để
 * bổ sung hành vi đánh xa hoặc bắn đạn vòng theo từng phase.
 */
public class Monster extends Entity {

    private String dialogue;
    private int dialogueTicks;
    private int damageFlashTicks;
    protected MonsterType type;
    protected String spriteName;
    protected int drawSize = 48;
    protected int coinReward = 50;

    /** Hệ số sát thương lên công trình phòng thủ (quái Siege như BTL gây x2 sát thương lên Defense). */
    protected double defenseDamageMultiplier = 1.0;

    protected int attackCooldown = 0;
    protected int attackInterval = 60;
    protected int attackAnimation = 0;
    private int allyContactCooldown;

    /** Hướng giật người khi tung đòn đánh cận chiến (dùng cho animation tấn công). */
    protected double attackDirX = -1;
    protected double attackDirY = 0;

    private boolean enteredMap = false;

    /** Cho phép lớp con (Boss) chặn, phản đòn hoặc giảm sát thương trước khi trừ máu. */
    protected int resolveIncomingDamage(int amount) {
        return amount;
    }

    @Override
    public void takeDamage(int amount) {
        takeDamage(amount, gp.ultimate.currentWeapon());
    }

    public void takeDamage(int amount, Weapon sourceWeapon) {
        int resolved = resolveIncomingDamage(amount);
        if (resolved <= 0) {
            return;
        }
        boolean wasAlive = alive;
        int previousHp = hp;
        super.takeDamage(resolved);
        if (wasAlive && !alive) {
            SoundEffect.play("monster_die");
            gp.ultimate.onKill(sourceWeapon);
            dropLoot();
        } else if (hp < previousHp) {
            damageFlashTicks = 8;
            SoundEffect.play("hit");
        }
    }

    /** Đảm bảo Boss luôn rơi tối đa 1 vật phẩm (Lõi Boss) trong vùng sân đi lại được. */
    protected final void dropBossLoot() {
        int dropX = Math.clamp(x, 175, Viewport.WIDTH - 55);
        int dropY = Math.clamp(y, 205, 350);
        gp.items.spawnAll(item.LootTable.BOSS.roll(), dropX, dropY);
    }

    public Monster(GamePanel gp, int x, int y) {
        super(gp);
        this.x = x;
        this.y = y;
        this.drawSize = Viewport.TILE;

        maxHp = 3;
        hp = maxHp;
        speed = 2;
        attackPower = 1;
        direction = "left";
    }

    public Monster(GamePanel gp, MonsterType type, int x, int y) {
        this(gp, x, y);
        this.type = type;
        this.spriteName = type.getSpritePrefix();
        this.maxHp = type.getMaxHp();
        this.hp = maxHp;
        this.speed = type.getSpeed();
        this.attackPower = type.getAttackPower();
        this.attackInterval = type.getAttackInterval();
        this.defenseDamageMultiplier = type.getDefenseDamageMultiplier();
        this.coinReward = type.getCoinReward();
        this.drawSize = type.getDrawSize();

        // Scale hitbox tương xứng nếu quái to hơn 1 tile (ví dụ Boss 96x96)
        if (drawSize > Viewport.TILE) {
            int padX = drawSize / 6;
            int padY = drawSize / 4;
            this.solidArea = new Rectangle(padX, padY, drawSize - padX * 2, drawSize - padY - 8);
        }
    }

    public MonsterType getType() {
        return type;
    }

    /**
     * Quái này có đang là mục tiêu hợp lệ hay không (còn sống và không miễn nhiễm).
     * Binh chủng đang bay xuống override thành false — nhờ vậy không nơi nào phải instanceof.
     */
    public boolean canBeTargeted() { return alive; }

    /** Mặc định không phải boss; {@code Boss} override thành true. */
    public boolean isBoss() { return false; }

    /**
     * Rơi nguyên liệu theo bảng của {@link MonsterType}. Loại quái mới chỉ cần thêm một hằng enum,
     * không cần lớp con rỗng chỉ để khai bảng rơi.
     */
    protected void dropLoot() {
        if (type != null) {
            gp.items.spawnAll(type.lootTable().roll(), x, y);
        }
    }

    public boolean shieldsShots() {
        return false;
    }

    public int getCoinReward() {
        return coinReward;
    }

    public void knockbackFrom(double sourceX, double sourceY, int distance) {
        if (!alive || distance <= 0) return;
        double dx = getCenterX() - sourceX;
        double dy = getCenterY() - sourceY;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            dx = 1;
            length = 1;
        }
        dx /= length;
        dy /= length;
        int steps = Math.max(1, (int) Math.ceil(distance / 4.0));
        double stepDistance = (double) distance / steps;
        for (int i = 0; i < steps; i++) {
            int stepX = (int) Math.round(dx * stepDistance);
            int stepY = (int) Math.round(dy * stepDistance);
            boolean moved = false;
            if (stepX != 0 && !gp.cChecker.willCollide(this, stepX, 0)) {
                x += stepX;
                moved = true;
            }
            if (stepY != 0 && !gp.cChecker.willCollide(this, 0, stepY)) {
                y += stepY;
                moved = true;
            }
            if (!moved) return;
        }
    }

    public boolean hasEnteredMap() {
        return enteredMap;
    }

    @Override
    protected double movementSpeed() {
        boolean closeToPlayer = type == MonsterType.GIAI_TICH_2
                && gp.isInCourtyard() && gp.player != null && gp.player.isAlive()
                && Math.hypot(gp.player.getCenterX() - getCenterX(),
                        gp.player.getCenterY() - getCenterY()) <= 180;
        return speed * speedMultiplier * (closeToPlayer ? 1.6 : 1.0);
    }

    @Override
    public void move() {
        // Cho phép quái đi từ ngoài biên màn hình tiến vào bên trong sân lát đá
        if (!enteredMap) {
            if (!gp.cChecker.willCollide(this, 0, 0)) {
                enteredMap = true;
            } else {
                double effectiveSpeed = Math.max(1.0, movementSpeed());
                x += (int) Math.round(dx * effectiveSpeed);
                y += (int) Math.round(dy * effectiveSpeed);
                return;
            }
        }
        super.move();
    }

    /** Boss (trừ Gấu Băng) không thể gây sát thương lên Cổng Parabol. */
    public boolean canDamageGate() {
        return true;
    }

    /** Gây sát thương trực tiếp (không cooldown - chỉ dùng thông qua {@link #performAttack}). */
    public void attack(Damageable target) {
        attack(target, attackPower);
    }

    /** Gây sát thương trực tiếp với lượng sát thương chỉ định. */
    protected void attack(Damageable target, int damage) {
        if (target == gp.gate && !canDamageGate()) {
            return;
        }
        if (target != null && target.isAlive() && damage > 0) {
            target.takeDamage(damage);
        }
    }

    /** Thực hiện đòn đánh lên cổng (giữ lại cho tương thích ngược). */
    public void attack() {
        performAttack(gp.gate, 1.0);
    }

    /**
     * Thực hiện đòn đánh có kiểm soát {@code attackCooldown} và kích hoạt animation lao tới.
     *
     * @param target           mục tiêu nhận sát thương (Defense, ParabolGate, Player)
     * @param damageMultiplier hệ số sát thương (ví dụ 2.0 khi quái BTL phá công trình)
     */
    protected boolean performAttack(Damageable target, double damageMultiplier) {
        if (attackCooldown > 0 || target == null || !target.isAlive()
                || (target == gp.gate && !canDamageGate())) {
            return false;
        }
        int finalDamage = Math.max(1, (int) Math.round(attackPower * damageMultiplier));
        attack(target, finalDamage);

        // Nếu target là công trình phòng thủ, gọi onDamageBy để cho phép phản dame hoặc giảm sát thương
        if(target instanceof Defense) {
            ((Defense) target).onDamageBy(this, finalDamage);
        }

        Rectangle targetBox = target.getHitbox();
        double vx = targetBox.getCenterX() - getCenterX();
        double vy = targetBox.getCenterY() - getCenterY();
        double len = Math.hypot(vx, vy);
        if (len > 0) {
            attackDirX = vx / len;
            attackDirY = vy / len;
            updateFacingFromVector(attackDirX, attackDirY);
        }

        attackCooldown = attackInterval;
        attackAnimation = 12;
        SoundEffect.play("claw");
        return true;
    }

    protected boolean prefersPlayer() {
        return type == MonsterType.GIAI_TICH_2;
    }

    @Override
    public void update() {
        if (dialogue != null && gp.isInCourtyard() && dialogueVisible() && ++dialogueTicks > 4 * gp.FPS) {
            dialogue = null;
        }
        if (!alive) {
            return;
        }
        if (damageFlashTicks > 0) {
            damageFlashTicks--;
        }
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (attackAnimation > 0) {
            attackAnimation--;
        }
        if (allyContactCooldown > 0) allyContactCooldown--;
        if (!enteredMap && !gp.cChecker.willCollide(this, 0, 0)) {
            enteredMap = true;
        }
        super.update();
        checkAllyContact();
    }

    /**
     * Bắt buộc quái mới spawn ở ngoài biên đi thẳng qua lối mở hành lang trước khi kích hoạt AI
     * đuổi người chơi / công trình / đồng minh, tránh đi chéo xuyên qua tường khi {@code !enteredMap}.
     */
    protected boolean walkIntoArenaIfNeeded() {
        if (enteredMap) {
            return false;
        }
        if (!gp.cChecker.willCollide(this, 0, 0)) {
            enteredMap = true;
            return false;
        }
        double cx = getCenterX();
        double cy = getCenterY();
        if (x + solidArea.x + solidArea.width > Viewport.WIDTH) {
            moveTowards(Math.min(cx - 48, 760), Math.clamp(cy, 200, 355));
        } else if (y + solidArea.y < 150) {
            moveTowards(Math.clamp(cx, 540, 645), 280);
        } else if (y + solidArea.y + solidArea.height > 425) {
            moveTowards(Math.clamp(cx, 565, 690), 280);
        } else {
            moveTowards(580, 280);
        }
        return true;
    }

    @Override
    public void setAction() {
        // 1. Va chạm trực tiếp với người chơi -> gây sát thương tiếp xúc
        checkPlayerContact();

        // 1b. Quái chưa bước hẳn vào sân phải đi thẳng qua khe hành lang trước
        if (walkIntoArenaIfNeeded()) {
            return;
        }

        // 2. Nếu có công trình chặn ngay trước mặt -> dừng lại và đánh công trình theo cooldown
        Defense blockingDefense = findBlockingDefense();
        if (blockingDefense != null) {
            stopAndFace(blockingDefense.getCenterX(), blockingDefense.getCenterY());
            performAttack(blockingDefense, defenseDamageMultiplier);
            return;
        }

        if (attackNearbyAlly()) return;

        boolean chasingPlayer = prefersPlayer() && gp.isInCourtyard()
                && gp.player != null && gp.player.isAlive();

        // 3. Nếu đã áp sát Cổng Parabol -> dừng lại và đánh cổng (trừ Boss không gây sát thương cổng)
        if (!chasingPlayer && canDamageGate() && isInGateAttackRange()) {
            Rectangle gateBox = gp.gate.getHitbox();
            stopAndFace(gateBox.getCenterX(), gateBox.getCenterY());
            performAttack(gp.gate, 1.0);
            return;
        }

        // 4. Tiến về người chơi hoặc cổng theo điểm mục tiêu động + tách đàn
        if (chasingPlayer) {
            moveTowards(gp.player.getCenterX(), gp.player.getCenterY());
        } else {
            Point target = chooseTargetPoint();
            moveTowards(target.x, target.y);
        }
    }

    private boolean attackNearbyAlly() {
        if (!gp.isInCourtyard()) return false;
        Ally ally = gp.support.nearestAlly(getCenterX(), getCenterY(), 115);
        if (ally == null) return false;
        Rectangle reach = getHitbox();
        reach.grow(8, 8);
        if (reach.intersects(ally.getHitbox())) {
            stopAndFace(ally.getCenterX(), ally.getCenterY());
            if (performAttack(ally, 0.5)) allyContactCooldown = attackInterval;
        } else {
            moveTowards(ally.getCenterX(), ally.getCenterY());
        }
        return true;
    }

    private void checkAllyContact() {
        if (!gp.isInCourtyard() || allyContactCooldown > 0 || attackCooldown > 0) return;
        for (Ally ally : gp.support.allies()) {
            if (ally.alive && gp.cChecker.isColliding(this, ally)) {
                ally.takeDamage(Math.max(1, attackPower / 2));
                allyContactCooldown = Math.max(30, attackInterval);
                return;
            }
        }
    }

    /** Kiểm tra va chạm với Player để tạo áp lực né tránh cho người chơi. */
    protected void checkPlayerContact() {
        if (gp.isInCourtyard() && gp.player != null && gp.player.isAlive() && gp.cChecker.isColliding(this, gp.player)) {
            gp.player.takeDamage(Math.max(1, attackPower));
        }
    }

    /**
     * Tìm công trình phòng thủ gần nhất đang tiếp xúc với vùng tấn công cận chiến của quái.
     * Mở rộng hitbox quái thêm 6px để quái dừng sát mép công trình thay vì đè lên nhau.
     */
    protected Defense findBlockingDefense() {
        Rectangle attackProbe = getHitbox();
        attackProbe.grow(6, 6);

        Defense closest = null;
        double closestDist = Double.MAX_VALUE;
        double myX = getCenterX();
        double myY = getCenterY();

        for (Defense defense : gp.world.defenses()) {
            if (!defense.isAlive() || !defense.blocksMonsters()) {
                continue;
            }
            if (attackProbe.intersects(defense.getHitbox())) {
                double dist = Math.hypot(defense.getCenterX() - myX, defense.getCenterY() - myY);
                if (dist < closestDist) {
                    closestDist = dist;
                    closest = defense;
                }
            }
        }
        return closest;
    }

    /** Kiểm tra quái đã áp sát đủ gần hitbox của ParabolGate để đánh cận chiến chưa. */
    protected boolean isInGateAttackRange() {
        if (gp.gate == null || !gp.gate.isAlive()) {
            return false;
        }
        Rectangle gateReach = getHitbox();
        gateReach.grow(12, 8);
        return gateReach.intersects(gp.gate.getHitbox());
    }

    /**
     * Chọn điểm đi tới: quái từ hành lang trên/dưới sẽ nhập làn giữa sân trước,
     * sau đó bám vào mép phải của Cổng Parabol theo tọa độ Y của chính nó để dàn hàng tự nhiên.
     */
    protected Point chooseTargetPoint() {
        if (x > 480 && (y < 200 || y > 360)) {
            double laneX = y > 360 ? Math.clamp(getCenterX(), 565, 690) : Math.clamp(getCenterX(), 540, 645);
            return new Point((int) Math.round(laneX), 280);
        }
        Rectangle gateBox = gp.gate.getHitbox();
        int targetX = gateBox.x + gateBox.width;
        int minY = gateBox.y + 18;
        int maxY = gateBox.y + gateBox.height - 18;
        int clampedY = (int) Math.max(minY, Math.min(maxY, getCenterY()));
        return new Point(targetX, clampedY);
    }

    /** Tính vector di chuyển tới (targetX, targetY) kết hợp lực tách đàn nhẹ. */
    protected void moveTowards(double targetX, double targetY) {
        double diffX = targetX - getCenterX();
        double diffY = targetY - getCenterY();
        double distance = Math.hypot(diffX, diffY);

        if (distance <= 4) {
            dx = 0;
            dy = 0;
            moving = false;
            return;
        }

        double dirX = diffX / distance;
        double dirY = diffY / distance;

        // Chỉ tách đàn sau khi đã vào trong sân để tránh đẩy ngược ra ngoài biên
        if (enteredMap) {
            double[] separated = applySeparation(dirX, dirY);
            dirX = separated[0];
            dirY = separated[1];
        }

        dx = dirX;
        dy = dirY;
        moving = true;
        updateFacingFromVector(dx, dy);
    }

    /** Đẩy nhẹ quái ra khỏi các quái đồng đội ở quá gần (< 28px) để tránh dồn 1 cục. */
    private double[] applySeparation(double baseDx, double baseDy) {
        double pushX = 0;
        double pushY = 0;
        double myX = getCenterX();
        double myY = getCenterY();
        double minSpacing = 28.0;
        double minSpacingSq = minSpacing * minSpacing;

        for (Monster other : gp.waveManager.getMonsters()) {
            if (other == this || !other.isAlive()) {
                continue;
            }
            double ox = myX - other.getCenterX();
            double oy = myY - other.getCenterY();
            double distSq = ox * ox + oy * oy;
            if (distSq > 0.0 && distSq < minSpacingSq) {
                double dist = Math.sqrt(distSq);
                double strength = (minSpacing - dist) / minSpacing;
                pushX += (ox / dist) * strength * 0.65;
                pushY += (oy / dist) * strength * 0.65;
            }
        }

        double combinedX = baseDx + pushX;
        double combinedY = baseDy + pushY;
        double norm = Math.hypot(combinedX, combinedY);
        if (norm > 0.001) {
            return new double[]{combinedX / norm, combinedY / norm};
        }
        return new double[]{baseDx, baseDy};
    }

    protected void stopAndFace(double targetX, double targetY) {
        dx = 0;
        dy = 0;
        moving = false;
        updateFacingFromVector(targetX - getCenterX(), targetY - getCenterY());
    }

    protected void updateFacingFromVector(double vx, double vy) {
        if (Math.abs(vx) > Math.abs(vy)) {
            direction = vx >= 0 ? "right" : "left";
        } else if (vy != 0) {
            direction = vy > 0 ? "down" : "up";
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        if (!alive) {
            return;
        }

        double lunge = (attackAnimation > 0)
                ? 10.0 * Math.sin(Math.PI * attackAnimation / 12.0)
                : 0.0;
        int drawX = x + (int) Math.round(attackDirX * lunge);
        int drawY = y + (int) Math.round(attackDirY * lunge);

        Graphics2D body = (Graphics2D) g2.create();
        body.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, damageFlashAlpha()));
        drawBody(body, drawX, drawY);
        body.dispose();

        // Nếu bị làm chậm, vẽ icon bông tuyết nhỏ phía trên góc phải
        if (isSlowed()) {
            BufferedImage slowIcon = gp.assets.getImage("ui/slow_status");
            g2.drawImage(slowIcon, drawX + drawSize - 18, drawY - 4, 18, 18, null);
        }

        drawHealthBar(g2);
    }

    public void setDialogue(String line) {
        dialogue = line;
        dialogueTicks = 0;
    }

    private boolean dialogueVisible() {
        return getCenterX() >= 0 && getCenterX() < Viewport.WIDTH
                && getCenterY() >= 0 && getCenterY() < Viewport.HEIGHT;
    }

    public void drawDialogue(Graphics2D graphics) {
        if (!alive || dialogue == null || !dialogueVisible()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            ui.UIFont.enableTextAntialiasing(g);
            var font = ui.UIFont.bold(13);
            var attributed = new java.text.AttributedString(dialogue);
            attributed.addAttribute(java.awt.font.TextAttribute.FONT, font);
            var layout = new java.awt.font.LineBreakMeasurer(attributed.getIterator(), g.getFontRenderContext());
            var rows = new java.util.ArrayList<java.awt.font.TextLayout>();
            int width = 0;
            while (layout.getPosition() < dialogue.length()) {
                var row = layout.nextLayout(245);
                rows.add(row);
                width = Math.max(width, (int) Math.ceil(row.getAdvance()));
            }
            width += 20;
            int height = rows.size() * 18 + 8;
            int cx = (int) getCenterX();
            int left = Math.clamp(cx - width / 2, 4, Viewport.WIDTH - width - 4);
            int top = Math.clamp(y - height - 22, 47, Math.max(47, Viewport.HEIGHT - height - 8));
            ui.GameMenu.pixelSpeechBubble(g, left, top, width, height, cx);
            g.setColor(new Color(37, 34, 38));
            int baseline = top + 18;
            for (var row : rows) {
                row.draw(g, left + 10, baseline);
                baseline += 18;
            }
        } finally {
            g.dispose();
        }
    }

    protected float damageFlashAlpha() {
        return damageFlashTicks > 0 && damageFlashTicks % 4 < 2 ? 0.25f : 1.0f;
    }

    protected void drawBody(Graphics2D g2, int drawX, int drawY) {
        String imageName = "monster/" + spriteName + "_" + direction + "_" + spriteNum;
        g2.drawImage(gp.assets.getImage(imageName), drawX, drawY, drawSize, drawSize, null);
        if (type == MonsterType.GIAI_TICH_2 || type == MonsterType.GIAI_TICH_3) {
            int facingX = direction.equals("left") ? -1 : direction.equals("right") ? 1 : 0;
            int facingY = direction.equals("up") ? -1 : direction.equals("down") ? 1 : 0;
            int handX = drawX + drawSize / 2 + facingX * 12;
            int handY = drawY + drawSize / 2 + facingY * 12;
            Graphics2D weapon = (Graphics2D) g2.create();
            weapon.rotate(Math.atan2(facingY, facingX), handX, handY);
            weapon.drawImage(gp.assets.getImage("items/sabre"), handX - 12, handY - 12, 24, 24, null);
            weapon.dispose();
        }
    }

    private void drawHealthBar(Graphics2D g2) {
        int width = drawSize;
        int height = (drawSize > Viewport.TILE) ? 7 : 5;
        double ratio = Math.max(0.0, (double) hp / maxHp);

        g2.setColor(new Color(20, 20, 28, 210));
        g2.fillRect(x - 1, y - 9, width + 2, height + 2);

        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(x, y - 8, width, height);

        g2.setColor(Color.RED);
        g2.fillRect(x, y - 8, (int) Math.round(width * ratio), height);
    }
}
