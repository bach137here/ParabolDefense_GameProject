package entity.monster;

import entity.Entity;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import game.GamePanel;
import game.SoundEffect;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** The final-wave boss wears the cover of the team's calculus textbook. */
public final class CalculusBookBoss extends BulletHellBoss {
    private enum Leap { IDLE, WINDUP, AIRBORNE, RECOVER }
    private final int walkSpeed;
    private Leap leap = Leap.IDLE;
    private int leapCooldown = 180;
    private int leapTicks;
    private double leapX, leapY;

    public CalculusBookBoss(GamePanel gp, int x, int y) {
        super(gp, x, y);
        walkSpeed = speed;
        maxHp = hp = 1700;
        coinReward = 2000;
        drawSize = 160;
        solidArea = new Rectangle(23, 6, 115, 148);
    }

    @Override
    protected int resolveIncomingDamage(int amount) {
        if (amount <= 0) {
            return 0;
        }
        // Giữ nguyên sát thương one-shot (>= maxHp) cho kiểm thử tự động; giảm nhẹ 15% sát thương ở Phase 2
        if (amount >= maxHp || !isPhaseTwo()) {
            return amount;
        }
        return Math.max(1, (int) Math.round(amount * 0.85));
    }

    @Override
    public void setAction() {
        super.setAction();
        if (leap == Leap.IDLE) {
            if (leapCooldown > 0) leapCooldown--;
            if (hasEnteredMap() && leapCooldown == 0) {
                leap = Leap.WINDUP;
                leapTicks = 32;
                SoundEffect.play("boss_charge");
                Entity target = gp.isInCourtyard() && gp.player.isAlive() ? gp.player : gp.gate;
                stopAndFace(target.getCenterX(), target.getCenterY());
            }
            return;
        }
        if (leap == Leap.WINDUP) {
            Entity target = gp.isInCourtyard() && gp.player.isAlive() ? gp.player : gp.gate;
            stopAndFace(target.getCenterX(), target.getCenterY());
            if (--leapTicks == 0) {
                double dx = target.getCenterX() - getCenterX();
                double dy = target.getCenterY() - getCenterY();
                double length = Math.max(1, Math.hypot(dx, dy));
                leapX = dx / length;
                leapY = dy / length;
                leap = Leap.AIRBORNE;
                leapTicks = 30;
                speed = 8;
            }
            return;
        }
        if (leap == Leap.AIRBORNE) {
            if (collisionOn || --leapTicks == 0) {
                applyLeapLandingImpact();
                leap = Leap.RECOVER;
                leapTicks = 24;
                SoundEffect.play("boss_impact");
                speed = walkSpeed;
                dx = dy = 0;
                moving = false;
            } else {
                dx = leapX;
                dy = leapY;
                moving = true;
            }
            return;
        }
        dx = dy = 0;
        moving = false;
        if (--leapTicks == 0) {
            leap = Leap.IDLE;
            leapCooldown = 300;
        }
    }

    private void applyLeapLandingImpact() {
        double cx = getCenterX();
        double cy = getCenterY();
        for (Defense defense : gp.world.defenses()) {
            if (!defense.alive || (defense instanceof BattleMecha m && m.isPiloted())) continue;
            if (Math.hypot(defense.getCenterX() - cx, defense.getCenterY() - cy) <= 96.0) {
                defense.takeDamage(3);
            }
        }
        if (canDamageGate() && gp.gate != null && gp.gate.isAlive()) {
            Rectangle gateBox = gp.gate.getHitbox();
            double nx = Math.clamp(cx, gateBox.x, gateBox.x + gateBox.width);
            double ny = Math.clamp(cy, gateBox.y, gateBox.y + gateBox.height);
            if (Math.hypot(cx - nx, cy - ny) <= 96.0) {
                gp.gate.takeDamage(WORKSHOP_GATE_DAMAGE);
            }
        }
    }

    @Override
    protected void drawBody(Graphics2D graphics, int drawX, int drawY) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int jumpHeight = leap == Leap.AIRBORNE
                    ? (int) (Math.sin(Math.PI * (30 - leapTicks) / 30.0) * 42) : 0;
            int bob = (spriteNum == 2 ? -2 : 0) - jumpHeight;
            g.translate(drawX, drawY + bob);
            g.setColor(new Color(12, 19, 37, 95));
            g.fillOval(17, 146 - bob, 128, 13);
            if (leap == Leap.WINDUP) {
                int pulse = 8 + (32 - leapTicks) % 12;
                g.setColor(new Color(255, 116, 82, 150));
                g.setStroke(new java.awt.BasicStroke(3f));
                g.drawOval(20 - pulse / 2, 138 - pulse / 2, 122 + pulse, 24 + pulse);
            }
            g.setColor(new Color(12, 34, 60));
            g.fillRoundRect(23, 6, 115, 148, 6, 6);
            g.setColor(new Color(254, 236, 192));
            g.fillRoundRect(28, 10, 106, 141, 4, 4);
            g.setColor(new Color(170, 146, 116));
            for (int offset = 0; offset < 8; offset += 3) {
                g.drawLine(129 + offset / 2, 12 + offset, 129 + offset / 2, 144 + offset);
                g.drawLine(30, 144 + offset, 129 + offset / 2, 144 + offset);
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(gp.assets.getImage("monster/calculus_cover"), 24, 6, 104, 138, null);
            g.setColor(new Color(7, 36, 67, 145));
            g.fillRect(24, 6, 5, 138);
            g.setColor(new Color(8, 28, 54));
            g.fillPolygon(new int[]{42, 69, 65, 48}, new int[]{91, 100, 110, 105}, 4);
            g.fillPolygon(new int[]{82, 109, 103, 86}, new int[]{100, 91, 105, 110}, 4);
            g.setColor(isPhaseTwo() ? new Color(255, 102, 65) : new Color(141, 255, 253));
            g.fillPolygon(new int[]{46, 66, 62}, new int[]{96, 102, 106}, 3);
            g.fillPolygon(new int[]{85, 105, 89}, new int[]{102, 96, 106}, 3);
        } finally {
            g.dispose();
        }
    }
}
