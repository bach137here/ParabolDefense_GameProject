package entity.monster;

import entity.Ally;
import entity.Entity;
import game.GamePanel;
import game.SoundEffect;
import game.GameState;
import entity.defense.Defense;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.List;

/** Ice Bear: a patient axe fighter with a telegraphed, steer-free snowball charge. */
public final class IceBearBoss extends Monster {
    private enum Action { WALK, AXE_WINDUP, AXE_SWING, ROLL_WINDUP, ROLL, ICE_CAST, RECOVER }
    private enum Spell { SHOCKWAVE, FISSURE, HAIL }
    private Spell spell = Spell.SHOCKWAVE;
    private int spellCooldown = 60;
    private double castX, castY, aimX, aimY;
    private Entity spellTarget;
    private boolean spellHit;
    private Action action = Action.WALK;
    private int age, actionTick, axeCooldown, rollCooldown = 210;
    private Entity axeTarget;
    private double rollX, rollY, facing = -1;
    private boolean hitPlayer, hitGate, hitDefense, hitAlly;
    private record Puff(double x, double y, int born) { }
    // Updates run on the game thread while Swing paints on the EDT.
    private final List<Puff> snow = new java.util.ArrayList<>();
    // Rotate the pose before enlarging it so the bear and axe share one pixel grid.
    private static final int PIXEL_SCALE = 2;
    private final BufferedImage sprite = new BufferedImage(88, 88, BufferedImage.TYPE_INT_ARGB);

    public IceBearBoss(GamePanel gp, int x, int y) {
        super(gp, x, y);
        maxHp = hp = 260;
        speed = 2;
        attackPower = 4;
        coinReward = 700;
        spriteName = "ice_bear";
    }

    @Override
    public boolean shieldsShots() {
        return action == Action.ROLL;
    }

    @Override
    public boolean canDamageGate() {
        return true;
    }

    @Override
    public void attack() {
        performAttack(gp.gate, 1.0);
    }

    @Override
    protected void dropLoot() {
        dropBossLoot();
    }

    @Override
    public void update() {
        if (!alive) return;
        age++;
        actionTick++;
        if (axeCooldown > 0) axeCooldown--;
        if (rollCooldown > 0) rollCooldown--;
        if (spellCooldown > 0) spellCooldown--;
        synchronized (snow) {
            snow.removeIf(p -> age - p.born() > 28);
        }
        super.update();
        if (action == Action.ROLL) {
            if (age % 3 == 0) {
                synchronized (snow) {
                    snow.add(new Puff(x + 24, y + 38, age));
                }
            }
            hitDuringRoll();
            if (collisionOn || actionTick >= 60) {
                rollCooldown = 270;
                changeAction(Action.RECOVER);
            }
        }
    }

    private void changeAction(Action next) {
        action = next;
        actionTick = 0;
        dx = dy = 0;
        moving = false;
        speed = next == Action.ROLL ? 6 : 2;
        switch (next) {
            case AXE_WINDUP, ICE_CAST -> SoundEffect.play("boss_charge");
            case ROLL_WINDUP -> SoundEffect.play("boss_growl");
            case AXE_SWING, ROLL -> SoundEffect.play("boss_impact");
            default -> { /* no-op */ }
        }
    }

    private boolean playerAvailable() {
        return gp.player.alive && gp.gameState == GameState.PLAYING;
    }

    private double distanceTo(Entity target) {
        return Math.hypot(target.x + target.solidArea.getCenterX() - x - solidArea.getCenterX(),
                target.y + target.solidArea.getCenterY() - y - solidArea.getCenterY());
    }

    private boolean axeInRange(Entity target) {
        if (target == null || !target.alive) return false;
        if (target == gp.gate) {
            return Math.hypot(x - (gp.gate.getInteractZone().x + 18),
                    y - (gp.gate.y + gp.gate.solidArea.getCenterY() - solidArea.getCenterY())) <= 48;
        }
        if (target == gp.player) return playerAvailable() && distanceTo(target) <= 65;
        if (target instanceof Ally ally) return ally.alive && distanceTo(ally) <= 65;
        if (target instanceof Defense) {
            Defense defense = (Defense) target;
            return defense.alive && distanceTo(defense) <= 65;
        }

        return Math.hypot(x - (gp.gate.getInteractZone().x + 18),
                y - (gp.gate.y + gp.gate.solidArea.getCenterY() - solidArea.getCenterY())) <= 48;
    }

    @Override
    public void setAction() {
        switch (action) {
            case AXE_WINDUP -> {
                if (actionTick >= 30) changeAction(Action.AXE_SWING);
            }
            case AXE_SWING -> {
                if (actionTick == 8 && axeInRange(axeTarget)) {
                    axeTarget.takeDamage(attackPower);

                    //Phản dame hoặc giảm sát thương nếu target là công trình phòng thủ
                    if(axeTarget instanceof Defense) {
                        ((Defense) axeTarget).onDamageBy(this, attackPower);
                    }
                }
                if (actionTick >= 22) {
                    axeCooldown = 50;
                    changeAction(Action.RECOVER);
                }
            }
            case ROLL_WINDUP -> {
                if (actionTick >= 36) {
                    hitPlayer = hitGate = hitDefense = hitAlly = false;
                    changeAction(Action.ROLL);
                    dx = rollX;
                    dy = rollY;
                    moving = true;
                }
            }
            case ROLL -> {
                dx = rollX;
                dy = rollY;
                moving = true;
            }
            case RECOVER -> {
                if (actionTick >= 30) changeAction(Action.WALK);
            }
            case ICE_CAST -> updateSpell();
            case WALK -> {
                Defense blockingDefense = findBlockingDefense();
                if (blockingDefense != null) {
                    double diffX = blockingDefense.getCenterX() - getCenterX();
                    if (Math.abs(diffX) > 1) facing = Math.signum(diffX);
                    dx = dy = 0;
                    moving = false;
                    if (axeCooldown == 0) {
                        axeTarget = blockingDefense;
                        changeAction(Action.AXE_WINDUP);
                    }
                    return;
                }
                walkAndChooseAttack();
            }
        }
    }

    private void walkAndChooseAttack() {
        Ally allyTarget = playerAvailable()
                ? gp.support.nearestAlly(getCenterX(), getCenterY(), 150) : null;
        Entity target = allyTarget != null ? allyTarget
                : playerAvailable() && distanceTo(gp.player) < 170 ? gp.player : gp.gate;
        if (target == null || !target.alive) {
            dx = dy = 0;
            moving = false;
            return;
        }
        double targetX = target == gp.gate ? gp.gate.getInteractZone().x + 18 : target.x;
        double targetY = target == gp.gate
                ? gp.gate.y + gp.gate.solidArea.getCenterY() - solidArea.getCenterY() : target.y;
        boolean corridor = (!hasEnteredMap() || target == gp.gate) && x > 480 && (y < 200 || y > 360);
        if (corridor) {
            targetX = y > 360 ? Math.clamp(x, 540, 660) : Math.clamp(x, 515, 625);
            targetY = 280;
        }
        double diffX = targetX - x;
        double diffY = targetY - y;
        double distance = Math.hypot(diffX, diffY);
        if (Math.abs(diffX) > 1) facing = Math.signum(diffX);
        if (spellCooldown == 0 && playerAvailable() && distanceTo(gp.player) <= 320
                && !gp.cChecker.willCollide(this, 0, 0)) {
            castX = x + solidArea.getCenterX();
            castY = y + solidArea.getCenterY();
            spellTarget = gp.support.nearestAlly(getCenterX(), getCenterY(), 260);
            if (spellTarget == null) spellTarget = gp.player;
            aimX = spellTarget.x + spellTarget.solidArea.getCenterX();
            aimY = spellTarget.y + spellTarget.solidArea.getCenterY();
            double range = Math.hypot(aimX - castX, aimY - castY);
            spell = range < 85 ? Spell.SHOCKWAVE : range < 200 ? Spell.FISSURE : Spell.HAIL;
            if (aimX != castX) facing = Math.signum(aimX - castX);
            spellHit = false;
            changeAction(Action.ICE_CAST);
        } else if (!corridor && axeInRange(target) && axeCooldown == 0) {
            axeTarget = target;
            changeAction(Action.AXE_WINDUP);
        } else if (!corridor && distance > 95 && rollCooldown == 0
                && !gp.cChecker.willCollide(this, 0, 0)) {
            rollX = diffX / distance;
            rollY = diffY / distance;
            changeAction(Action.ROLL_WINDUP);
        } else {
            moving = distance > (target == gp.player ? 42 : 5);
            dx = moving ? diffX / distance : 0;
            dy = moving ? diffY / distance : 0;
        }
    }

    private static final int SPELL_WARNING = 42;
    private static final Color ICE_EDGE = new Color(66, 163, 210);
    private static final Color ICE_LIGHT = new Color(225, 253, 255);

    private void updateSpell() {
        int frame = actionTick - SPELL_WARNING;
        if (frame == 0) SoundEffect.play("boss_volley");
        if (frame >= 0 && !spellHit && playerAvailable()) {
            Entity target = spellTarget != null && spellTarget.alive ? spellTarget : gp.player;
            double px = target.x + target.solidArea.getCenterX();
            double py = target.y + target.solidArea.getCenterY();
            boolean hit = switch (spell) {
                case SHOCKWAVE -> Math.abs(Math.hypot(px - castX, py - castY) - frame * 4) <= 10;
                case FISSURE, HAIL -> {
                    boolean overlaps = false;
                    for (int i = 0; i < zoneCount(); i++) {
                        int phase = frame - i * zoneDelay();
                        if (phase >= 0 && phase < 10 && zone(i).distance(px, py) <= zoneRadius()) overlaps = true;
                    }
                    yield overlaps;
                }
            };
            if (hit) {
                if (target instanceof Ally ally) ally.takeDamage(spell == Spell.HAIL ? 4 : 3);
                else gp.player.takeDamage(spell == Spell.HAIL ? 4 : 3);
                spellHit = true;
            }
        }
        if (frame >= 38) {
            spellCooldown = hp * 2 <= maxHp ? 110 : 180;
            changeAction(Action.RECOVER);
        }
    }

    private int zoneCount() { return spell == Spell.FISSURE ? 6 : 3; }
    private int zoneDelay() { return spell == Spell.FISSURE ? 5 : 12; }
    private int zoneRadius() { return spell == Spell.FISSURE ? 22 : 36; }

    private Point2D zone(int i) {
        double angle = Math.atan2(aimY - castY, aimX - castX);
        double along = (i + 1) * 34;
        if (spell == Spell.FISSURE) return new Point2D.Double(
                castX + along * Math.cos(angle), castY + along * Math.sin(angle));
        int side = i == 1 ? -54 : i == 2 ? 54 : 0;
        return new Point2D.Double(aimX - side * Math.sin(angle), aimY + side * Math.cos(angle));
    }

    private void drawSpell(Graphics2D g) {
        int frame = actionTick - SPELL_WARNING;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        if (spell == Spell.SHOCKWAVE) {
            int radius = frame < 0 ? 152 : frame * 4;
            g.setColor(frame < 0 ? ICE_EDGE : ICE_LIGHT);
            g.setStroke(new BasicStroke(frame < 0 ? 2 : 8));
            g.drawOval((int) castX - radius, (int) castY - radius, radius * 2, radius * 2);
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6;
                int x = (int)(castX + Math.cos(angle) * radius);
                int y = (int)(castY + Math.sin(angle) * radius);
                g.fillRect(x - 3, y - 3, 6, 6);
            }
        } else {
            for (int i = 0; i < zoneCount(); i++) {
                int phase = frame - i * zoneDelay();
                if (phase >= 10) continue;
                Point2D center = zone(i);
                int cx = (int)center.getX(), cy = (int)center.getY(), r = zoneRadius();
                g.setColor(new Color(94, 190, 240, phase < 0 ? 55 : 125));
                g.fillOval(cx-r, cy-r, 2*r, 2*r);
                g.setColor(phase < 0 ? ICE_EDGE : ICE_LIGHT);
                g.drawOval(cx-r, cy-r, 2*r, 2*r);
                if (phase >= 0 || (spell == Spell.HAIL && phase >= -16)) {
                    int bottom = cy + Math.min(0, phase) * 4;
                    int height = spell == Spell.FISSURE ? 30 : 20;
                    int[] xs = {cx, cx+9, cx+3, cx-7};
                    int[] ys = {bottom-height, bottom-10, bottom, bottom-4};
                    g.setColor(ICE_EDGE);
                    g.fillPolygon(xs, ys, 4);
                    g.setColor(ICE_LIGHT);
                    g.fillPolygon(new int[]{cx,cx+2,cx-5}, new int[]{bottom-height,bottom-4,bottom-7}, 3);
                }
            }
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private void hitDuringRoll() {
        entity.defense.BattleMecha controlledMecha = gp.controlledMecha();
        if (!hitPlayer && controlledMecha == null && playerAvailable() && distanceTo(gp.player) <= 45) {
            gp.player.takeDamage(3);
            hitPlayer = true;
        }
        if (!hitGate && gp.gate.alive && axeInRange(gp.gate)) {
            gp.gate.takeDamage(4);
            hitGate = true;
            rollCooldown = 270;
            changeAction(Action.RECOVER);
        }

        if (!hitAlly) {
            for (Ally ally : gp.support.allies()) {
                if (ally.alive && distanceTo(ally) <= 45) {
                    ally.takeDamage(3);
                    hitAlly = true;
                    break;
                }
            }
        }

        if (!hitDefense) {
            for (Defense defense : gp.world.defenses()) {
                if (defense.alive && axeInRange(defense)) {
                    if (defense instanceof entity.defense.BattleMecha mecha && mecha.isPiloted() && mecha.isDodgeActive()) {
                        mecha.onPerfectSkillDodge();
                        continue;
                    }
                    defense.takeDamage(5);
                    hitDefense = true;
                    rollCooldown = 270;
                    changeAction(Action.RECOVER);
                    break;
                }
            }
        }
    }

    @Override
    public void draw(Graphics2D graphics) {
        if (!alive) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int renderAge = age;
        synchronized (snow) {
            for (int i = 0; i < snow.size(); i++) {
                Puff p = snow.get(i);
                double life = Math.max(0, Math.min(1, (renderAge - p.born()) / 28.0));
                g.setColor(new Color(218, 245, 255, (int) (150 * (1 - life))));
                double radius = 4 + life * 9;
                g.fill(new Ellipse2D.Double(p.x() - radius, p.y() - radius, radius * 2, radius));
            }
        }
        if (action == Action.ICE_CAST) drawSpell(g);
        g.translate(x + 24, y + 30);
        g.setColor(new Color(21, 48, 63, 55));
        g.fill(new Ellipse2D.Double(-27, 12, 54, 15));
        if (action == Action.ROLL_WINDUP) {
            g.setColor(new Color(175, 229, 247, 140));
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{5, 5}, 0));
            g.draw(new Line2D.Double(0, 12, rollX * 100, 12 + rollY * 100));
            g.setStroke(new BasicStroke(2));
        }
        Graphics2D pixels = sprite.createGraphics();
        pixels.setComposite(AlphaComposite.Clear);
        pixels.fillRect(0, 0, sprite.getWidth(), sprite.getHeight());
        pixels.setComposite(AlphaComposite.SrcOver);
        pixels.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        pixels.translate(sprite.getWidth() / 2, sprite.getHeight() / 2);
        pixels.scale(1.0 / PIXEL_SCALE, 1.0 / PIXEL_SCALE);
        double walk = moving ? Math.sin(age * .17) : 0;
        if (action == Action.ROLL) {
            drawSnowball(pixels);
        } else {
            double tuck = action == Action.ROLL_WINDUP ? smooth(actionTick / 36.0) : 0;
            double recover = action == Action.RECOVER ? Math.sin(Math.PI * actionTick / 30.0) : 0;
            pixels.translate(0, -2 + Math.sin(age * .055) * .8 - Math.abs(walk) * 1.5 + tuck * 9);
            pixels.scale(facing, 1);
            pixels.scale(1 + tuck * .2 + recover * .06, 1 - tuck * .25 - recover * .08);
            pixels.rotate(walk * .035);
            drawBear(pixels, walk);
        }
        pixels.dispose();
        int width = sprite.getWidth() * PIXEL_SCALE;
        int height = sprite.getHeight() * PIXEL_SCALE;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        Graphics2D spriteG = (Graphics2D) g.create();
        spriteG.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, damageFlashAlpha()));
        spriteG.drawImage(sprite, -width / 2, -height / 2, width, height, null);
        spriteG.dispose();
        g.dispose();
        drawBossLabel(graphics);
    }

    private static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    private static void shape(Graphics2D g, Shape shape, Color fill) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(new Color(103, 133, 143));
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private static final Color FUR = new Color(255, 255, 252);
    private static final Color INK = new Color(53, 50, 49);
    private static final Color FAR_FUR = new Color(233, 236, 230);

    private static void fur(Graphics2D g, Shape outline, Color color) {
        g.setColor(color);
        g.fill(outline);
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.35f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
    }

    private void drawBear(Graphics2D g, double walk) {
        fur(g, new Ellipse2D.Double(-29, -6, 9, 11), FAR_FUR);
        fur(g, new RoundRectangle2D.Double(-21, 7 + 2 * walk, 15, 20, 12, 11), FAR_FUR);
        fur(g, new RoundRectangle2D.Double(3, 6 - 2 * walk, 16, 21, 12, 11), FUR);
        drawSilhouette(g, false);

        // The near arm hangs from the shoulder; leave the shoulder line open.
        Path2D arm = new Path2D.Double();
        arm.moveTo(-22, -13);
        arm.quadTo(-25, -4, -22 + walk, 4);
        arm.curveTo(-20 + walk, 12, -13 + walk, 12, -12 + walk, 6);
        arm.quadTo(-12, 0, -13, -4);
        fur(g, arm, FUR);
        // Shoulder, paw and axe move together. The shaft passes behind the paw.
        Graphics2D shoulder = (Graphics2D) g.create();
        shoulder.translate(5, -13);
        double angle = axeAngle();
        double lift = (angle - .68) * .40;
        shoulder.rotate(lift);
        Graphics2D weapon = (Graphics2D) shoulder.create();
        weapon.translate(16, 13);
        weapon.rotate(angle - lift);
        drawAxe(weapon);
        weapon.dispose();
        Path2D grip = new Path2D.Double();
        grip.moveTo(3, 0);
        grip.quadTo(6, 7, 13, 7);
        grip.curveTo(21, 5, 24, 10, 21, 15);
        grip.quadTo(17, 21, 8, 17);
        grip.quadTo(-2, 14, -5, 6);
        fur(shoulder, grip, FUR);
        shoulder.setColor(FAR_FUR);
        shoulder.fill(new Ellipse2D.Double(10, 14, 9, 3));
        shoulder.dispose();
    }

    private void drawSilhouette(Graphics2D g, boolean tucked) {
        Path2D outline = new Path2D.Double();
        outline.moveTo(-21, -33);
        outline.curveTo(-22, -47, -15, -55, -7, -57);
        outline.curveTo(-10, -66, 0, -66, 1, -58);
        outline.quadTo(8, -60, 14, -57);
        outline.curveTo(17, -64, 24, -60, 20, -54);
        outline.quadTo(25, -49, 25, -40);
        outline.curveTo(36, -40, 37, -28, 29, -22);
        if (tucked) {
            outline.curveTo(14, -9, -20, -10, -21, -33);
        } else {
            // The cheek continues into the chest without a collar-like seam.
            outline.curveTo(20, -16, 24, 1, 18, 12);
            outline.curveTo(11, 24, -18, 23, -25, 11);
            outline.curveTo(-33, -4, -25, -20, -21, -33);
        }
        outline.closePath();
        fur(g, outline, FUR);
        // A single band of cool shadow keeps white fur readable over the paving.
        Graphics2D shade = (Graphics2D) g.create();
        shade.clip(outline);
        shade.setColor(FAR_FUR);
        shade.setStroke(new BasicStroke(5));
        shade.translate(3, -2);
        shade.draw(outline);
        shade.dispose();
        g.setColor(INK);
        g.draw(outline);
        g.setColor(new Color(28, 26, 25));
        if (age % 240 >= 229 && age % 240 <= 236) {
            g.drawLine(4, -42, 7, -42);
            g.drawLine(19, -42, 22, -42);
        } else {
            g.fill(new Ellipse2D.Double(4, -44, 3, 3.3));
            g.fill(new Ellipse2D.Double(19, -44, 3, 3.3));
        }
        g.fill(new Ellipse2D.Double(20, -38.5, 8.5, 4.3));
        g.draw(new QuadCurve2D.Double(16, -22, 18, -23, 20, -22));
    }

    private double axeAngle() {
        if (action == Action.ICE_CAST) {
            return .68 - smooth(actionTick / (double) SPELL_WARNING) * 2.1
                    + smooth((actionTick - SPELL_WARNING) / 9.0) * 2.1;
        }
        double angle = .68 + Math.sin(age * .08) * .04;
        if (action == Action.AXE_WINDUP) angle = .68 - smooth(actionTick / 30.0) * 2.5;
        if (action == Action.AXE_SWING) {
            angle = -1.82 + smooth(actionTick / 13.0) * 3.4
                    - smooth((actionTick - 13) / 9.0) * .90;
        }
        return angle;
    }

    private void drawAxe(Graphics2D g) {
        if (action == Action.AXE_SWING && actionTick < 15) {
            g.setColor(new Color(203, 242, 255, 110));
            g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(-35, -40, 72, 72, 10, 115, Arc2D.OPEN));
        }
        shape(g, new RoundRectangle2D.Double(-3, -33, 6, 53, 4, 4), new Color(163, 115, 74));
        Path2D blade = new Path2D.Double();
        blade.moveTo(-2, -33);
        blade.lineTo(9, -37);
        blade.quadTo(15, -41, 24, -39);
        blade.quadTo(20, -25, 25, -16);
        blade.quadTo(12, -14, 7, -25);
        blade.lineTo(-2, -25);
        blade.closePath();
        shape(g, blade, new Color(183, 216, 226));
        g.setColor(new Color(244, 254, 255));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(23, -37, 19, -27, 24, -18));
    }

    private void drawSnowball(Graphics2D g) {
        double bounce = Math.abs(Math.sin(actionTick * .3)) * 3;
        g.translate(0, -4 - bounce);
        shape(g, new Ellipse2D.Double(-29, -29, 58, 58), new Color(226, 245, 250));
        g.rotate(actionTick * .24 * (rollX < 0 ? -1 : 1));
        g.setColor(new Color(251, 255, 253));
        g.fill(new Ellipse2D.Double(-22, -25, 43, 44));
        g.setColor(new Color(159, 207, 224));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 6; i++) {
            g.rotate(Math.PI / 3);
            g.drawLine(0, 15, 0, 25);
            g.drawLine(0, 21, -4, 18);
            g.drawLine(0, 21, 4, 18);
        }
        // Tucked paws and recognizable face remain visible while tumbling.
        Graphics2D tucked = (Graphics2D) g.create();
        tucked.translate(-2, 21);
        tucked.scale(.65, .65);
        drawSilhouette(tucked, true);
        tucked.dispose();
        shape(g, new Ellipse2D.Double(-21, 4, 14, 11), new Color(245, 250, 244));
        shape(g, new Ellipse2D.Double(7, 4, 14, 11), new Color(245, 250, 244));
    }

    private void drawBossLabel(Graphics2D graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int left = x - 15;
        int top = y - 50;
        ui.GameMenu.pixelBoxFlat(g, left - 2, top - 2, 82, 11, new Color(0x789388), new Color(0x17272A));
        g.setColor(new Color(0x101D20));
        g.fillRect(left, top, 78, 7);
        int fillW = (int) Math.round(76.0 * Math.clamp((double) hp / maxHp, 0.0, 1.0));
        if (fillW > 0) {
            g.setColor(new Color(147, 222, 239));
            g.fillRect(left + 1, top + 1, fillW, 5);
            g.setColor(new Color(224, 250, 255));
            g.fillRect(left + 1, top + 1, fillW, 2);
        }
        g.setColor(new Color(0x101D20));
        ui.UIFont.draw(g, "ICE BEAR", x - 1, top - 5, Font.BOLD, 10);
        g.setColor(new Color(243, 253, 255));
        ui.UIFont.draw(g, "ICE BEAR", x - 2, top - 6, Font.BOLD, 10);
        g.dispose();
    }
}
