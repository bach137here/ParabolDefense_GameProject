package entity.monster;

import game.GamePanel;
import game.GameState;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.concurrent.atomic.AtomicReference;

/** Dependency-free desktop checks. Run with -ea and java.awt.headless=true. */
public final class IceBearBossCheck {
    public static void main(String[] args) throws Exception {
        GamePanel gp = new GamePanel();
        gp.player.x = 490;
        gp.player.y = 280;
        IceBearBoss bear = new IceBearBoss(gp, 450, 280);
        assert bear.speed == 2 : "Ice Bear should move faster than a standard monster";
        assert bear.canDamageGate() : "Ice Bear can attack the gate like a regular monster";
        gp.player.x = 800;
        int startBearX = bear.x;
        bear.update();
        assert bear.x < startBearX : "Ice Bear should march toward the gate when player is far away";
        int gateHp = gp.gate.hp;
        bear.attack();
        assert gp.gate.hp == gateHp - bear.attackPower : "Ice Bear should attack the gate normally";

        gp = new GamePanel();
        gp.player.x = 490;
        gp.player.y = 280;
        bear = new IceBearBoss(gp, 450, 280);
        int hp = gp.player.hp;
        for (int i = 0; i < 29; i++) bear.update();
        assert gp.player.hp == hp : "Axe must telegraph before damage";
        for (int i = 0; i < 15; i++) bear.update();
        assert gp.player.hp == hp - bear.attackPower : "One axe strike, one hit";

        gp = new GamePanel();
        gp.player.x = 490;
        gp.player.y = 280;
        bear = new IceBearBoss(gp, 450, 280);
        bear.update();
        gp.player.x = 750;
        for (int i = 0; i < 45; i++) bear.update();
        assert gp.player.hp == gp.player.maxHp : "Moving out of axe range dodges it";

        gp = new GamePanel();
        gp.player.x = 100;
        gp.player.y = 100;
        bear = new IceBearBoss(gp, 800, 280);
        for (int i = 0; i < 600 && !bear.shieldsShots(); i++) bear.update();
        assert bear.shieldsShots() : "Snowball roll should deflect incoming shots";
        gp.player.invincibleCounter = 0;
        hp = gp.player.hp;
        for (int i = 0; i < 20; i++) {
            gp.player.x = bear.x - 10;
            gp.player.y = bear.y;
            bear.update();
        }
        assert gp.player.hp == hp - 3 : "Snowball roll deals boosted contact damage only once";

        // Move the already rolling boss beside the courtyard's left boundary.
        bear.x = 104;
        bear.y = 280;
        for (int i = 0; i < 10; i++) bear.update();
        assert !bear.shieldsShots() && bear.speed == 2 : "Wall contact should end the charge at walking speed";
        assert !gp.cChecker.willCollide(bear, 0, 0) : "Charge cannot leave the map";

        gp = new GamePanel();
        gp.gameState = GameState.WORKSHOP;
        gp.player.x = 490;
        gp.player.y = 280;
        bear = new IceBearBoss(gp, 450, 280);
        for (int i = 0; i < 120; i++) bear.update();
        assert gp.player.hp == gp.player.maxHp : "Workshop player is safe";

        // Observe real update frames, and render a contact sheet without advancing on draw.
        gp = new GamePanel();
        gp.player.x = 100;
        gp.player.y = 100;
        bear = new IceBearBoss(gp, 800, 280);
        BufferedImage sheet = new BufferedImage(960, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(36, 57, 69));
        g.fillRect(0, 0, 960, 400);
        boolean rolled = false;
        int[] frames = {1, 60, 180, 220, 240, 250, 270, 300, 340, 380, 430, 490};
        int cell = 0;
        for (int tick = 1; tick <= 600; tick++) {
            int oldX = bear.x;
            bear.update();
            rolled |= Math.abs(bear.x - oldX) >= 4;
            assert !gp.cChecker.willCollide(bear, 0, 0) : "Charge respects map walls";
            if (cell < frames.length && tick == frames[cell]) {
                int cx = (cell % 6) * 160;
                int cy = (cell / 6) * 200;
                Graphics2D tile = (Graphics2D) g.create(cx, cy, 160, 200);
                tile.setColor(Color.WHITE);
                tile.drawString("Frame " + tick, 12, 185);
                tile.translate(56 - bear.x, 90 - bear.y);
                bear.draw(tile);
                tile.dispose();
                cell++;
            }
        }
        assert rolled : "Boss must use its snowball charge";
        int stillX = bear.x;
        int stillY = bear.y;
        int stillHp = gp.gate.hp;
        Graphics2D repaint = new BufferedImage(1024, 572, BufferedImage.TYPE_INT_ARGB).createGraphics();
        for (int i = 0; i < 10; i++) bear.draw(repaint);
        repaint.dispose();
        assert bear.x == stillX && bear.y == stillY && gp.gate.hp == stillHp
                : "Repainting must not advance simulation";
        g.dispose();
        new File("target").mkdirs();
        ImageIO.write(sheet, "png", new File("target/ice-bear-preview.png"));
        int lootBefore = gp.items.getDroppedItems().size();
        bear.takeDamage(bear.maxHp);
        int lootAfter = gp.items.getDroppedItems().size();
        int dropped = lootAfter - lootBefore;
        assert dropped >= 0 && dropped <= 3 : "Boss rolls a circuit, a calculus heart and a grade A once each";
        bear.takeDamage(bear.maxHp);
        assert gp.items.getDroppedItems().size() == lootAfter : "Boss loot only drops once";
        int deadX = bear.x;
        for (int i = 0; i < 100; i++) bear.update();
        assert !bear.alive && bear.x == deadX : "Dead boss stops acting";

        gp = new GamePanel();
        assert gp.waveManager.getCoins() == 1200;
        int[] icePerWave = new int[11];
        for (int tick = 0; tick < 40000 && !gp.waveManager.isCompleted(); tick++) {
            gp.waveManager.update();
            for (Monster monster : gp.waveManager.getMonsters()) {
                if (monster instanceof IceBearBoss) {
                    icePerWave[gp.waveManager.getWaveNumber()]++;
                }
                monster.takeDamage(monster.maxHp);
            }
        }
        assert gp.waveManager.isCompleted();
        for (int n = 1; n <= 10; n++) {

            assert icePerWave[n] == ((n == 4 || n == 8) ? 1 : 0);
        }
        for (int range : new int[]{48, 136, 240}) {
            checkSpell(range, false);
            checkSpell(range, true);
        }

        GamePanel threadedGame = new GamePanel();
        threadedGame.player.x = 100;
        threadedGame.player.y = 100;
        IceBearBoss threadedBear = new IceBearBoss(threadedGame, 800, 280);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread updater = new Thread(() -> {
            for (int i = 0; i < 80000; i++) {
                if (i % 180 == 0) {
                    threadedBear.x = 800;
                    threadedBear.y = 280;
                }
                threadedBear.update();
            }
        });
        updater.setUncaughtExceptionHandler((thread, error) -> failure.set(error));
        Graphics2D concurrentGraphics = new BufferedImage(1024, 572, BufferedImage.TYPE_INT_ARGB).createGraphics();
        updater.start();
        try {
            do {
                threadedBear.draw(concurrentGraphics);
            } while (updater.isAlive());
        } catch (Throwable error) {
            failure.set(error);
        } finally {
            updater.join();
            concurrentGraphics.dispose();
        }
        if (failure.get() != null) throw new AssertionError("Concurrent update/render failed", failure.get());
        System.out.println("PASS: axe, roll, three ice spells, dodges, workshop, walls, loot, waves 1-10, concurrent rendering");
    }

    private static void checkSpell(int range, boolean dodge) {
        GamePanel gp = new GamePanel();
        gp.player.x = 100;
        gp.player.y = 100;
        IceBearBoss bear = new IceBearBoss(gp, 700, 280);
        for (int i = 0; i < 89; i++) bear.update();
        gp.player.x = bear.x - range;
        gp.player.y = bear.y;
        int hp = gp.player.hp;
        for (int i = 0; i < 42; i++) bear.update();
        assert gp.player.hp == hp : "Spell must telegraph";
        if (dodge) gp.player.y += 190;
        for (int i = 0; i < 40; i++) bear.update();
        int damage = range == 240 ? 4 : 3;
        assert gp.player.hp == hp - (dodge ? 0 : damage) : "Spell hit or dodge at " + range;
    }
}
