package game;


import view.Viewport;
import entity.DanmakuProjectile;
import entity.Projectile;
import entity.defense.BattleMecha;
import entity.monster.BulletHellBoss;
import entity.monster.CalculusBookBoss;
import entity.monster.ChronoMinionNode;
import entity.monster.ChronoSkillEffect;
import entity.monster.ChronosOverlordBoss;
import entity.monster.IceBearBoss;
import entity.monster.Monster;
import entity.monster.MonsterType;
import entity.monster.PointFMonster;
import entity.monster.TouhouBoss;
import item.CraftingManager;
import item.EquipmentType;
import item.ItemType;
import item.RecipeBook;
import story.StoryCampaign;

import java.awt.Graphics2D;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

/** Comprehensive headless verification for BattleMecha, TouhouBoss, ChronosOverlordBoss, and Workshop wiring. */
public final class MechaBossSuiteCheck {

    private static GamePanel newPlayingGame() {
        GamePanel gp = new GamePanel();
        gp.setSize(Viewport.WIDTH, Viewport.HEIGHT);
        gp.player.setDefaultValue();
        gp.gameState = GameState.PLAYING;
        gp.player.x = 360;
        gp.player.y = 260;
        return gp;
    }

    private static void pressKey(GamePanel gp, int code) {
        KeyEvent ev = new KeyEvent(gp, KeyEvent.KEY_PRESSED, 0, 0, code, KeyEvent.CHAR_UNDEFINED);
        gp.keyH.keyPressed(ev);
        gp.update();
        gp.keyH.keyReleased(ev);
    }

    static void craftPlaceMountAndControlMecha() {
        GamePanel gp = newPlayingGame();
        gp.gameState = GameState.WORKSHOP;
        gp.player.inventory.clear();
        var mechaRecipe = gp.crafting.getRecipes().stream()
                .filter(r -> r.getItemResult() == ItemType.BATTLE_MECHA)
                .findFirst()
                .orElseThrow();
        mechaRecipe.getIngredients().forEach((ingredient, amount) ->
                gp.player.inventory.add(ingredient,
                        ingredient == ItemType.CALCULUS_HEART ? amount - 1 : amount));
        assert gp.crafting.craft(mechaRecipe) == CraftingManager.Result.MISSING_ITEMS;
        gp.player.inventory.add(ItemType.CALCULUS_HEART, 1);
        assert gp.crafting.craft(mechaRecipe) == CraftingManager.Result.OK;
        assert gp.player.equipment.quickCount(ItemType.BATTLE_MECHA) == 1;

        gp.gameState = GameState.PLAYING;
        gp.player.x = 360;
        gp.player.y = 260;
        gp.player.facingX = 1;
        gp.player.facingY = 0;

        gp.startDefensePlacement(ItemType.BATTLE_MECHA);
        assert gp.isPlacingDefense();
        pressKey(gp, KeyEvent.VK_E);
        assert !gp.isPlacingDefense();
        BattleMecha mecha = gp.world.defenses().stream()
                .filter(BattleMecha.class::isInstance)
                .map(BattleMecha.class::cast)
                .findFirst()
                .orElseThrow();

        // Mount with E; verify Lv.1-only (no upgrade) & balanced starting stats
        assert mecha.maxHp == 110 && mecha.getEnergy() == 25 && !mecha.canCastEmpBomb()
                : "Fresh Mecha must start with 110 HP and 25 EMP energy";
        assert !mecha.canUpgrade() && !mecha.upgrade() && mecha.getLevel() == 1 && mecha.getMaxLevel() == 1
                : "BattleMecha must be locked to Lv.1 and cannot be upgraded";
        pressKey(gp, KeyEvent.VK_E);
        assert mecha.isPiloted() && gp.controlledMecha() == mecha;
        assert gp.player.pilotedMecha() == mecha;

        // 360 mouse aim + normal WASD movement speed
        gp.mouseH.mouseMoved(new MouseEvent(gp, MouseEvent.MOUSE_MOVED, 0, 0,
                (int) mecha.getCenterX() + 120, (int) mecha.getCenterY() - 120, 0, false));
        gp.keyH.rightPressed = true;
        int startX = mecha.x;
        gp.update();
        int normalStep = mecha.x - startX;
        assert normalStep >= 4 : "Normal Mecha movement should move ~4px/frame, got " + normalStep;
        assert mecha.getAimAngle() < 0 : "Aim angle should point upper-right toward mouse";
        gp.keyH.rightPressed = false;

        // Dash with SHIFT grants i-frames, burst speed, and phases cleanly through enemy danmaku + CC
        for (int i = 0; i < 60; i++) gp.update();
        gp.world.projectiles().clear();
        mecha.invincibleCounter = 0;
        int hpBeforeDash = mecha.hp;
        DanmakuProjectile overlapBullet = new DanmakuProjectile(
                gp, mecha.getCenterX(), mecha.getCenterY(), Math.PI, 0.5,
                Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_red", false, 5);
        gp.world.projectiles().add(overlapBullet);
        int dashStart = mecha.x;
        gp.keyH.rightPressed = true;
        pressKey(gp, KeyEvent.VK_SHIFT);
        gp.keyH.rightPressed = false;
        assert mecha.x - dashStart >= 10 : "Shift Dash should surge forward";
        assert mecha.invincibleCounter > 0 && mecha.isDashing() : "Dash must grant i-frames and dashing state";
        assert mecha.hp == hpBeforeDash : "Dash must phase through overlapping enemy danmaku with 0 damage";
        assert overlapBullet.alive : "Phased bullet should pass cleanly without hitting Mecha during Dash";
        mecha.applyStun(40);
        mecha.applyKnockup(30, -30, 0);
        assert !mecha.isStunned() && !mecha.isAirborne() : "Dash i-frames must block Stun and Knockup";

        // Post-dash lingering invulnerability frames right after Mecha Dash finishes
        for (int i = 0; i < 15 && mecha.isDashing(); i++) gp.update();
        assert !mecha.isDashing() && mecha.isPostDashInvulnerable() && mecha.isDodgeActive()
                && mecha.getDashInvulnFrames() >= 8
                : "Mecha must retain post-dash invulnerability frames after dash ends";
        gp.world.projectiles().clear();
        DanmakuProjectile postDashBullet = new DanmakuProjectile(
                gp, mecha.getCenterX(), mecha.getCenterY(), Math.PI, 0.5,
                Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_red", false, 5);
        gp.world.projectiles().add(postDashBullet);
        gp.update();
        assert mecha.hp == hpBeforeDash && postDashBullet.alive
                : "Post-dash i-frames must phase through enemy danmaku with 0 damage";
        mecha.applyStun(30);
        assert !mecha.isStunned() : "Post-dash i-frames must also block Stun";

        // Dash also dodges Boss Meteor Strike AOE cleanly and rewards bonus Graze energy
        for (int i = 0; i < 75; i++) gp.update();
        mecha.invincibleCounter = 0;
        int hpBeforeMeteor = mecha.hp;
        int energyBeforeMeteor = mecha.getEnergy();
        ChronoSkillEffect mechaMeteor = new ChronoSkillEffect(
                ChronoSkillEffect.Kind.METEOR_STRIKE,
                mecha.getCenterX(), mecha.getCenterY(), 80, 6, 1, 10);
        pressKey(gp, KeyEvent.VK_SHIFT);
        mechaMeteor.update(gp);
        assert mecha.hp == hpBeforeMeteor : "Mecha Dash must dodge Meteor Strike AOE with 0 damage";
        assert mecha.getEnergy() > energyBeforeMeteor : "Dodging Meteor Strike with Dash must reward EMP energy";

        // When NOT dashing, Stun locks Mecha and F (EMP Bomb) breaks Stun once EMP energy >= 50
        for (int i = 0; i < 40; i++) gp.update();
        mecha.refillFull();
        mecha.invincibleCounter = 0;
        mecha.applyStun(40);
        assert mecha.isStunned() : "Stun should apply when not dashing or invulnerable";
        pressKey(gp, KeyEvent.VK_F);
        assert !mecha.isStunned() : "EMP Bomb (F) must cleanse Stun on Mecha";

        // Primary twin plasma requires holding SPACE or Left Mouse Button (no auto-fire toggle)
        gp.world.projectiles().clear();
        mecha.x = 360;
        mecha.y = 260;
        gp.player.syncToMecha(mecha);
        for (int i = 0; i < 12; i++) gp.update();
        gp.keyH.shootPressed = true;
        gp.update();
        gp.keyH.shootPressed = false;
        assert gp.world.projectiles().size() == 2 : "Holding SPACE must spawn twin plasma bolts";

        // Holding Left Mouse Button fires continuously; releasing stops firing immediately
        gp.world.projectiles().clear();
        for (int i = 0; i < 10; i++) gp.update();
        MouseEvent leftDown = new MouseEvent(gp, MouseEvent.MOUSE_PRESSED, 0,
                InputEvent.BUTTON1_DOWN_MASK, (int) mecha.getCenterX() + 200, (int) mecha.getCenterY(),
                1, false, MouseEvent.BUTTON1);
        MouseEvent leftUp = new MouseEvent(gp, MouseEvent.MOUSE_RELEASED, 0,
                0, (int) mecha.getCenterX() + 200, (int) mecha.getCenterY(),
                1, false, MouseEvent.BUTTON1);
        gp.mouseH.mousePressed(leftDown);
        for (int i = 0; i < 10; i++) gp.update();
        assert gp.world.projectiles().size() >= 2 : "Holding Left Mouse Button must continuously fire twin plasma";
        gp.mouseH.mouseReleased(leftUp);
        gp.world.projectiles().clear();
        for (int i = 0; i < 12; i++) gp.update();
        assert gp.world.projectiles().isEmpty() : "Releasing Left Mouse Button must stop firing (no auto-fire toggle)";

        // Both twin plasma bolts must converge onto a distant 400px target (both 2-dmg bolts hit -> 4 HP kill)
        gp.world.projectiles().clear();
        for (int i = 0; i < 10; i++) gp.update();
        Monster convergeTarget = new Monster(gp, MonsterType.DEADLINE_GHOST, (int) mecha.getCenterX() + 376, (int) mecha.getCenterY() - 24);
        convergeTarget.maxHp = convergeTarget.hp = 4;
        gp.waveManager.spawnMinion(convergeTarget);
        gp.mouseH.mouseMoved(new MouseEvent(gp, MouseEvent.MOUSE_MOVED, 0, 0,
                (int) convergeTarget.getCenterX(), (int) convergeTarget.getCenterY(), 0, false));
        gp.keyH.shootPressed = true;
        gp.update();
        gp.keyH.shootPressed = false;
        for (int i = 0; i < 45; i++) gp.update();
        assert !convergeTarget.alive : "Both converged twin plasma bolts must strike the 400px target";

        Monster g1 = new Monster(gp, MonsterType.DEADLINE_GHOST, (int) mecha.getCenterX() + 60, (int) mecha.getCenterY() - 24);
        Monster g2 = new Monster(gp, MonsterType.DEADLINE_GHOST, (int) mecha.getCenterX() + 110, (int) mecha.getCenterY() - 24);
        gp.waveManager.spawnMinion(g1);
        gp.waveManager.spawnMinion(g2);
        gp.world.projectiles().clear();
        MouseEvent rightDown = new MouseEvent(gp, MouseEvent.MOUSE_PRESSED, 0,
                InputEvent.BUTTON3_DOWN_MASK, (int) mecha.getCenterX() + 200, (int) mecha.getCenterY(),
                1, false, MouseEvent.BUTTON3);
        MouseEvent rightUp = new MouseEvent(gp, MouseEvent.MOUSE_RELEASED, 0,
                0, (int) mecha.getCenterX() + 200, (int) mecha.getCenterY(),
                1, false, MouseEvent.BUTTON3);
        gp.mouseH.mousePressed(rightDown);
        gp.mouseH.mouseReleased(rightUp);
        gp.update();
        assert gp.world.projectiles().size() == 1 : "Right-click heavy attack should fire 1 large piercing shell";
        assert mecha.getCannonCooldown() > 0 : "Right-click heavy attack must consume cannon cooldown";
        for (int i = 0; i < 20; i++) gp.update();
        assert !g1.alive && !g2.alive : "Piercing heavy cannon should penetrate multiple monsters";
        mecha.refillFull();
        gp.world.projectiles().clear();
        // F key triggers EMP bomb (not heavy cannon)
        int energyBeforeEmp = mecha.getEnergy();
        pressKey(gp, KeyEvent.VK_F);
        assert mecha.getEnergy() == energyBeforeEmp - 50 : "F key must trigger EMP bomb";
        assert gp.world.projectiles().isEmpty() : "F key must no longer fire heavy cannon";

        // Aegis Reflector Shield (V): absorbs danmaku, blocks Stun, fires counter-bolt, and does NOT grant free EMP energy
        gp.world.projectiles().clear();
        mecha.invincibleCounter = 0;
        int hpBeforeShield = mecha.hp;
        int energyBeforeShield = mecha.getEnergy();
        pressKey(gp, KeyEvent.VK_V);
        assert mecha.isShieldActive() && mecha.getShieldHp() == 35
                : "Pressing V must activate Aegis Reflector Shield with 35 HP";
        DanmakuProjectile blockedBullet = new DanmakuProjectile(
                gp, mecha.getCenterX(), mecha.getCenterY(), Math.PI, 0.5,
                Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_red", false, 5);
        gp.world.projectiles().add(blockedBullet);
        gp.update();
        assert !blockedBullet.alive && mecha.hp == hpBeforeShield && mecha.getShieldHp() < 35
                : "Aegis Shield must intercept enemy danmaku and protect Mecha HP";
        assert mecha.getEnergy() == energyBeforeShield
                : "Aegis Shield interception must not grant free EMP energy";
        assert gp.world.projectiles().stream().anyMatch(p -> p instanceof DanmakuProjectile dp && dp.getTeam() == Projectile.Team.PLAYER_SIDE)
                : "Aegis Shield interception must fire retaliatory counter-bolt";
        mecha.applyStun(30);
        assert !mecha.isStunned() : "Aegis Shield must block Stun";

        // Homing Missile Salvo (R): spawns 3 missiles that curve toward target and destroy it
        gp.world.projectiles().clear();
        Monster missileTarget = new Monster(gp, MonsterType.DEADLINE_GHOST, (int) mecha.getCenterX() + 180, (int) mecha.getCenterY() - 95);
        gp.waveManager.spawnMinion(missileTarget);
        pressKey(gp, KeyEvent.VK_R);
        long missileCount = gp.world.projectiles().stream()
                .filter(p -> p instanceof DanmakuProjectile dp && dp.getTeam() == Projectile.Team.PLAYER_SIDE)
                .count();
        assert missileCount == 3 : "Pressing R must launch 3 homing missiles, got " + missileCount;
        for (int i = 0; i < 65; i++) gp.update();
        assert !missileTarget.alive : "Homing missile salvo must steer to hit off-axis target";

        // Clear shield & refill before testing Mecha dismount/destruction ejection
        mecha.refillFull();

        // Dismount with E, then test safe ejection when Mecha is destroyed while piloted
        pressKey(gp, KeyEvent.VK_E);
        assert !mecha.isPiloted() && gp.player.pilotedMecha() == null;
        pressKey(gp, KeyEvent.VK_E);
        assert mecha.isPiloted();
        mecha.invincibleCounter = 0;
        mecha.takeDamage(mecha.maxHp);
        assert !mecha.alive && !mecha.isPiloted() && gp.player.pilotedMecha() == null && gp.player.alive;
        assert gp.player.invincibleCounter >= 60 : "Destroying piloted Mecha must safely eject pilot with i-frames";

        // Player on-foot Dash (SHIFT) also phases through enemy danmaku cleanly
        gp.player.invincibleCounter = 0;
        int playerHpBefore = gp.player.hp;
        gp.world.projectiles().clear();
        gp.world.projectiles().add(new DanmakuProjectile(
                gp, gp.player.getCenterX(), gp.player.getCenterY(), Math.PI, 0.5,
                Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_blue", false, 4));
        pressKey(gp, KeyEvent.VK_SHIFT);
        assert gp.player.isDashing() && gp.player.hp == playerHpBefore
                : "Player on-foot Dash (SHIFT) must phase through enemy danmaku cleanly";

        // Post-dash lingering invulnerability frames right after Player on-foot Dash finishes
        for (int i = 0; i < 15 && gp.player.isDashing(); i++) gp.update();
        assert !gp.player.isDashing() && gp.player.isPostDashInvulnerable() && gp.player.isDodgeActive()
                && gp.player.getDashInvulnFrames() >= 20
                : "Player must retain post-dash invulnerability frames after dash ends";
        gp.world.projectiles().clear();
        gp.world.projectiles().add(new DanmakuProjectile(
                gp, gp.player.getCenterX(), gp.player.getCenterY(), Math.PI, 0.5,
                Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_blue", false, 4));
        gp.update();
        assert gp.player.hp == playerHpBefore
                : "Player post-dash i-frames must phase through enemy danmaku with 0 damage";
        gp.player.applyStun(30);
        assert !gp.player.isStunned() : "Player post-dash i-frames must block Stun";

        ChronoSkillEffect playerMeteor = new ChronoSkillEffect(
                ChronoSkillEffect.Kind.METEOR_STRIKE,
                gp.player.getCenterX(), gp.player.getCenterY(), 80, 6, 1, 10);
        playerMeteor.update(gp);
        assert gp.player.hp == playerHpBefore : "Player on-foot Dash must dodge Meteor Strike AOE cleanly";
    }

    static void touhouBossPhasesBulletClearGrazeAndLasers() {
        GamePanel gp = newPlayingGame();
        BattleMecha mecha = new BattleMecha(gp, 320, 240);
        gp.world.defenses().add(mecha);
        mecha.mount(gp.player);

        TouhouBoss boss = new TouhouBoss(gp, 860, 210, true);
        assert boss.maxHp >= 1100 : "TouhouBoss EX should have high Raid-tier HP";
        for (int p = 1; p <= 3; p++) {
            for (int f = 1; f <= 4; f++) {
                assert gp.assets.getImage("monster/touhou_boss_p" + p + "_fly_" + f).getWidth() == 168;
                assert gp.assets.getImage("monster/touhou_boss_p" + p + "_cast_" + f).getWidth() == 168;
            }
            for (int f = 1; f <= 2; f++) {
                assert gp.assets.getImage("monster/touhou_boss_p" + p + "_laser_" + f).getWidth() == 168;
            }
        }
        assert gp.assets.getImage("projectile/danmaku_metal_shard").getWidth() == 48;
        gp.waveManager.spawnMinion(boss);

        // Run until boss enters map and fires Phase 1 Ferro-Shards + danmaku
        boolean sawTouhouFly = false;
        boolean sawTouhouCast = false;
        boolean sawMetalShard = false;
        for (int t = 0; t < 160; t++) {
            gp.update();
            if (boss.getAnimState() == TouhouBoss.AnimState.FLY) sawTouhouFly = true;
            if (boss.getAnimState() == TouhouBoss.AnimState.CAST) sawTouhouCast = true;
            if (boss.getPendingShardCount() > 0) sawMetalShard = true;
        }
        assert sawTouhouFly && sawTouhouCast : "TouhouBoss must animate FLY and CAST states";
        assert sawMetalShard : "TouhouBoss should summon telegraphed Ferro-Shards in Phase 1";
        assert boss.hasEnteredMap();
        assert gp.world.projectiles().stream().anyMatch(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku())
                : "TouhouBoss should fire DanmakuProjectiles in Phase 1";

        // Verify boss armor mitigates incoming hits while keeping full one-shot kill working in wave tests
        int hpBeforeArmorHit = boss.hp;
        boss.takeDamage(100);
        assert boss.hp > hpBeforeArmorHit - 100 && boss.hp < hpBeforeArmorHit
                : "TouhouBoss armor should mitigate damage, hpBefore=" + hpBeforeArmorHit + ", after=" + boss.hp;

        // Test Graze reward when enemy danmaku passes near Mecha without hitting 10x10 core
        gp.world.projectiles().clear();
        int beforeCoins = gp.wallet.coins();
        DanmakuProjectile near = new DanmakuProjectile(
                gp, mecha.getCenterX(), mecha.getCenterY() - 18, 0.0, 1.0,
                Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_red", false, 2);
        gp.world.projectiles().add(near);
        gp.update();
        assert gp.wallet.coins() > beforeCoins : "Grazing danmaku near Mecha core should award bonus coins";

        // Transition Phase 1 -> Phase 2 triggers Bullet Clear of enemy danmaku & SpellBuff
        assert gp.world.projectiles().stream().anyMatch(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku());
        boss.takeDamage(320);
        gp.update();
        assert boss.getCurrentPhase() == TouhouBoss.Phase.PHASE_2;
        assert boss.getActiveBuff() != TouhouBoss.SpellBuff.NONE
                : "TouhouBoss should activate a self-buff on Phase 2 transition";
        assert gp.world.projectiles().stream().noneMatch(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku())
                : "Phase transition must Bullet Clear enemy danmaku";

        // Let transition finish and advance into Phase 3 & Phase 4
        for (int t = 0; t < 70; t++) gp.update();
        boss.takeDamage(850);
        gp.update();
        assert boss.getCurrentPhase() == TouhouBoss.Phase.PHASE_3;
        for (int t = 0; t < 70; t++) gp.update();
        boss.takeDamage(370);
        gp.update();
        assert boss.getCurrentPhase() == TouhouBoss.Phase.PHASE_4_FINAL;

        boolean sawTouhouLaser = false;
        boolean sawPolarity = false;
        boolean sawIronMeteor = false;
        boolean sawTouhouRecovery = false;
        for (int t = 0; t < 290; t++) {
            gp.update();
            if (boss.getAnimState() == TouhouBoss.AnimState.LASER) sawTouhouLaser = true;
            if (boss.isPolarityFieldActive()) sawPolarity = true;
            if (boss.getActiveIronMeteorCount() > 0) sawIronMeteor = true;
            if (boss.isInRecoveryWindow()) sawTouhouRecovery = true;
        }
        assert sawTouhouLaser : "TouhouBoss must transition into LASER animation state during laser volley";
        assert sawPolarity && sawIronMeteor && sawTouhouRecovery
                : "TouhouBoss must trigger Polarity Vortex, Iron Meteor, and Recovery window: Polarity="
                + sawPolarity + ", IronMeteor=" + sawIronMeteor + ", Recovery=" + sawTouhouRecovery;

        // Verify BattleMecha EMP Bomb (F) clears nearby enemy danmaku and grants i-frames after charging via Graze
        while (mecha.getEnergy() < 50) {
            mecha.onGraze();
        }
        gp.world.projectiles().clear();
        for (int k = 0; k < 3; k++) {
            gp.world.projectiles().add(new DanmakuProjectile(
                    gp, mecha.getCenterX() + 80 + k * 20, mecha.getCenterY(), 0.0, 0.5,
                    Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_blue", false, 2));
        }
        assert mecha.canCastEmpBomb() : "Mecha should have >= 50 Graze energy to cast EMP Bomb";
        int energyBeforeEmp = mecha.getEnergy();
        pressKey(gp, KeyEvent.VK_F);
        assert mecha.getEnergy() == energyBeforeEmp - 50 : "EMP Bomb should spend 50 energy";
        assert mecha.invincibleCounter >= 40 : "EMP Bomb must grant escape i-frames";
        assert gp.world.projectiles().stream().noneMatch(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku())
                : "EMP Bomb (F) must clear enemy danmaku within EMP radius";

        // Render TouhouBoss & HUD cleanly
        BufferedImage img = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        boss.draw(g);
        boss.drawBossHud(g);
        g.dispose();
    }

    static void chronosSuperBossAllFiveSkills() {
        GamePanel gp = newPlayingGame();
        gp.gate.maxHp = gp.gate.hp = 5000;
        BattleMecha mecha = new BattleMecha(gp, 320, 240);
        gp.world.defenses().add(mecha);
        mecha.mount(gp.player);

        ChronosOverlordBoss chronos = new ChronosOverlordBoss(gp, 740, 195);
        assert chronos.maxHp >= 1800 : "ChronosOverlordBoss should have high Raid-tier HP";
        for (int p = 1; p <= 2; p++) {
            for (int f = 1; f <= 6; f++) {
                assert gp.assets.getImage("monster/chronos_boss_p" + p + "_walk_" + f).getWidth() == 168;
            }
            for (int f = 1; f <= 4; f++) {
                assert gp.assets.getImage("monster/chronos_boss_p" + p + "_chase_" + f).getWidth() == 168;
            }
            for (int f = 1; f <= 2; f++) {
                assert gp.assets.getImage("monster/chronos_boss_p" + p + "_cast_" + f).getWidth() == 168;
                assert gp.assets.getImage("monster/chronos_boss_p" + p + "_attack_" + f).getWidth() == 168;
                assert gp.assets.getImage("monster/chronos_boss_p" + p + "_parry_" + f).getWidth() == 168;
            }
        }
        gp.waveManager.spawnMinion(chronos);

        // Move into map and trigger Skill 1 (Shield Anchors at <= 80% HP)
        for (int t = 0; t < 95; t++) gp.update();
        assert chronos.hasEnteredMap();
        chronos.takeDamage(chronos.maxHp / 3); // drop below 80%
        for (int t = 0; t < 280 && !chronos.hasActiveShield(); t++) gp.update();
        assert chronos.hasActiveShield() && chronos.getAliveAnchorCount() == 3
                : "Chronos must summon 3 Shield Anchors below 80% HP";

        // Verify shield blocks boss damage until all 3 anchors are destroyed
        int shieldedHp = chronos.hp;
        chronos.takeDamage(50);
        assert chronos.hp == shieldedHp : "Chronos must be invulnerable while Shield Anchors live";
        for (Monster m : gp.waveManager.getMonsters()) {
            if (m instanceof ChronoMinionNode node && node.getNodeKind() == ChronoMinionNode.NodeKind.SHIELD_ANCHOR) {
                node.takeDamage(node.maxHp);
            }
        }
        gp.update();
        assert !chronos.hasActiveShield();
        assert chronos.getActiveBuff() == ChronosOverlordBoss.ChronoBuff.TEMPORAL_ARMOR
                : "Breaking Shield Anchors should trigger TEMPORAL_ARMOR self-buff";
        int unshieldedHp = chronos.hp;
        chronos.takeDamage(40);
        assert chronos.hp < unshieldedHp && chronos.hp > unshieldedHp - 40
                : "TEMPORAL_ARMOR must mitigate incoming damage";

        // Verify Boss Reactive Evade against heavy PLAYER_SIDE projectile while in IDLE_DRIFT
        gp.world.projectiles().clear();
        gp.world.projectiles().add(new DanmakuProjectile(
                gp, chronos.getCenterX() - 90, chronos.getCenterY(), 0.0, 10.0,
                Projectile.Team.PLAYER_SIDE, "projectile/mecha_cannon_", true, 14)
                .setPiercing(true));
        for (int t = 0; t < 10 && !chronos.isEvading(); t++) gp.update();
        assert chronos.isEvading() : "Chronos should reactively evade incoming heavy projectile";
        int evadeHp = chronos.hp;
        chronos.takeDamage(50);
        assert chronos.hp == evadeHp : "Chronos must take 0 damage while evading";

        // Run simulation long enough to exercise both Stances (Melee + Parry + Ranged) and all skills
        boolean sawPylon = false;
        boolean sawMeteor = false;
        boolean sawWarp = false;
        boolean sawRift = false;
        boolean sawDanmaku = false;
        boolean sawCleave = false;
        boolean sawSlam = false;
        boolean sawParry = false;
        boolean testedParryCounter = false;
        boolean sawMeleeStance = false;
        boolean sawRangedStance = false;
        boolean sawWalkAnim = false;
        boolean sawChaseAnim = false;
        boolean sawCastAnim = false;
        boolean sawAttackAnim = false;
        boolean sawParryAnim = false;
        boolean sawChronosRecovery = false;
        for (int t = 0; t < 1800; t++) {
            gp.update();
            if (chronos.getAnimState() == ChronosOverlordBoss.AnimState.WALK) sawWalkAnim = true;
            if (chronos.getAnimState() == ChronosOverlordBoss.AnimState.CHASE) sawChaseAnim = true;
            if (chronos.getAnimState() == ChronosOverlordBoss.AnimState.CAST) sawCastAnim = true;
            if (chronos.getAnimState() == ChronosOverlordBoss.AnimState.ATTACK) sawAttackAnim = true;
            if (chronos.getAnimState() == ChronosOverlordBoss.AnimState.PARRY) sawParryAnim = true;
            if (chronos.isInRecoveryWindow()) sawChronosRecovery = true;
            if (chronos.getCombatStance() == ChronosOverlordBoss.CombatStance.MELEE_VANGUARD) sawMeleeStance = true;
            if (chronos.getCombatStance() == ChronosOverlordBoss.CombatStance.RANGED_ARTILLERY) sawRangedStance = true;
            if (chronos.getSkillState() == ChronosOverlordBoss.SkillState.CHASE_CHRONO_CLEAVE) sawCleave = true;
            if (chronos.getSkillState() == ChronosOverlordBoss.SkillState.TEMPORAL_SHOCKWAVE_SLAM) sawSlam = true;
            if (chronos.isParrying()) {
                sawParry = true;
                if (!testedParryCounter) {
                    testedParryCounter = true;
                    gp.world.projectiles().clear();
                    int parryHp = chronos.hp;
                    chronos.takeDamage(30);
                    assert chronos.hp == parryHp : "Parrying Boss must block incoming damage";
                    assert gp.world.projectiles().stream().anyMatch(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku())
                            : "Parry counter must launch enemy danmaku fan";
                }
            }
            if (gp.world.projectiles().stream().anyMatch(p -> p instanceof DanmakuProjectile dp && dp.isEnemyDanmaku())) {
                sawDanmaku = true;
            }
            for (Monster m : gp.waveManager.getMonsters()) {
                if (m instanceof ChronoMinionNode node && node.getNodeKind() == ChronoMinionNode.NodeKind.HEALING_PYLON) {
                    sawPylon = true;
                }
            }
            for (ChronoSkillEffect eff : chronos.getActiveEffects()) {
                if (eff.getKind() == ChronoSkillEffect.Kind.METEOR_STRIKE) sawMeteor = true;
                if (eff.getKind() == ChronoSkillEffect.Kind.TIME_WARP_ZONE) sawWarp = true;
                if (eff.getKind() == ChronoSkillEffect.Kind.TELEPORT_RIFT) sawRift = true;
            }
        }
        assert sawMeteor && sawWarp && sawRift && sawPylon && sawDanmaku
                && sawCleave && sawSlam && sawParry && sawMeleeStance && sawRangedStance
                && sawWalkAnim && sawChaseAnim && sawCastAnim && sawAttackAnim && sawParryAnim
                && sawChronosRecovery
                : "Chronos should cycle both stances, all skills, recovery, and all anims: Walk=" + sawWalkAnim
                + ", Chase=" + sawChaseAnim + ", Cast=" + sawCastAnim + ", Attack=" + sawAttackAnim + ", Parry=" + sawParryAnim
                + ", Recovery=" + sawChronosRecovery
                + ", Melee=" + sawMeleeStance + ", Ranged=" + sawRangedStance + ", Cleave=" + sawCleave
                + ", ParrySkill=" + sawParry + ", Slam=" + sawSlam + ", Meteor=" + sawMeteor
                + ", Warp=" + sawWarp + ", Rift=" + sawRift + ", Pylon=" + sawPylon + ", Danmaku=" + sawDanmaku;

        // Verify Chrono Rewind emergency heal below 40% HP
        int lowHp = (int) (chronos.maxHp * 0.35);
        chronos.hp = lowHp;
        for (int t = 0; t < 20; t++) gp.update();
        assert chronos.getActiveBuff() == ChronosOverlordBoss.ChronoBuff.CHRONO_REWIND
                : "Chronos should trigger CHRONO_REWIND self-heal below 40% HP";
        assert chronos.hp > lowHp : "CHRONO_REWIND must regenerate Boss HP";

        BufferedImage img = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        chronos.draw(g);
        chronos.drawBossHud(g);
        g.dispose();
    }

    static void demoHotkeysAndWaveDistribution() {
        GamePanel gp = newPlayingGame();
        int startHp = gp.player.hp;
        pressKey(gp, KeyEvent.VK_F1);
        assert gp.debugMode : "F1 must toggle debugMode on";
        pressKey(gp, KeyEvent.VK_F1);
        assert !gp.debugMode : "Second F1 press must toggle debugMode off";
        pressKey(gp, KeyEvent.VK_H);
        assert gp.player.hp == startHp : "H must no longer damage the player";
        pressKey(gp, KeyEvent.VK_F6);
        assert gp.player.inventory.count(ItemType.BATTLE_MECHA) == 0
                && gp.world.defenses().stream().noneMatch(BattleMecha.class::isInstance)
                : "F6 must no longer inject Battle Mecha into player inventory";

        // F7 summons BattleMecha onto the courtyard without disabling normal spawns
        pressKey(gp, KeyEvent.VK_F7);
        assert gp.world.defenses().stream().anyMatch(BattleMecha.class::isInstance)
                : "F7 must summon BattleMecha onto the courtyard";
        assert !gp.waveManager.isNormalSpawnsDisabled()
                : "F7 alone must not disable normal wave spawns";

        // F8 summons purple boss (TouhouBoss) and stops normal wave monsters from spawning
        pressKey(gp, KeyEvent.VK_F8);
        assert gp.waveManager.getMonsters().stream().anyMatch(TouhouBoss.class::isInstance)
                : "F8 must summon TouhouBoss (purple boss)";
        assert gp.waveManager.isNormalSpawnsDisabled()
                : "F8 must disable normal wave spawning";
        long nonBossBeforeF8Ticks = gp.waveManager.getMonsters().stream()
                .filter(m -> !(m instanceof TouhouBoss))
                .count();
        for (int t = 0; t < 240; t++) {
            gp.waveManager.update();
        }
        long nonBossAfterF8Ticks = gp.waveManager.getMonsters().stream()
                .filter(m -> !(m instanceof TouhouBoss))
                .count();
        assert nonBossAfterF8Ticks == nonBossBeforeF8Ticks
                : "No normal wave monsters may spawn after F8 summons TouhouBoss";
        assert gp.waveManager.getNextWaveRemainingFrames() == 0
                : "Wave countdown must be stopped when normal spawns are disabled";

        // F9 summons yellow boss (ChronosOverlordBoss) and stops normal wave monsters from spawning
        GamePanel gpChronos = newPlayingGame();
        pressKey(gpChronos, KeyEvent.VK_F9);
        assert gpChronos.waveManager.getMonsters().stream().anyMatch(ChronosOverlordBoss.class::isInstance)
                : "F9 must summon ChronosOverlordBoss (yellow boss)";
        assert gpChronos.waveManager.isNormalSpawnsDisabled()
                : "F9 must disable normal wave spawning";
        for (int t = 0; t < 240; t++) {
            gpChronos.waveManager.update();
        }
        assert gpChronos.waveManager.getMonsters().stream()
                .noneMatch(m -> m.getType() != MonsterType.BOSS
                        && !(m instanceof ChronoMinionNode)
                        && m.getType() != MonsterType.DEADLINE_GHOST
                        && !(m instanceof PointFMonster))
                : "No regular wave monsters may spawn after F9 summons ChronosOverlordBoss";

        // Story mode wave boss checks (Wave 10 & 13 TouhouBoss) + weapon-damage boss shield check
        GamePanel storyGame = new GamePanel();
        storyGame.startStoryChapter(StoryCampaign.chapter1());
        assert storyGame.waveManager.isStoryMode();
        ChronosOverlordBoss shieldTestBoss = new ChronosOverlordBoss(gp, 700, 200);
        int maxShieldHp = shieldTestBoss.hp;
        shieldTestBoss.takeDamage(maxShieldHp / 4, item.weapon.Weapons.PISTOL);
        // Trigger shield phase via update after dropping below 80%
        for (int t = 0; t < 180 && !shieldTestBoss.hasActiveShield(); t++) shieldTestBoss.update();
        if (shieldTestBoss.hasActiveShield()) {
            int hpBeforeShieldShot = shieldTestBoss.hp;
            shieldTestBoss.takeDamage(50, item.weapon.Weapons.PISTOL);
            assert shieldTestBoss.hp == hpBeforeShieldShot
                    : "2-arg weapon takeDamage must be blocked by ChronosOverlordBoss active shield";
        }
    }

    static void bossTestArenaQuickCase() {
        GamePanel gp = BossTestArena.prepareArena(BossTestArena.BossPreset.TOUHOU_EX);
        assert gp.gameState == GameState.PLAYING;
        assert gp.waveManager.isSandboxMode();
        assert gp.isBossTestLocked() : "BossTestArena must lock UI transitions and enable immortality";
        BattleMecha arenaMecha = gp.controlledMecha();
        assert arenaMecha != null && arenaMecha.getEnergy() == 100;

        // Immortality checks for Mecha, Player, and Gate
        arenaMecha.takeDamage(999);
        assert arenaMecha.alive && arenaMecha.hp == arenaMecha.maxHp : "Mecha must be immortal in BossTestArena";
        gp.gate.takeDamage(999);
        assert gp.gate.alive && gp.gate.hp == gp.gate.maxHp : "Gate must be immortal in BossTestArena";

        // UI isolation checks: cannot open Pause, Title, Story, Inventory, or Workshop
        pressKey(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING : "ESC must not open Pause screen in BossTestArena";
        gp.openTitleScreen();
        gp.startStoryIntro();
        gp.startGameplay();
        gp.finishStoryEpilogue();
        assert gp.gameState == GameState.PLAYING : "BossTestArena must block external UI state transitions";

        pressKey(gp, KeyEvent.VK_E); // dismount Mecha
        gp.player.takeDamage(999);
        assert gp.player.alive && gp.player.hp == gp.player.maxHp : "Player must be immortal on foot in BossTestArena";
        gp.player.x = 600;
        gp.player.y = 260;
        pressKey(gp, KeyEvent.VK_E);
        assert !gp.items.isInventoryOpen() : "Inventory must not open in BossTestArena";
        gp.player.x = 120;
        gp.player.y = 260;
        gp.keyH.leftPressed = true;
        gp.update();
        gp.keyH.leftPressed = false;
        assert gp.gameState == GameState.PLAYING && gp.isInCourtyard()
                : "Player must not exit into Workshop from BossTestArena";

        for (var method : BossTestArena.class.getDeclaredMethods()) {
            if (java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
                assert method.getName().equals("main")
                        : "Only main should be public on BossTestArena, found " + method.getName();
            }
        }

        for (BossTestArena.BossPreset preset : BossTestArena.BossPreset.values()) {
            Monster boss = BossTestArena.spawnPreset(gp, preset);
            assert boss != null && gp.waveManager.getMonsters().contains(boss)
                    : "Preset " + preset + " should spawn boss cleanly";
            for (int t = 0; t < 30; t++) gp.update();
        }

        BossTestArena.clearArena(gp);
        for (int t = 0; t < 120; t++) gp.update();
        assert gp.waveManager.getMonsters().isEmpty()
                : "Sandbox mode must not spawn stray regular wave monsters";
    }

    static void rebalancedCraftingRecipes() {
        var recipes = RecipeBook.defaults();
        assert recipes.size() == 17 : "Expected 17 crafting recipes (all defenses + equipment)";
        assert recipes.stream().flatMap(recipe -> recipe.getIngredients().keySet().stream())
                .distinct().count() == 8 : "Expected eight crafting ingredients in total";
        for (var r : recipes) {
            assert r.getIngredients().size() <= 2 : "Workshop UI layout fits at most 2 ingredients";
        }
        assert recipes.get(1).getResult() == EquipmentType.HUST_ARMOR
                && recipes.get(1).getIngredients().equals(java.util.Map.of(ItemType.PAPER, 2, ItemType.GRADE_A, 2));
        assert recipes.get(5).getItemResult() == ItemType.SANDBAG
                && recipes.get(5).getIngredients().equals(java.util.Map.of(ItemType.CONCRETE, 2, ItemType.PAPER, 1));
        assert recipes.get(6).getItemResult() == ItemType.SPIKE_BARRICADE
                && recipes.get(6).getIngredients().equals(java.util.Map.of(ItemType.CONCRETE, 2, ItemType.RED_PEN, 2));
        assert recipes.get(7).getItemResult() == ItemType.SLOW_TOWER
                && recipes.get(7).getIngredients().equals(java.util.Map.of(ItemType.ENERGY_CAN, 2, ItemType.GRADE_A, 2));
        assert recipes.get(8).getItemResult() == ItemType.AUTOTURRET
                && recipes.get(8).getIngredients().equals(java.util.Map.of(ItemType.CIRCUIT, 2, ItemType.CONCRETE, 2));
        assert recipes.get(12).getResult() == EquipmentType.COMPANION
                && recipes.get(12).getIngredients().equals(java.util.Map.of(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 1));
        assert recipes.get(13).getItemResult() == ItemType.SNIPER_TOWER
                && recipes.get(13).getIngredients().equals(java.util.Map.of(ItemType.RED_PEN, 3, ItemType.GRADE_A, 2));
        assert recipes.get(14).getItemResult() == ItemType.TESLA_TOWER
                && recipes.get(14).getIngredients().equals(java.util.Map.of(ItemType.ENERGY_CAN, 3, ItemType.GRADE_A, 3));
        assert recipes.get(15).getItemResult() == null && recipes.get(15).getResult() == EquipmentType.ARTILLERY
                && recipes.get(15).getIngredients().equals(java.util.Map.of(ItemType.CIRCUIT, 3, ItemType.CONCRETE, 2));
        assert recipes.get(16).getItemResult() == ItemType.BATTLE_MECHA
                && recipes.get(16).getIngredients().equals(java.util.Map.of(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 3));

        GamePanel gp = newPlayingGame();
        gp.gameState = GameState.WORKSHOP;
        for (var r : gp.crafting.getRecipes()) {
            gp.player.equipment.clear();
            gp.player.inventory.clear();
            for (var entry : r.getIngredients().entrySet()) {
                assert gp.player.inventory.add(entry.getKey(), entry.getValue());
            }
            assert gp.crafting.craft(r) == CraftingManager.Result.OK
                    : "Should craft rebalanced recipe " + r.getDisplayName();
            assert gp.player.inventory.orderedTypes().stream()
                    .noneMatch(t -> r.getIngredients().containsKey(t) && gp.player.inventory.count(t) > 0)
                    : "Crafting should consume exact ingredients for " + r.getDisplayName();
            assert gp.player.equipment.quickCount(r.outputType()) == 1;
        }
    }

    static void endlessModeBossesAndInfiniteWaves() {
        GamePanel gp = new GamePanel();
        gp.startGameplay();
        gp.tutorial.skip();
        assert gp.gameState == GameState.PLAYING && gp.waveManager.isEndlessMode();

        boolean sawIceBear = false;
        boolean sawBulletHell = false;
        boolean sawCalculus = false;
        boolean sawTouhouNormal = false;
        boolean sawTouhouEx = false;
        boolean sawChronos = false;

        for (int tick = 0; tick < 120000 && gp.waveManager.getWaveNumber() < 16; tick++) {
            gp.waveManager.update();
            for (Monster m : gp.waveManager.getMonsters()) {
                if (m instanceof IceBearBoss) sawIceBear = true;
                if (m instanceof BulletHellBoss) sawBulletHell = true;
                if (m instanceof CalculusBookBoss) sawCalculus = true;
                if (m instanceof TouhouBoss t) {
                    if (t.isFinalWave()) sawTouhouEx = true;
                    else sawTouhouNormal = true;
                }
                if (m instanceof ChronosOverlordBoss) sawChronos = true;
                m.alive = false;
            }
        }
        assert gp.waveManager.getWaveNumber() >= 16 : "Endless mode must continue past wave 15";
        assert !gp.waveManager.isCompleted() : "Endless mode must never mark completed";
        assert sawIceBear && sawBulletHell && sawCalculus && sawTouhouNormal && sawTouhouEx && sawChronos
                : "Endless mode must include all bosses: IceBear=" + sawIceBear
                + ", BulletHell=" + sawBulletHell + ", Calculus=" + sawCalculus
                + ", TouhouNormal=" + sawTouhouNormal + ", TouhouEX=" + sawTouhouEx
                + ", Chronos=" + sawChronos;
    }

    public static void main(String[] args) {
        craftPlaceMountAndControlMecha();
        touhouBossPhasesBulletClearGrazeAndLasers();
        chronosSuperBossAllFiveSkills();
        demoHotkeysAndWaveDistribution();
        bossTestArenaQuickCase();
        rebalancedCraftingRecipes();
        endlessModeBossesAndInfiniteWaves();
        System.out.println("PASS: BattleMecha, TouhouBoss (4-Phase Rhythm), ChronosOverlordBoss (5 Skills), BossTestArena, Endless Mode, and Demo Hotkeys");
    }
}
