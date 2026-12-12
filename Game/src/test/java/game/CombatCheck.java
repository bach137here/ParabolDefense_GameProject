package game;


import view.Viewport;
import entity.Ally;
import entity.defense.ArtilleryTower;
import entity.Projectile;
import entity.defense.Sandbag;
import entity.monster.*;
import item.*;
import item.weapon.Weapons;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.EnumSet;
import java.util.Random;

/** Run with assertions enabled. Exercises keyboard actions through the game loop. */
public class CombatCheck {
    static GamePanel game() {
        var gp = new GamePanel();
        gp.player.setDefaultValue();
        gp.player.x=500; gp.player.y=250;
        return gp;
    }

    static void press(GamePanel gp, int key) {
        var event = new java.awt.event.KeyEvent(gp, java.awt.event.KeyEvent.KEY_PRESSED, 0, 0, key,
                java.awt.event.KeyEvent.CHAR_UNDEFINED);
        gp.keyH.keyPressed(event); gp.update(); gp.keyH.keyReleased(event);
    }

    static void selectQuickbarItem(GamePanel gp, ItemType item) {
        for (int i = 0; i < Equipment.HOTBAR_SLOTS; i++) {
            if (gp.player.equipment.quickItem(i) == item) {
                press(gp, KeyEvent.VK_1 + i);
                return;
            }
        }
        throw new AssertionError("Item not found in hotbar: " + item);
    }

    static void opposingMovementKeysPreferMostRecent() {
        var source = new java.awt.Canvas();
        var keys = new KeyHandler();
        keys.keyPressed(movementKey(source, KeyEvent.KEY_PRESSED, KeyEvent.VK_W));
        keys.keyPressed(movementKey(source, KeyEvent.KEY_PRESSED, KeyEvent.VK_S));
        assert keys.movementY() == 1 : "S should take priority while W and S are both held";
        keys.keyReleased(movementKey(source, KeyEvent.KEY_RELEASED, KeyEvent.VK_S));
        assert keys.movementY() == -1 : "W should resume when the newer S key is released";

        keys.keyPressed(movementKey(source, KeyEvent.KEY_PRESSED, KeyEvent.VK_A));
        keys.keyPressed(movementKey(source, KeyEvent.KEY_PRESSED, KeyEvent.VK_D));
        assert keys.movementX() == 1 : "D should take priority while A and D are both held";
        keys.keyReleased(movementKey(source, KeyEvent.KEY_RELEASED, KeyEvent.VK_D));
        assert keys.movementX() == -1 : "A should resume when the newer D key is released";
    }

    private static KeyEvent movementKey(java.awt.Canvas source, int id, int code) {
        return new KeyEvent(source, id, 0, 0, code, KeyEvent.CHAR_UNDEFINED);
    }

    static void capture(GamePanel gp, File out) throws Exception {
        gp.setSize(Viewport.WIDTH,Viewport.HEIGHT);
        var frame=new BufferedImage(Viewport.WIDTH,Viewport.HEIGHT,BufferedImage.TYPE_INT_RGB);
        var g=frame.createGraphics(); gp.paintComponent(g); g.dispose();
        ImageIO.write(frame,"png",out);
    }

    static void atWeaponBench(GamePanel gp) {
        var bench = BaseStations.weaponBench();
        gp.player.x = bench.x;
        gp.player.y = bench.y + bench.height;
    }

    static void armory(File dir) throws Exception {
        var gp=game();
        var gear=gp.player.equipment;
        assert gear.slot(0)==Weapons.PISTOL && gear.quickItem(1)==ItemType.SANDBAG
                && gear.quickItem(2)==ItemType.AUTOTURRET && gear.quickItem(3)==null;
        for (int i=0;i<100;i++) {
            var ghost=new Monster(gp, MonsterType.DEADLINE_GHOST, 800, 300);
            gp.waveManager.spawnMinion(ghost);ghost.takeDamage(ghost.maxHp);
        }
        gp.update(); gp.gameState=GameState.WORKSHOP;
        atWeaponBench(gp);
        capture(gp,new File(dir,"workshop.png"));
        press(gp,69);assert gp.stations.isOpen();
        press(gp,68);press(gp,69);assert gear.weapon()==Weapons.SABRE && gear.slot(3)==Weapons.SABRE;
        assert gear.masteryRequired(Weapons.PISTOL) == 1 && gear.upgradeCost(Weapons.PISTOL) == 250;
        assert gear.masteryRequired(Weapons.SABRE) == 10 && gear.upgradeCost(Weapons.SABRE) == 350;
        int coins = gp.wallet.coins();
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.CONCRETE,5);
        // Without enough hits, even having CONCRETE and plenty of coins must NOT upgrade Sabre
        press(gp,69);assert gear.level(Weapons.SABRE)==1 && gp.wallet.coins()==coins
                && gp.player.inventory.count(ItemType.CONCRETE)==5;
        // Landing 10 hits + enough coins upgrades Sabre Lv.1 -> Lv.2 and deducts 350 coins
        for(int i=0;i<gear.masteryRequired(Weapons.SABRE);i++) gear.practice(Weapons.SABRE);
        int costLv2 = gear.upgradeCost(Weapons.SABRE);
        press(gp,69);
        assert gear.level(Weapons.SABRE)==2 && gp.wallet.coins()==coins-costLv2
                && gear.mastery(Weapons.SABRE)==0 && gear.masteryRequired(Weapons.SABRE)==20
                && gear.upgradeCost(Weapons.SABRE)==700;
        // Landing 20 hits + enough coins upgrades Sabre Lv.2 -> Lv.3 and deducts 700 coins
        int coinsAfterLv2 = gp.wallet.coins();
        for(int i=0;i<gear.masteryRequired(Weapons.SABRE);i++) gear.practice(Weapons.SABRE);
        int costLv3 = gear.upgradeCost(Weapons.SABRE);
        press(gp,69);
        assert gear.level(Weapons.SABRE)==3 && gp.wallet.coins()==coinsAfterLv2-costLv3
                && gear.level(Weapons.PISTOL)==1 && gp.player.inventory.count(ItemType.CONCRETE)==5;
        // Landing 30 hits with insufficient coins must NOT upgrade Lv.3 -> Lv.4
        for(int i=0;i<gear.masteryRequired(Weapons.SABRE);i++) gear.practice(Weapons.SABRE);
        gp.wallet.spend(gp.wallet.coins());
        press(gp,69);
        assert gear.level(Weapons.SABRE)==3 && gear.mastery(Weapons.SABRE)==30
                : "Upgrading must require coins even when hit mastery is full";
        capture(gp,new File(dir,"armory.png"));
        // Ô nhanh khởi đầu chỉ có Pistol/Bao cát/Súng tự động, nên khi gán Kiếm vào ô 3 thì
        // Súng tự động bị đẩy sang ô trống đầu tiên còn lại (ô 5).
        press(gp,51);assert gear.slot(2)==Weapons.SABRE && gear.quickItem(4)==ItemType.AUTOTURRET;
        press(gp,java.awt.event.KeyEvent.VK_Z);press(gp,49);assert gear.weapon()==Weapons.PISTOL;
        gp.gameState=GameState.PLAYING;capture(gp,new File(dir,"hotbar.png"));
    }

    static void escapePausesAndResumesCurrentMode() {
        var gp = game();
        gp.keyH.upPressed = true;
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PAUSED && !gp.keyH.upPressed;
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING;

        gp.gameState = GameState.WORKSHOP;
        gp.crafting.open();
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.WORKSHOP && !gp.crafting.isOpen();
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PAUSED;
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.WORKSHOP;
    }

    static void pauseMenuReturnsToTitle() {
        var gp = game();
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        press(gp, java.awt.event.KeyEvent.VK_DOWN);
        press(gp, java.awt.event.KeyEvent.VK_DOWN);
        press(gp, java.awt.event.KeyEvent.VK_DOWN);
        press(gp, java.awt.event.KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.TITLE;
    }

    static void armoryVerticalKeysClose() {
        var gp = game();
        gp.gameState = GameState.WORKSHOP;
        atWeaponBench(gp);
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.stations.isOpen();
        press(gp, java.awt.event.KeyEvent.VK_UP);
        assert !gp.stations.isOpen();
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.stations.isOpen();
        press(gp, java.awt.event.KeyEvent.VK_S);
        assert !gp.stations.isOpen();
    }

    static void menuControls() {
        var gp=game();
        int x=gp.player.x, y=gp.player.y;
        press(gp, KeyEvent.VK_B);
        assert gp.items.isInventoryOpen();
        press(gp, KeyEvent.VK_B);
        selectQuickbarItem(gp, ItemType.SANDBAG);
        press(gp,69);
        assert gp.player.x==x && gp.player.y==y;
        assert gp.isPlacingDefense() && !gp.items.isInventoryOpen() && gp.world.defenses().isEmpty();
        gp.cancelDefensePlacement();
        for (var type:new ItemType[]{ItemType.SANDBAG,ItemType.AUTOTURRET}) {
            var defense=type.createDefense(gp,x+35,y);
            gp.world.defenses().add(defense);
            defense.hp=defense.maxHp-4;
            int hp=defense.hp, paper=gp.player.inventory.count(ItemType.PAPER);
            press(gp,82); press(gp,88);
            assert defense.hp==hp && gp.world.defenses().contains(defense);
            assert gp.player.inventory.count(ItemType.PAPER)==paper;
            gp.world.defenses().clear();
        }
        gp.gameState=GameState.WORKSHOP;
        gp.player.x=385; gp.player.y=220;
        gp.player.inventory.clear();gp.player.inventory.add(ItemType.CONCRETE,7);gp.player.inventory.add(ItemType.PAPER,3);
        press(gp,69);assert gp.crafting.isOpen() && !gp.items.isInventoryOpen();
        var frame = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        var graphics = frame.createGraphics(); gp.paintComponent(graphics); graphics.dispose();
        int gate=gp.gate.maxHp; press(gp,69);
        assert gp.gate.maxHp==gate;
        assert gp.player.equipment.quickCount(ItemType.GATE_UPGRADE)==1;
        gp.crafting.close();
        gp.player.x=250; gp.player.y=250;
        selectQuickbarItem(gp, ItemType.GATE_UPGRADE);
        press(gp,69);
        assert gp.gate.maxHp==gate+50;
        press(gp,65);assert !gp.crafting.isOpen();
    }

    static void alliesActIndependentlyAndHelpLightly() {
        var companionGame = game();
        companionGame.player.x = 100;
        companionGame.player.y = 100;
        companionGame.player.equipment.add(EquipmentType.COMPANION);
        companionGame.support.update();
        checkAllyMovementAndSupport(companionGame, companionGame.support.allies().getFirst(), 20);

        var minionGame = game();
        minionGame.player.x = 100;
        minionGame.player.y = 100;
        minionGame.player.equipment.add(EquipmentType.HUST_HEART);
        minionGame.support.update();
        checkAllyMovementAndSupport(minionGame, minionGame.support.allies().getFirst(), 4);

        var game = game();
        var companion = new Ally(game, 3, true);
        int companionX = companion.x, companionY = companion.y;
        game.player.x += 200;
        for (int i = 0; i < 30; i++) companion.update();
        assert companion.x == companionX && companion.y == companionY
                : "Companion should not follow the player when no enemy is present";

        var target = new Specialist(game, Specialist.Role.SAPPER, companion.x + 130, companion.y);
        target.x += (int) Math.round(companion.getCenterX() + 130 - target.getCenterX());
        target.y += (int) Math.round(companion.getCenterY() - target.getCenterY());
        game.waveManager.spawnMinion(target);
        int hp = target.hp;
        for (int i = 0; i < 100; i++) companion.update();
        assert companion.x > companionX : "Companion should move toward enemies independently";
        assert target.hp < hp : "Companion should attack nearby enemies";
    }

    private static void checkAllyMovementAndSupport(GamePanel gp, Ally ally, int expectedHp) {
        if (ally.maxHp != expectedHp) throw new AssertionError("Unexpected ally max HP");
        for (int i = 0; i < 30; i++) ally.update();
        double distance = Math.hypot(ally.getCenterX() - gp.player.getCenterX(),
                ally.getCenterY() - gp.player.getCenterY());
        if (!ally.alive) throw new AssertionError("Allies should remain alive during the check");

        var target = new Specialist(gp, Specialist.Role.SAPPER, ally.x, ally.y);
        target.maxHp = target.hp = 100;
        gp.waveManager.spawnMinion(target);
        int targetHp = target.hp;
        for (int i = 0; i < 100; i++) ally.update();
        if (target.hp >= targetHp || targetHp - target.hp > 6) {
            throw new AssertionError("Allies should deal only occasional, low damage");
        }
        checkEnemyAttacksAlly(gp, ally);
    }

    private static void checkEnemyAttacksAlly(GamePanel gp, Ally ally) {
        int hp = ally.hp;
        var attacker = new Monster(gp, MonsterType.GIAI_TICH_1, ally.x, ally.y);
        attacker.update();
        if (ally.hp >= hp) throw new AssertionError("Enemies should be able to attack allies");

        hp = ally.hp;
        var shot = new Projectile(gp, ally.x, ally.y, 0, 0,
                Projectile.Team.ENEMY_SIDE, "test", false, 0, 1);
        shot.update();
        if (ally.hp >= hp || shot.alive) throw new AssertionError("Enemy projectiles should hit allies");
    }

    static void quickbarItemsUseTheAttackKey() {
        var gp = game();
        selectQuickbarItem(gp, ItemType.SANDBAG);
        assert gp.player.equipment.selectedWeapon() == null;
        press(gp, KeyEvent.VK_SPACE);
        assert gp.isPlacingDefense() : "Space should activate the selected defense item";
        assert gp.world.projectiles().isEmpty() : "A selected defense item must not fire the fallback Pistol";
        press(gp, KeyEvent.VK_SPACE);
        assert gp.world.defenses().size() == 1 : "Space should place the previewed defense";
        assert gp.player.equipment.quickCount(ItemType.SANDBAG) == 0;
    }

    static void droppingItems() {
        for (var map : new GameState[]{GameState.PLAYING, GameState.WORKSHOP}) {
            // Raw materials dropped by player stay in their room, can be re-picked before timeout, and DO expire
            var gp = game();
            gp.gameState = map;
            gp.player.inventory.clear();
            gp.player.inventory.add(ItemType.PAPER, 3);
            var type = gp.player.inventory.orderedTypes().getFirst();
            assert type.isMaterial();
            int count = gp.player.inventory.count(type);
            press(gp, KeyEvent.VK_B);
            press(gp, KeyEvent.VK_Q);
            // Túi đồ thả CẢ CHỒNG (ItemManager.dropAll), nên cả 3 đơn vị rời túi thành 3 vật phẩm rơi.
            assert gp.player.inventory.count(type) == 0;
            assert gp.items.getDroppedItems().size() == count;
            assert gp.items.getDroppedItems().getFirst().expiresOverTime()
                    : "Raw materials must have a despawn timer";
            // Still alive well before timeout, stays isolated to its room, and can be re-picked
            for (int i = 0; i < 400; i++) gp.items.update();
            assert gp.items.getDroppedItems().size() == count;
            press(gp, KeyEvent.VK_B);
            gp.gameState = map == GameState.WORKSHOP ? GameState.PLAYING : GameState.WORKSHOP;
            gp.items.update();
            assert gp.items.getDroppedItems().size() == count;
            gp.gameState = map;
            gp.items.update();
            assert gp.items.getDroppedItems().isEmpty() && gp.player.inventory.count(type) == count;

            // Dropping a raw material and waiting past LIFETIME_FRAMES must make it disappear
            gp.player.inventory.clear();
            gp.player.inventory.add(ItemType.PAPER, 1);
            press(gp, KeyEvent.VK_B);
            press(gp, KeyEvent.VK_Q);
            press(gp, KeyEvent.VK_B);
            assert gp.items.getDroppedItems().size() == 1;
            for (int i = 0; i < item.DroppedItem.LIFETIME_FRAMES + 5; i++) gp.items.update();
            assert gp.items.getDroppedItems().isEmpty()
                    : "Dropped raw material must disappear after LIFETIME_FRAMES";

            // Crafted items dropped from hotbar or bag must NEVER disappear even after 2000+ frames
            gp.player.inventory.clear();
            gp.player.inventory.add(ItemType.AUTOTURRET, 1);
            press(gp, KeyEvent.VK_B);
            press(gp, KeyEvent.VK_Q);
            press(gp, KeyEvent.VK_B);
            assert gp.items.getDroppedItems().size() == 1
                    && !gp.items.getDroppedItems().getFirst().expiresOverTime();
            for (int i = 0; i < 2000; i++) gp.items.update();
            assert gp.items.getDroppedItems().size() == 1
                    : "Crafted items must never disappear over time";
        }
    }

    static void inventoryCloseAndNavigation() {
        var runner = game();
        var keys = runner.keyH;
        for (int code : new int[]{KeyEvent.VK_W, KeyEvent.VK_UP, KeyEvent.VK_RIGHT}) {
            keys.keyPressed(new KeyEvent(runner, KeyEvent.KEY_PRESSED, 0, 0, code, KeyEvent.CHAR_UNDEFINED));
        }
        assert keys.movementX() == 1 && keys.movementY() == -1;
        assert keys.navUpPressed && keys.navRightPressed;
        keys.keyReleased(new KeyEvent(runner, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_W, KeyEvent.CHAR_UNDEFINED));
        assert keys.movementY() == -1;
        keys.clearDirections();
        assert keys.movementX() == 0 && keys.movementY() == 0;
        keys.resetOneShotKeys();
        press(runner, KeyEvent.VK_C);
        assert !runner.player.isDashing();
        press(runner, KeyEvent.VK_SHIFT);
        assert runner.player.isDashing();

        var world = game();
        var tower = ItemType.SLOW_TOWER.createDefense(world, world.player.x + 32, world.player.y);
        world.world.defenses().add(tower);
        tower.hp -= 3;
        world.player.inventory.add(ItemType.PAPER, 1);
        press(world, KeyEvent.VK_E);
        assert tower.hp < tower.maxHp;
        press(world, KeyEvent.VK_E);
        assert tower.hp == tower.maxHp;
        press(world, KeyEvent.VK_E);
        press(world, KeyEvent.VK_ESCAPE);
        assert world.gameState == GameState.PLAYING;
        press(world, KeyEvent.VK_E);
        press(world, KeyEvent.VK_W);
        press(world, KeyEvent.VK_E);
        assert world.world.defenses().contains(tower);
        press(world, KeyEvent.VK_E);
        assert !world.world.defenses().contains(tower);

        var gp = game();
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.BACKPACK, 1);
        press(gp, KeyEvent.VK_B);
        assert gp.items.isInventoryOpen();
        press(gp, KeyEvent.VK_W);
        assert gp.items.isInventoryOpen();
        press(gp, KeyEvent.VK_ESCAPE);
        assert !gp.items.isInventoryOpen() && gp.gameState == GameState.PLAYING
                : "ESC must close inventory without pausing";
        assert gp.player.inventory.count(ItemType.BACKPACK) == 1;
        press(gp, KeyEvent.VK_B);
        assert gp.items.isInventoryOpen();
        press(gp, KeyEvent.VK_B);
        assert !gp.items.isInventoryOpen() && gp.gameState == GameState.PLAYING;
        press(gp, KeyEvent.VK_B);
        press(gp, KeyEvent.VK_E);
        assert gp.player.inventory.capacity() == 8 && !gp.items.isInventoryOpen();
        press(gp, KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PAUSED;

        var arrows = game();
        arrows.player.inventory.clear();
        for (ItemType item : new ItemType[]{ItemType.PAPER, ItemType.CONCRETE, ItemType.ENERGY_CAN,
                ItemType.CIRCUIT}) arrows.player.inventory.add(item, 1);
        arrows.player.inventory.add(ItemType.GRADE_A, 4);
        press(arrows, KeyEvent.VK_B);
        press(arrows, KeyEvent.VK_DOWN);
        press(arrows, KeyEvent.VK_Q);
        assert arrows.player.inventory.count(ItemType.GRADE_A) == 0
                : "Q should remove the entire selected item stack";
        assert arrows.items.getDroppedItems().size() == 4
                : "Q should drop every item in the selected stack";
        assert arrows.player.inventory.count(ItemType.PAPER) == 1
                : "Dropping a stack should leave other item types untouched";
    }

    static void laserPullsAndDamagesNearbyTargets() {
        var game = game();
        game.player.equipment.acquire(Weapons.ELECTRIC);
        game.player.facingX = 1;
        game.player.facingY = 0;
        var first = new Specialist(game, Specialist.Role.SAPPER, game.player.x + 35, game.player.y);
        var nearby = new Specialist(game, Specialist.Role.SAPPER, first.x + 55, first.y);
        var distant = new Specialist(game, Specialist.Role.SAPPER, first.x + 180, first.y);
        int nearbyX = nearby.x;
        game.waveManager.spawnMinion(first);
        game.waveManager.spawnMinion(nearby);
        game.waveManager.spawnMinion(distant);

        game.keyH.attackTapped = true;
        game.player.update();
        var shot = game.world.projectiles().getFirst();
        for (int frame = 0; frame < 10 && shot.alive; frame++) shot.update();

        assert first.hp <= first.maxHp - Weapons.ELECTRIC.damage;
        assert nearby.hp <= nearby.maxHp - Math.max(1, Weapons.ELECTRIC.damage / 2);
        assert nearby.x < nearbyX : "Laser impact pulls close enemies toward its target";
        assert distant.hp == distant.maxHp;
    }

    static void laserProjectileIsLargeAndPierces() {
        var gp = game();
        gp.player.equipment.acquire(Weapons.ELECTRIC);
        gp.player.facingX = 1;
        gp.player.facingY = 0;
        var first = new Specialist(gp, Specialist.Role.SAPPER, gp.player.x + 35, gp.player.y);
        var second = new Specialist(gp, Specialist.Role.SAPPER, gp.player.x + 210, gp.player.y);
        gp.waveManager.spawnMinion(first);
        gp.waveManager.spawnMinion(second);

        gp.keyH.attackTapped = true;
        gp.player.update();
        var laser = gp.world.projectiles().getFirst();
        assert laser.getHitbox().width == 28;
        assert Weapons.ELECTRIC.projectileRenderSize() == 64;
        assert Weapons.ELECTRIC.projectilePiercing();

        for (int frame = 0; frame < 10 && first.hp == first.maxHp; frame++) laser.update();
        assert first.hp == first.maxHp - Weapons.ELECTRIC.damage;
        assert laser.alive : "Laser continues after hitting its first target";
        for (int frame = 0; frame < 40 && second.hp == second.maxHp; frame++) laser.update();
        assert second.hp == second.maxHp - Weapons.ELECTRIC.damage
                : "Laser can hit a second target without repeatedly damaging the first";
    }

    static void firearmUpgradesUnlockNewAttackPatterns() {
        assert Weapons.PISTOL.projectileCount(2) == 1 && Weapons.PISTOL.projectileCount(3) == 3;
        assert Weapons.PISTOL.projectileSpeed(2) > Weapons.PISTOL.projectileSpeed(1);
        assert Weapons.PISTOL.projectileHitboxSize(4) > Weapons.PISTOL.projectileHitboxSize(1);
        assert Weapons.MACHINE.projectileCount(3) == 3;
        assert Weapons.MACHINE.projectileHitboxSize(4) > Weapons.MACHINE.projectileHitboxSize(1);
        assert Weapons.ELECTRIC.projectilePiercing(1) && Weapons.ELECTRIC.projectileCount(3) == 3;
        assert Weapons.ELECTRIC.projectileRenderSize(4) > Weapons.ELECTRIC.projectileRenderSize(1);
    }

    static void rangedWeaponsShootFaster() {
        assert Weapons.PISTOL.cooldown == 7;
        assert Weapons.MACHINE.cooldown == 5;
        assert Weapons.ELECTRIC.cooldown == 30;
        assert Weapons.ELECTRIC.damage == 12 && Weapons.ELECTRIC.projectileSpeed() == 4;
        assert Weapons.SABRE.cooldown == 15 && Weapons.HAMMER.cooldown == 55;
    }

    static void laserShowsReloadProgressBelowPlayerHealth() {
        var gp = game();
        gp.player.equipment.acquire(Weapons.ELECTRIC);
        gp.player.shootCooldown = Weapons.ELECTRIC.cooldown / 2;
        var image = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        gp.player.draw(graphics);
        graphics.dispose();

        int drawY = gp.player.y + Viewport.TILE - 64;
        int reloadBarX = gp.player.x + (Viewport.TILE - 64) / 2 + (64 - 40) / 2;
        int reloadBarY = drawY - 14 + 7;
        assert image.getRGB(reloadBarX, reloadBarY + 1) == new java.awt.Color(91, 225, 255).getRGB()
                : "Laser reload progress should render below the health bar";
    }

    static void shotsFireWithoutCharge() {
        var gp=game();
        BufferedImage idlePose = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        var graphics = idlePose.createGraphics();
        gp.player.draw(graphics);
        graphics.dispose();
        assert (idlePose.getRGB(gp.player.x + Viewport.TILE + 16, gp.player.y + Viewport.TILE / 3) >>> 24) != 0
                : "Pistol should be raised and visible before firing";
        gp.keyH.attackTapped=true;
        gp.keyH.shootPressed=true;
        gp.player.update();
        gp.keyH.attackTapped=false;
        assert gp.world.projectiles().size()==1;
        var shot = gp.world.projectiles().getFirst();
        int handX = gp.player.x + (Viewport.TILE - 64) / 2 + 32
                + (int) Math.round(gp.player.facingX * 18);
        int handY = gp.player.y + Viewport.TILE - 64 + 32
                + (int) Math.round(gp.player.facingY * 18);
        int muzzleX = (int) Math.round(handX + gp.player.facingX * 23);
        int muzzleY = (int) Math.round(handY + gp.player.facingY * 23);
        assert shot.getHitbox().getCenterX() == muzzleX;
        assert shot.getHitbox().getCenterY() == muzzleY;
        assert shot.attackPower==Weapons.PISTOL.damage;
        assert shot.getHitbox().width==16;
        for (int i=0;i<2*gp.FPS;i++) gp.player.update();
        assert gp.world.projectiles().size()==1 : "Holding fire must not charge or enlarge a pistol bullet";
    }

    static void shieldAndMelee() {
        var gp = game();
        var shield = new Specialist(gp, Specialist.Role.SHIELD, 560, 250);
        gp.waveManager.spawnMinion(shield);
        var bullet = new Projectile(gp, 530, 250, 1, 0);
        int hp = gp.player.hp;
        for (int i = 0; i < 40 && bullet.alive; i++) bullet.update();
        assert gp.player.hp < hp && shield.hp == shield.maxHp;
        assert gp.world.projectiles().isEmpty();
        hp = gp.player.hp;
        for (int i = 0; i < 180; i++) shield.update();
        assert gp.player.hp == hp;

        // Reflected shot damage must be 50% of original damage (min 1 when original > 0, 0 stays 0)
        var gp2 = game();
        var shield2 = new Specialist(gp2, Specialist.Role.SHIELD, 560, 250);
        gp2.waveManager.spawnMinion(shield2);
        var strongShot = new Projectile(gp2, 530, 250, 1, 0,
                Projectile.Team.PLAYER_SIDE, "projectile/electric_bullet_", true, 8, 12);
        int hpBefore = gp2.player.hp;
        for (int i = 0; i < 40 && strongShot.alive; i++) strongShot.update();
        assert gp2.player.hp == hpBefore - 6
                : "Reflected 12-dmg shot must deal 50% (6 dmg), got " + (hpBefore - gp2.player.hp);
        var zeroShot = new Projectile(gp2, 530, 250, 1, 0,
                Projectile.Team.PLAYER_SIDE, "projectile/ice_shot_", true, 8, 0);
        for (int i = 0; i < 40 && zeroShot.alive; i++) zeroShot.update();
        assert zeroShot.attackPower == 0 : "Reflected 0-dmg shot must remain 0 dmg";
    }

    static void sabreDashesAndDamagesAlongItsPath() {
        var gp = game();
        var target = new Monster(gp, MonsterType.BTL, 545, 250);
        gp.waveManager.spawnMinion(target);
        gp.player.equipment.acquire(Weapons.SABRE);
        gp.player.facingX = 1;
        gp.player.facingY = 0;
        int startX = gp.player.x;
        int targetHp = target.hp;

        gp.keyH.attackTapped = true;
        gp.player.update();
        gp.keyH.attackTapped = false;
        assert target.hp == targetHp : "Sabre attacks by dashing, not a stationary swing";
        for (int i = 0; i < 4; i++) gp.player.update();

        assert gp.player.x >= startX + 40 : "Sabre should lunge in the facing direction";
        assert target.hp == targetHp - Weapons.SABRE.damage : "Dash damages enemies crossed along its path";
    }

    static void sniperTowerCraftingAndBalance() {
        var gp = game();
        gp.gameState = GameState.WORKSHOP;
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.RED_PEN, 4);
        gp.player.inventory.add(ItemType.GRADE_A, 3);
        var recipe = gp.crafting.getRecipes().stream()
                .filter(r -> r.getItemResult() == ItemType.SNIPER_TOWER).findFirst().orElseThrow();
        var result = gp.crafting.craft(recipe);
        if (result != CraftingManager.Result.OK
                || gp.player.equipment.quickCount(ItemType.SNIPER_TOWER) != 1) {
            throw new AssertionError("Sniper Tower recipe should add one tower to the hotbar");
        }
        var tower = new entity.defense.SniperTower(gp, 0, 0);
        if (tower.attackPower != 7 || tower.getRange() != 450) {
            throw new AssertionError("Sniper Tower base damage and range should be reduced");
        }
    }

    static void craftedWorkshopGear() {
        var gp = game();
        gp.gameState = GameState.WORKSHOP;
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.CIRCUIT, 5);
        gp.player.inventory.add(ItemType.PAPER, 5);
        gp.player.inventory.add(ItemType.CONCRETE, 5);
        gp.player.inventory.add(ItemType.RED_PEN, 6);
        gp.player.inventory.add(ItemType.ENERGY_CAN, 2);
        gp.player.inventory.add(ItemType.GRADE_A, 3);
        for (var recipe : gp.crafting.getRecipes()) {
            if (recipe.getResult() == EquipmentType.BACKPACK
                    || recipe.getItemResult() == ItemType.SANDBAG
                    || recipe.getItemResult() == ItemType.AUTOTURRET
                    || recipe.getItemResult() == ItemType.BOMB) {
                assert gp.crafting.craft(recipe) == CraftingManager.Result.OK;
            }
        }
        assert gp.player.inventory.capacity() == Inventory.SLOTS;
        assert gp.player.equipment.quickCount(ItemType.BACKPACK) == 1;
        gp.gameState = GameState.PLAYING;
        selectQuickbarItem(gp, ItemType.BACKPACK);
        press(gp, KeyEvent.VK_E);
        assert gp.player.inventory.capacity() == Inventory.SLOTS + 2;
        assert gp.player.equipment.count(EquipmentType.BACKPACK) == 1;
        gp.gameState = GameState.WORKSHOP;
        var sniperRecipe = gp.crafting.getRecipes().stream()
                .filter(r -> r.getItemResult() == ItemType.SNIPER_TOWER).findFirst().orElseThrow();
        assert gp.crafting.craft(sniperRecipe) == CraftingManager.Result.OK;
        assert gp.player.equipment.quickCount(ItemType.SANDBAG) == 2;
        assert gp.player.equipment.quickCount(ItemType.AUTOTURRET) == 2;
        assert gp.player.equipment.quickCount(ItemType.BOMB) == 1;
        // Player.setDefaultValue() chỉ seed SANDBAG + AUTOTURRET, nên một công thức = một công trình trên ô nhanh.
        assert gp.player.equipment.quickCount(ItemType.SNIPER_TOWER) == 1;
        assert gp.crafting.getRecipes().size() == 17 : "All 17 workshop recipes are available";
        var sniper = new entity.defense.SniperTower(gp, 0, 0);
        assert sniper.attackPower == 7 && sniper.getRange() == 450 : "Sniper Tower should have reduced base power";
    }

    static void lootAndCraftingCostsAreReduced() {
        Random random = new Random(7);
        var commonCounts = new java.util.EnumMap<ItemType, Integer>(ItemType.class);
        var commonMaterials = java.util.List.of(ItemType.PAPER, ItemType.CONCRETE, ItemType.CIRCUIT,
                ItemType.ENERGY_CAN, ItemType.RED_PEN, ItemType.GRADE_A);
        for (ItemType m : commonMaterials) commonCounts.put(m, 0);
        int heartDrops = 0, bossCores = 0;
        var seenAllDrops = EnumSet.noneOf(ItemType.class);
        for (int i = 0; i < 2000; i++) {
            var ghost = LootTable.GHOST.roll(random);
            var pointF = LootTable.POINT_F.roll(random);
            var specialist = LootTable.SPECIALIST.roll(random);
            var boss = LootTable.BOSS.roll(random);
            assert ghost.size() <= 1 && pointF.size() <= 1 && specialist.size() <= 1 && boss.size() == 1
                    : "Every monster must drop at most 1 material";
            seenAllDrops.addAll(ghost);
            seenAllDrops.addAll(pointF);
            seenAllDrops.addAll(specialist);
            seenAllDrops.addAll(boss);
            assert !ghost.contains(ItemType.BOSS_CORE) && !pointF.contains(ItemType.BOSS_CORE)
                    && !specialist.contains(ItemType.BOSS_CORE)
                    : "BOSS_CORE must only drop from bosses";
            assert boss.getFirst() == ItemType.BOSS_CORE : "Boss must always drop 1 BOSS_CORE";
            bossCores++;
            for (var drop : java.util.List.of(ghost, pointF, specialist)) {
                if (drop.isEmpty()) continue;
                ItemType item = drop.getFirst();
                if (commonCounts.containsKey(item)) commonCounts.merge(item, 1, Integer::sum);
                if (item == ItemType.CALCULUS_HEART) heartDrops++;
            }
        }
        assert seenAllDrops.size() == 8 : "All 8 crafting materials must be droppable across monsters and bosses";
        assert bossCores == 2000;
        assert heartDrops > 160 && heartDrops < 310 : "CALCULUS_HEART drop count out of balanced range: " + heartDrops;
        // Verify exact proportionality to effective demand (RecipeBook * maxCount + upgrade/repair sinks, excluding BOSS_CORE)
        var effectiveDemand = LootTable.effectiveIngredientDemand();
        assert !effectiveDemand.containsKey(ItemType.BOSS_CORE);
        int totalDemand = effectiveDemand.values().stream().mapToInt(Integer::intValue).sum();
        for (LootTable.Drop drop : LootTable.GHOST.getDrops()) {
            double expected = 0.56 * effectiveDemand.get(drop.type()) / totalDemand;
            assert Math.abs(drop.chance() - expected) < 1e-9
                    : "Drop rate for " + drop.type() + " must match effective demand";
        }
        assert commonCounts.get(ItemType.CONCRETE) > commonCounts.get(ItemType.ENERGY_CAN)
                && commonCounts.get(ItemType.PAPER) > commonCounts.get(ItemType.ENERGY_CAN)
                : "High-consumption CONCRETE and PAPER must drop more often than ENERGY_CAN";
        for (ItemType m : commonMaterials) {
            int count = commonCounts.get(m);
            assert count > 240 && count < 850 : "Common material " + m + " drop count out of range: " + count;
        }
        // Live shuffle-bag: mỗi lần nạp lại túi đều có đủ 7 nguyên liệu, nên trong 2 vòng túi
        // (2 x SHUFFLE_BAG 30 ô) phải thấy đủ 7 — dùng Random có seed để kết quả tái lập được.
        var bagSeen = EnumSet.noneOf(ItemType.class);
        int collected = 0;
        int draws = 0;
        var bag = new Random(20251212L);
        for (int tries = 0; tries < 3000 && collected < 60; tries++) {
            var res = LootTable.GHOST.rollBag(bag);
            draws++;
            if (!res.isEmpty()) {
                assert res.getFirst() != ItemType.BOSS_CORE;
                bagSeen.add(res.getFirst());
                collected++;
            }
        }
        assert bagSeen.size() == 7
                : "Shuffle-bag must yield all 7 normal materials within two bag cycles, saw " + bagSeen
                        + " after " + collected + " drops/" + draws + " draws";

        var recipes = RecipeBook.defaults();
        assert recipes.size() == 17;
        assert recipes.stream().filter(r -> r.getIngredients().containsKey(ItemType.BOSS_CORE))
                .map(Recipe::outputType).collect(java.util.stream.Collectors.toSet())
                .equals(EnumSet.of(ItemType.COMPANION, ItemType.BATTLE_MECHA))
                : "BOSS_CORE must only be used for Companion and Battle Mecha";
        assert recipes.stream().filter(r -> r.getIngredients().containsKey(ItemType.CALCULUS_HEART))
                .map(Recipe::outputType).collect(java.util.stream.Collectors.toSet())
                .equals(EnumSet.of(ItemType.HUST_HEART, ItemType.COMPANION, ItemType.BATTLE_MECHA))
                : "CALCULUS_HEART must only be used for HUST Heart, Companion and Battle Mecha";
        // Bảng cân bằng hiện hành của RecipeBook.defaults() — thứ tự và nguyên liệu phải khớp đúng.
        assert recipes.get(0).getResult() == EquipmentType.GATE_UPGRADE
                && recipes.get(0).getIngredients().equals(java.util.Map.of(ItemType.CONCRETE, 2, ItemType.PAPER, 2));
        assert recipes.get(1).getResult() == EquipmentType.HUST_ARMOR
                && recipes.get(1).getIngredients().equals(java.util.Map.of(ItemType.PAPER, 2, ItemType.GRADE_A, 2));
        assert recipes.get(2).getResult() == EquipmentType.AUTO_CARD
                && recipes.get(2).getIngredients().equals(java.util.Map.of(ItemType.CIRCUIT, 2, ItemType.RED_PEN, 2));
        assert recipes.get(3).getItemResult() == ItemType.MEDICAL_KIT
                && recipes.get(3).getIngredients().equals(java.util.Map.of(ItemType.ENERGY_CAN, 1, ItemType.RED_PEN, 1));
        assert recipes.get(4).getResult() == EquipmentType.BACKPACK
                && recipes.get(4).getIngredients().equals(java.util.Map.of(ItemType.PAPER, 2, ItemType.RED_PEN, 2));
        assert recipes.get(5).getItemResult() == ItemType.SANDBAG
                && recipes.get(5).getIngredients().equals(java.util.Map.of(ItemType.CONCRETE, 2, ItemType.PAPER, 1));
        assert recipes.get(6).getItemResult() == ItemType.SPIKE_BARRICADE
                && recipes.get(6).getIngredients().equals(java.util.Map.of(ItemType.CONCRETE, 2, ItemType.RED_PEN, 2));
        assert recipes.get(7).getItemResult() == ItemType.SLOW_TOWER
                && recipes.get(7).getIngredients().equals(java.util.Map.of(ItemType.ENERGY_CAN, 2, ItemType.GRADE_A, 2));
        assert recipes.get(8).getItemResult() == ItemType.AUTOTURRET
                && recipes.get(8).getIngredients().equals(java.util.Map.of(ItemType.CIRCUIT, 2, ItemType.CONCRETE, 2));
        assert recipes.get(9).getItemResult() == ItemType.BOMB
                && recipes.get(9).getIngredients().equals(java.util.Map.of(ItemType.ENERGY_CAN, 1, ItemType.CIRCUIT, 1));
        assert recipes.get(10).getResult() == EquipmentType.HUST_HEART
                && recipes.get(10).getIngredients().equals(java.util.Map.of(ItemType.CALCULUS_HEART, 2, ItemType.ENERGY_CAN, 2));
        assert recipes.get(11).getResult() == EquipmentType.SPELLBOOK
                && recipes.get(11).getIngredients().equals(java.util.Map.of(ItemType.PAPER, 3, ItemType.GRADE_A, 2));
        assert recipes.get(12).getResult() == EquipmentType.COMPANION
                && recipes.get(12).getIngredients().equals(java.util.Map.of(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 1));
        assert recipes.get(13).getItemResult() == ItemType.SNIPER_TOWER
                && recipes.get(13).getIngredients().equals(java.util.Map.of(ItemType.RED_PEN, 3, ItemType.GRADE_A, 2));
        assert recipes.get(14).getItemResult() == ItemType.TESLA_TOWER
                && recipes.get(14).getIngredients().equals(java.util.Map.of(ItemType.ENERGY_CAN, 3, ItemType.GRADE_A, 3));
        assert recipes.get(15).getResult() == EquipmentType.ARTILLERY
                && recipes.get(15).getIngredients().equals(java.util.Map.of(ItemType.CIRCUIT, 3, ItemType.CONCRETE, 2));
        assert recipes.get(16).getItemResult() == ItemType.BATTLE_MECHA
                && recipes.get(16).getIngredients().equals(java.util.Map.of(ItemType.BOSS_CORE, 1, ItemType.CALCULUS_HEART, 3));
    }

    static void buyAndEatBunBo() {
        var gp = game();
        while (gp.wallet.coins() < BaseStations.BUN_BO_PRICE * 3) {
            var ghost = new Monster(gp, MonsterType.DEADLINE_GHOST, 900, 300);
            gp.waveManager.spawnMinion(ghost);
            ghost.takeDamage(ghost.maxHp);
            gp.waveManager.update();
        }
        int coinsBeforePurchase = gp.wallet.coins();
        gp.gameState = GameState.WORKSHOP;
        gp.player.x = BaseStations.foodCounter().x;
        gp.player.y = BaseStations.foodCounter().y - 48;
        gp.player.hp = 8;

        // Mua bat 1 -> chiem o trong dau tien (slot 3: 0=Pistol, 1=Bao cat, 2=Sung tu dong)
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.wallet.coins() == coinsBeforePurchase - BaseStations.BUN_BO_PRICE
                && gp.stations.mealsAvailable() == 1;
        assert gp.player.equipment.quickItem(3) == ItemType.BUN_BO
                && gp.player.equipment.quickItemCount(3) == 1;

        // Mua bat 2 -> khong cong don, chiem o rieng tiep theo (slot 4)
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.wallet.coins() == coinsBeforePurchase - BaseStations.BUN_BO_PRICE * 2
                && gp.stations.mealsAvailable() == 2;
        assert gp.player.equipment.quickItem(3) == ItemType.BUN_BO
                && gp.player.equipment.quickItem(4) == ItemType.BUN_BO
                && gp.player.equipment.quickItemCount(3) == 1
                && gp.player.equipment.quickItemCount(4) == 1;

        // Lap not o trong cuoi cung: khi ca 6 o da day -> khong tru xu va khong them bun bo
        assert gp.player.equipment.addQuickItem(ItemType.TESLA_TOWER, 1)
                : "ô thứ 6 phải còn trống trước khi kiểm tra thanh đồ đầy";
        int coinsWhenFull = gp.wallet.coins();
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.wallet.coins() == coinsWhenFull && gp.stations.mealsAvailable() == 2
                : "Full hotbar must reject buying another non-stackable bun bo";

        // Mang ra san chon o bun bo (index 3), nha SPACE giua chung khong mat bat
        gp.gameState = GameState.PLAYING;
        gp.player.equipment.select(3);
        gp.keyH.shootPressed = true;
        for (int i = 0; i < gp.FPS / 2; i++) gp.update();
        gp.keyH.shootPressed = false;
        gp.update();
        assert gp.player.hp == 8 && gp.stations.mealsAvailable() == 2
                : "Releasing Space early cancels eating without losing the bowl";

        // Giu SPACE du 1 giay de an o ngoai san -> hoi 50% mau toi da (10 HP o muc 20 maxHp), chi xoa o dang chon
        gp.keyH.shootPressed = true;
        for (int i = 0; i < gp.FPS; i++) gp.update();
        gp.keyH.shootPressed = false;
        assert gp.player.hp == 18 : "One purchased bun bo heals 50% max HP (10 HP at 20 maxHp)";
        assert gp.stations.mealsAvailable() == 1 && gp.player.equipment.quickItem(3) == null
                && gp.player.equipment.quickItem(4) == ItemType.BUN_BO;
        assert gp.world.projectiles().isEmpty() : "Eating consumes Space instead of firing";

        // Trang bi 1 Ao giap Bach Khoa (+6 maxHp -> 26) -> bun bo hoi 50% cua 26 = 13 HP
        gp.player.applyArmorUpgrade();
        gp.player.equipment.add(EquipmentType.HUST_ARMOR);
        assert gp.player.maxHp == 26 && gp.stations.bunBoHealAmount() == 13;
        gp.player.hp = 10;
        gp.player.equipment.select(4);
        gp.keyH.shootPressed = true;
        for (int i = 0; i < gp.FPS; i++) gp.update();
        gp.keyH.shootPressed = false;
        assert gp.player.hp == 23 && gp.stations.mealsAvailable() == 0
                : "Bun bo must scale with max HP (50% of 26 = 13 HP -> 23)";

        // Bo hoi suc: che tao duoc nhieu lan, dung lap tuc hoi 100% mau (khong ton neu dang day mau)
        gp.gameState = GameState.WORKSHOP;
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.ENERGY_CAN, 4);
        gp.player.inventory.add(ItemType.RED_PEN, 4);
        var medRecipe = gp.crafting.getRecipes().stream()
                .filter(r -> r.getItemResult() == ItemType.MEDICAL_KIT).findFirst().orElseThrow();
        assert gp.crafting.craft(medRecipe) == CraftingManager.Result.OK;
        assert gp.crafting.craft(medRecipe) == CraftingManager.Result.OK;
        assert gp.player.equipment.quickCount(ItemType.MEDICAL_KIT) == 2;

        gp.gameState = GameState.PLAYING;
        selectQuickbarItem(gp, ItemType.MEDICAL_KIT);
        gp.player.hp = gp.player.maxHp;
        press(gp, KeyEvent.VK_SPACE);
        assert gp.player.equipment.quickCount(ItemType.MEDICAL_KIT) == 2
                : "Full-HP player must not waste a medical kit";

        gp.player.hp = 4;
        press(gp, KeyEvent.VK_SPACE);
        assert gp.player.hp == 26 && gp.player.equipment.quickCount(ItemType.MEDICAL_KIT) == 1
                : "Medical kit must heal 100% max HP instantly on Space";

        gp.player.hp = 5;
        press(gp, KeyEvent.VK_E);
        assert gp.player.hp == 26 && gp.player.equipment.quickCount(ItemType.MEDICAL_KIT) == 0
                : "Medical kit must also heal 100% max HP instantly on E";
    }

    static void machineGunMustBePlanted() {
        var gp = game();
        for (int i = 0; i < 100; i++) {
            var ghost = new Monster(gp, MonsterType.DEADLINE_GHOST, 800, 300);
            gp.waveManager.spawnMinion(ghost);
            ghost.takeDamage(ghost.maxHp);
        }
        gp.gameState = GameState.WORKSHOP;
        atWeaponBench(gp);
        press(gp, java.awt.event.KeyEvent.VK_E);
        for (int i = 0; i < 3; i++) press(gp, java.awt.event.KeyEvent.VK_D);
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert Weapons.CATALOG.contains(Weapons.MACHINE);
        assert gp.player.equipment.level(Weapons.MACHINE) == 1 : "Machine gun is bought from the weapon bench";
        press(gp, java.awt.event.KeyEvent.VK_F2);
        gp.gameState = GameState.PLAYING;
        gp.player.x = 500;
        gp.player.y = 250;
        gp.player.facingX = 1;
        gp.player.facingY = 0;
        gp.keyH.shootPressed = true;
        gp.player.update();
        assert gp.world.projectiles().isEmpty() : "Carried machine gun cannot fire";
        gp.keyH.shootPressed = false;
        int machineSlot = gp.player.equipment.activeSlot();
        press(gp, KeyEvent.VK_SPACE);
        assert gp.isPlacingDefense() && gp.world.defenses().isEmpty() && gp.world.projectiles().isEmpty()
                : "First Space press should enter machine gun placement preview";
        press(gp, KeyEvent.VK_X);
        assert !gp.isPlacingDefense() && gp.player.equipment.level(Weapons.MACHINE) == 1
                : "X should cancel machine gun placement preview without consuming the gun";
        press(gp, KeyEvent.VK_SPACE);
        assert gp.isPlacingDefense();
        press(gp, KeyEvent.VK_1);
        assert !gp.isPlacingDefense() : "Switching weapon slot should cancel machine gun preview";
        press(gp, KeyEvent.VK_1 + machineSlot);
        press(gp, KeyEvent.VK_SPACE);
        assert gp.isPlacingDefense();
        press(gp, KeyEvent.VK_SPACE);
        assert !gp.isPlacingDefense();
        var gun = gp.world.defenses().stream().filter(entity.defense.MachineGunEmplacement.class::isInstance)
                .map(entity.defense.MachineGunEmplacement.class::cast).findFirst().orElseThrow();
        assert gp.player.equipment.level(Weapons.MACHINE) == 1
                && gp.player.equipment.isDeployed(Weapons.MACHINE)
                : "Planting keeps machine gun ownership & level for weapon bench upgrades while freeing hotbar";
        assert gp.player.mannedMachineGun() == gun && gp.controlledMachineGun() == gun
                : "Planting the gun seats the player behind it";
        gp.keyH.upPressed = true;
        gp.keyH.shootPressed = true;
        gp.update();
        assert gp.world.projectiles().size() == 1;
        assert gp.world.projectiles().getFirst().dx > 0.99 && gp.world.projectiles().getFirst().dy < 0
                : "W rotates the gun continuously instead of snapping to cardinal directions";
        gp.keyH.upPressed = false;
        gp.keyH.shootPressed = false;
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.player.mannedMachineGun() == null && gp.controlledMachineGun() == null;
        assert gp.world.defenses().contains(gun) : "Leaving the seat keeps the planted gun";

        // E near planted gun opens the 2-option menu (Mount / Move only — no repair/upgrade/dismantle)
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.player.mannedMachineGun() == null : "First E opens the machine gun menu";
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.player.mannedMachineGun() == gun : "Confirming option 1 mounts the planted gun";
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.player.mannedMachineGun() == null : "E while seated leaves the gun";

        // Option 2 relocates the gun (and cannot repair even when damaged)
        gun.takeDamage(15);
        int damagedHp = gun.hp;
        gp.player.inventory.add(ItemType.PAPER, 3);
        int originX = gun.x, originY = gun.y;
        press(gp, java.awt.event.KeyEvent.VK_E);
        press(gp, java.awt.event.KeyEvent.VK_S); // select Move
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.isPlacingDefense() : "Second option on machine gun menu must start relocation";
        gp.player.y += Viewport.TILE;
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert !gp.isPlacingDefense() && gp.world.defenses().contains(gun)
                && (gun.x != originX || gun.y != originY)
                : "Confirming relocation moves the machine gun to a new tile";
        assert gun.hp == damagedHp : "Relocating machine gun must not repair HP";

        // Cannot buy a 2nd machine gun; upgrading at the weapon bench upgrades the deployed gun in place
        int requiredHits = gp.player.equipment.masteryRequired(Weapons.MACHINE);
        for (int i = 0; i < requiredHits; i++) gp.player.equipment.practice(Weapons.MACHINE);
        gp.gameState = GameState.WORKSHOP;
        atWeaponBench(gp);
        press(gp, java.awt.event.KeyEvent.VK_E); // open Armory (selected is still MACHINE)
        press(gp, java.awt.event.KeyEvent.VK_1); // assigning a deployed machine gun to hotbar must be blocked
        assert !gp.player.equipment.isOnHotbar(Weapons.MACHINE)
                : "Deployed machine gun must not be assignable back onto the hotbar";
        press(gp, java.awt.event.KeyEvent.VK_E); // upgrade MACHINE Lv1 -> Lv2 at weapon bench
        assert gp.player.equipment.level(Weapons.MACHINE) == 2 : "Deployed machine gun upgrades at weapon bench";
        assert gun.getWeaponLevel() == 2 : "Upgrading at weapon bench must sync deployed gun level";
        assert gun.hp == damagedHp : "Upgrading at weapon bench must not repair deployed gun HP";
        int coinsAfterUpgrade = gp.wallet.coins();
        press(gp, java.awt.event.KeyEvent.VK_E); // pressing E again without mastery must NOT buy a 2nd gun
        assert gp.wallet.coins() == coinsAfterUpgrade
                && gp.player.equipment.level(Weapons.MACHINE) == 2
                && gp.world.defenses().stream().filter(entity.defense.MachineGunEmplacement.class::isInstance).count() == 1
                : "Only 1 machine gun may exist at a time";
        press(gp, java.awt.event.KeyEvent.VK_W); // close Armory

        // Destroying the deployed gun resets ownership so it can be re-bought starting at Lv1
        gp.gameState = GameState.PLAYING;
        gun.takeDamage(gun.maxHp);
        gp.update();
        assert !gp.world.defenses().contains(gun) && gp.player.inventory.count(ItemType.MACHINE_GUN) == 0;
        assert gp.player.equipment.level(Weapons.MACHINE) == 0
                && gp.player.equipment.mastery(Weapons.MACHINE) == 0
                : "Destroyed machine gun must reset level and mastery";
        gp.gameState = GameState.WORKSHOP;
        atWeaponBench(gp);
        press(gp, java.awt.event.KeyEvent.VK_E); // open Armory (still on MACHINE)
        press(gp, java.awt.event.KeyEvent.VK_E); // re-buy MACHINE starting at Lv1
        assert gp.player.equipment.level(Weapons.MACHINE) == 1
                && gp.player.equipment.isOnHotbar(Weapons.MACHINE)
                : "After destruction, player can re-buy machine gun starting at Lv1";
    }

    static void mineWaitsForContact() {
        var gp = game();
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.BOMB, 1);
        gp.player.facingX = 1;
        gp.player.facingY = 0;
        var nearby = new Specialist(gp, Specialist.Role.SAPPER, gp.player.x + 126, gp.player.y);
        var distant = new Specialist(gp, Specialist.Role.SAPPER, gp.player.x + 310, gp.player.y);
        gp.waveManager.spawnMinion(nearby);
        gp.waveManager.spawnMinion(distant);

        press(gp, KeyEvent.VK_B);
        assert gp.items.isInventoryOpen();
        press(gp, KeyEvent.VK_ENTER);
        assert !gp.items.isInventoryOpen() && gp.player.inventory.count(ItemType.BOMB) == 0;
        assert gp.world.bombs().size() == 1;
        var bomb = gp.world.bombs().getFirst();
        for (int frame = 0; frame < 180; frame++) bomb.update();
        assert bomb.alive && nearby.hp == nearby.maxHp;
        nearby.x = bomb.x; nearby.y = bomb.y;
        var splash = new Specialist(gp, Specialist.Role.SAPPER, bomb.x + 56, bomb.y);
        gp.waveManager.spawnMinion(splash);
        bomb.update();
        assert splash.hp < splash.maxHp;
        assert nearby.hp < nearby.maxHp : "Bomb damages monsters inside its blast radius";
        assert distant.hp == distant.maxHp : "Bomb does not damage monsters outside its blast radius";
    }

    static void hammerJumpsBeforeAreaDamage() {
        var gp = game();
        gp.player.equipment.acquire(Weapons.HAMMER);
        gp.player.facingX = 1;
        var near = new Specialist(gp, Specialist.Role.SAPPER, gp.player.x + 60, gp.player.y);
        var far = new Specialist(gp, Specialist.Role.SAPPER, gp.player.x + 210, gp.player.y);
        int nearX = near.x;
        gp.waveManager.spawnMinion(near);
        gp.waveManager.spawnMinion(far);
        gp.keyH.shootPressed = true;
        int landingFrame = Weapons.HAMMER.windupFrames(gp.FPS) + 22;
        for (int i = 1; i < landingFrame; i++) gp.player.update();
        assert near.hp == near.maxHp : "Hammer deals no damage while the player is airborne";
        gp.player.update();
        gp.keyH.shootPressed = false;
        assert near.hp < near.maxHp : "Landing damages enemies in an area";
        assert near.x > nearX : "Hammer impact launches nearby enemies away from the player";
        assert far.hp == far.maxHp : "Hammer area has a finite radius";
    }

    static void cornMonsterHoldsItsPositionAndDrawsCart() {
        var gp = game();
        var corn = new Specialist(gp, Specialist.Role.CORN, gp.player.x + 140, gp.player.y);
        for (int i = 0; i < 120; i++) corn.update();
        assert corn.hasEnteredMap();
        int x = corn.x, y = corn.y;
        for (int i = 0; i < 120; i++) corn.update();
        assert corn.x == x && corn.y == y : "Corn should stop advancing once it enters the map";
        var canvas = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        var graphics = canvas.createGraphics();
        corn.draw(graphics);
        graphics.dispose();
    }

    static void specialAttacks() {
        for(var role:new Specialist.Role[]{Specialist.Role.ROCKET,Specialist.Role.CORN,Specialist.Role.MINER}) {
            var gp=game();var m=new Specialist(gp,role,580,250);
            if (role==Specialist.Role.MINER) gp.player.x=850;
            for(int i=0;i<70;i++) m.update();
            if(role==Specialist.Role.MINER) {gp.player.x=m.x;gp.player.y=m.y;}
            int hp=gp.player.hp;
            for(int i=0;i<90;i++) gp.waveManager.update();
            assert gp.player.hp<hp : role;
        }
        var gp=game();
        var pilot=new Specialist(gp,Specialist.Role.PILOT,gp.player.x,gp.player.y);
        int hp=gp.player.hp;
        for(int i=0;i<71;i++) pilot.update();
        assert pilot.airborne() && gp.player.hp==hp;
        pilot.update();assert !pilot.airborne() && gp.player.hp<hp;
        var bag=new Sandbag(gp,650,260);gp.world.defenses().add(bag);
        var sapper=new Specialist(gp,Specialist.Role.SAPPER,610,260);
        for(int i=0;i<120;i++) sapper.update();
        assert bag.hp<bag.maxHp;
        var boss=new IceBearBoss(gp,720,290);gp.waveManager.spawnMinion(boss);
        boss.hp-=20;int old=boss.hp;
        var medic=new Specialist(gp,Specialist.Role.MEDIC,755,290);
        for(int i=0;i<110;i++) medic.update();
        assert boss.hp>old && boss.hp<=boss.maxHp;
    }

    static void yellowCalculusChasesQuicklyNearby() {
        var nearGame = game();
        var near = new Monster(nearGame, MonsterType.GIAI_TICH_2, 380, 250);
        near.update();
        int nearStep = near.x - 380;

        var farGame = game();
        var far = new Monster(farGame, MonsterType.GIAI_TICH_2, 200, 250);
        far.update();
        int farStep = far.x - 200;
        assert nearStep > farStep : "Yellow calculus should accelerate near the player";

        var slowedGame = game();
        var slowed = new Monster(slowedGame, MonsterType.GIAI_TICH_2, 380, 250);
        slowed.applySlow(0.5, 30);
        slowed.update();
        assert slowed.x - 380 < nearStep : "Nearby acceleration must still respect slow effects";
    }

    static void calculusMonstersDrawWeapons() {
        for (var type : new MonsterType[]{MonsterType.GIAI_TICH_2, MonsterType.GIAI_TICH_3}) {
            var gp = game();
            var monster = new Monster(gp, type, 64, 64);
            monster.direction = "right";
            var actual = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
            var graphics = actual.createGraphics();
            monster.draw(graphics);
            graphics.dispose();

            var spriteOnly = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
            graphics = spriteOnly.createGraphics();
            graphics.drawImage(gp.assets.getImage("monster/" + type.getSpritePrefix() + "_right_1"),
                    64, 64, Viewport.TILE, Viewport.TILE, null);
            graphics.dispose();
            int changedPixels = 0;
            for (int y = 64; y < 64 + Viewport.TILE; y++) {
                for (int x = 64; x < 64 + Viewport.TILE; x++) {
                    if (actual.getRGB(x, y) != spriteOnly.getRGB(x, y)) changedPixels++;
                }
            }
            assert changedPixels > 0 : type + " should draw its weapon over the sprite";
        }
    }

    static void bulletHellBossMovesWhileFiring() {
        var gp = game();
        var boss = new BulletHellBoss(gp, 320, 180);
        int startX = boss.x;
        int startY = boss.y;
        for (int frame = 0; frame < 140; frame++) boss.update();
        assert boss.x != startX || boss.y != startY : "Bullet Hell Boss should strafe around its firing position";
        assert !gp.world.projectiles().isEmpty() : "Bullet Hell Boss should keep firing while moving";
    }

    static void bossDefensesAndFinalLeap() {
        var gp = game();
        var boss = new BulletHellBoss(gp, 320, 180);
        gp.waveManager.spawnMinion(boss);
        boss.update();
        boss.update();
        long guards = gp.waveManager.getMonsters().stream()
                .filter(m -> m instanceof Specialist s && s.role() == Specialist.Role.SHIELD).count();
        assert guards == 2 : "Bullet Hell Boss should summon two shield guards on entry";

        boss.takeDamage(boss.maxHp / 2);
        boss.update();
        guards = gp.waveManager.getMonsters().stream()
                .filter(m -> m instanceof Specialist s && s.role() == Specialist.Role.SHIELD).count();
        assert guards == 5 : "Phase two should summon three additional shield guards";
        boolean shieldWindow = false;
        for (int i = 0; i < 500; i++) {
            boss.update();
            shieldWindow |= boss.shieldsShots();
        }
        assert shieldWindow : "Bullet Hell Boss should periodically shield itself";
        var shot = new Projectile(gp, boss.x + 32, boss.y + 32, -1, 0,
                Projectile.Team.PLAYER_SIDE, "test", false, 0, 1);
        int bossHp = boss.hp;
        shot.update();
        assert shot.alive && boss.hp == bossHp : "Boss shield should reflect a shot without damage";

        gp = game();
        var finalBoss = new CalculusBookBoss(gp, 650, 250);
        gp.waveManager.spawnMinion(finalBoss);
        double largestStep = 0;
        for (int i = 0; i < 300; i++) {
            int oldX = finalBoss.x;
            int oldY = finalBoss.y;
            finalBoss.update();
            largestStep = Math.max(largestStep, Math.hypot(finalBoss.x - oldX, finalBoss.y - oldY));
        }
        assert largestStep >= 6 : "Calculus Book Boss should perform a fast long leap";
    }

    static void workshopLayoutKeepsStationsAndParabolExitUsable() {
        var craftingGame = game();
        craftingGame.gameState = GameState.WORKSHOP;
        craftingGame.player.x = 320;
        craftingGame.player.y = 150;
        press(craftingGame, java.awt.event.KeyEvent.VK_E);
        assert craftingGame.crafting.isOpen() : "The relocated crafting bench should still open";

        var exitGame = game();
        exitGame.gameState = GameState.WORKSHOP;
        exitGame.player.x = 929 - exitGame.player.solidArea.x - exitGame.player.solidArea.width;
        exitGame.player.y = 260;
        exitGame.keyH.rightPressed = true;
        exitGame.update();
        assert exitGame.gameState == GameState.PLAYING : "The Parabol gate should return to the courtyard";
    }

    private static void charge(GamePanel gp) {
        for (int i=0;i<Ultimate.REQUIRED;i++) {
            Monster m=new Monster(gp, MonsterType.DEADLINE_GHOST, 620, 265);
            m.takeDamage(m.maxHp);
            m.takeDamage(m.maxHp);
            assert gp.ultimate.charge()==i+1 : "Each kill charges once";
        }
    }

    static void ultimateChargeIsPerWeapon() {
        var gp = game();
        gp.ultimate.onKill(Weapons.PISTOL);
        gp.ultimate.onKill(Weapons.PISTOL);
        gp.ultimate.onKill(Weapons.SABRE);
        assert gp.ultimate.charge(Weapons.PISTOL) == 2;
        assert gp.ultimate.charge(Weapons.SABRE) == 1;
        assert gp.ultimate.charge() == 2;
        gp.player.equipment.acquire(Weapons.SABRE);
        assert gp.ultimate.charge() == 1;
    }

    static void ultimates(File dir) throws Exception {
        var pistol=game();
        press(pistol,java.awt.event.KeyEvent.VK_F);
        assert pistol.world.projectiles().isEmpty();
        charge(pistol);
        press(pistol,java.awt.event.KeyEvent.VK_F);
        assert pistol.world.projectiles().size()==16 && pistol.ultimate.charge()==0;
        for(int i=0;i<20;i++) pistol.update();
        assert pistol.world.projectiles().size()==48 : "Three staggered radial volleys";

        var sword=game();
        sword.player.equipment.acquire(Weapons.SABRE);
        charge(sword);
        press(sword,java.awt.event.KeyEvent.VK_F);
        int hp=sword.player.hp;
        sword.player.takeDamage(9);
        press(sword,java.awt.event.KeyEvent.VK_1);
        assert sword.player.hp==hp && sword.player.equipment.weapon()==Weapons.SABRE;
        for(int i=2;i<20*sword.FPS;i++) sword.ultimate.finishFrame();
        sword.player.takeDamage(3);
        assert sword.player.hp==hp-3 && !sword.player.equipment.selectionLocked();

        var machine=game();
        machine.player.equipment.acquire(Weapons.MACHINE);
        press(machine,KeyEvent.VK_SPACE);
        assert machine.isPlacingDefense();
        press(machine,KeyEvent.VK_SPACE);
        assert machine.controlledMachineGun()!=null;
        charge(machine);
        machine.keyH.shootPressed=true;
        press(machine,java.awt.event.KeyEvent.VK_F);
        assert machine.world.projectiles().size()==5;
        for(int i=1;i<20*machine.FPS;i++) machine.ultimate.finishFrame();
        assert !machine.ultimate.active(Weapons.MACHINE);

        var electric=game();
        electric.player.equipment.acquire(Weapons.ELECTRIC);
        charge(electric);
        press(electric,java.awt.event.KeyEvent.VK_F);
        press(electric,java.awt.event.KeyEvent.VK_SPACE);
        var shot=electric.world.projectiles().getFirst();
        assert shot.getHitbox().width==3*Weapons.ELECTRIC.projectileHitboxSize();
        var a=new Monster(electric, MonsterType.DEADLINE_GHOST, shot.x, shot.y);
        var b=new Monster(electric, MonsterType.DEADLINE_GHOST, shot.x+110, shot.y);
        var c=new Monster(electric, MonsterType.DEADLINE_GHOST, shot.x+230, shot.y);
        electric.waveManager.spawnMinion(a); electric.waveManager.spawnMinion(b); electric.waveManager.spawnMinion(c);
        shot.update();
        assert c.hp<c.maxHp : "Arc chains beyond the original impact";

        var hammer=game();
        hammer.player.equipment.acquire(Weapons.HAMMER);
        var target=new Specialist(hammer,Specialist.Role.SAPPER,hammer.player.x,hammer.player.y);
        target.hp=target.maxHp=150;
        hammer.waveManager.spawnMinion(target);
        charge(hammer);
        press(hammer,java.awt.event.KeyEvent.VK_F);
        int first=target.hp;
        assert first<150 && hammer.support.shakeOffset()!=0;
        for(int i=0;i<35;i++) {
            hammer.ultimate.update(false); hammer.support.update(); hammer.ultimate.finishFrame();
        }
        assert target.hp<first;
        capture(hammer,new File(dir,"quake.png"));
    }

    static void craftedEquipmentWaitsInHotbar() {
        for (EquipmentType type : EquipmentType.values()) {
            var gp = game();
            gp.gameState = GameState.WORKSHOP;
            gp.player.inventory.clear();
            gp.player.equipment.clear();
            var recipe = gp.crafting.getRecipes().stream().filter(r -> r.getResult() == type).findFirst().orElseThrow();
            recipe.getIngredients().forEach((ingredient, count) -> gp.player.inventory.add(ingredient, count));
            int gateHp = gp.gate.maxHp;
            int playerMaxHp = gp.player.maxHp;
            gp.player.hp = Math.max(1, gp.player.maxHp - 8);
            int playerHpBefore = gp.player.hp;
            assert gp.crafting.craft(recipe) == CraftingManager.Result.OK;
            assert gp.player.equipment.count(type) == 0;
            assert gp.player.equipment.quickCount(type.inventoryType()) == 1;
            gp.gameState = GameState.PLAYING;
            selectQuickbarItem(gp, type.inventoryType());
            press(gp, KeyEvent.VK_E);
            if (type == EquipmentType.ARTILLERY) {
                assert gp.isPlacingDefense();
                press(gp, KeyEvent.VK_E);
                assert !gp.isPlacingDefense();
                assert gp.player.equipment.quickCount(type.inventoryType()) == 0;
                assert gp.world.defenses().stream().anyMatch(ArtilleryTower.class::isInstance);
                continue;
            }
            assert gp.player.equipment.quickCount(type.inventoryType()) == 0;
            assert gp.player.equipment.count(type) == 1;
            if (type == EquipmentType.GATE_UPGRADE) assert gp.gate.maxHp == gateHp + 50;
            if (type == EquipmentType.HUST_ARMOR) {
                assert gp.player.maxHp == playerMaxHp + entity.Player.HUST_ARMOR_HP_BONUS
                        && gp.player.hp == playerHpBefore + entity.Player.HUST_ARMOR_HP_BONUS;
            }
        }
    }

    static void craftedArtilleryIsPlaceableAndFragile() {
        var gp = game();
        var recipe = gp.crafting.getRecipes().stream()
                .filter(r -> r.getResult() == EquipmentType.ARTILLERY).findFirst().orElseThrow();
        recipe.getIngredients().forEach((ingredient, count) -> gp.player.inventory.add(ingredient, count));
        gp.gameState = GameState.WORKSHOP;
        if (gp.crafting.craft(recipe) != CraftingManager.Result.OK) {
            throw new AssertionError("Artillery recipe should craft");
        }
        gp.gameState = GameState.PLAYING;
        selectQuickbarItem(gp, ItemType.ARTILLERY);
        press(gp, KeyEvent.VK_E);
        if (!gp.isPlacingDefense()) throw new AssertionError("Artillery should enter placement mode");
        press(gp, KeyEvent.VK_E);
        ArtilleryTower tower = gp.world.defenses().stream().filter(ArtilleryTower.class::isInstance)
                .map(ArtilleryTower.class::cast).findFirst().orElseThrow();
        if (tower.hp != ArtilleryTower.MAX_HP || tower.maxHp > 6) {
            throw new AssertionError("Artillery should start with low HP");
        }

        var target = new Specialist(gp, Specialist.Role.SAPPER,
                (int) tower.getCenterX() + 80, (int) tower.getCenterY());
        target.maxHp = target.hp = 120;
        gp.waveManager.spawnMinion(target);
        for (int i = 0; i <= gp.FPS; i++) {
            tower.update();
            gp.support.update();
        }
        if (target.hp >= 120) throw new AssertionError("Placed artillery should launch an area strike");
        tower.takeDamage(ArtilleryTower.MAX_HP);
        if (tower.alive) throw new AssertionError("Low-health artillery should be easy to destroy");
    }

    static void craftedRelics() throws Exception {
        for (EquipmentType type : new EquipmentType[]{EquipmentType.HUST_HEART,EquipmentType.COMPANION,
                EquipmentType.SPELLBOOK}) {
            var gp=game();
            var recipe=gp.crafting.getRecipes().stream().filter(r -> r.getResult()==type).findFirst().orElseThrow();
            gp.gameState=GameState.WORKSHOP;
            gp.player.inventory.clear();
            assert gp.crafting.craft(recipe)==CraftingManager.Result.MISSING_ITEMS;
            recipe.getIngredients().forEach((ingredient,count) -> {
                gp.player.inventory.add(ingredient,count);
                assert gp.assets.getImage(ingredient.iconName())!=null;
            });
            assert gp.crafting.craft(recipe)==CraftingManager.Result.OK;
            assert gp.player.equipment.count(type)==0;
            assert gp.player.equipment.quickCount(type.inventoryType())==1;
            assert gp.crafting.craft(recipe)==CraftingManager.Result.MAXED;
            assert gp.assets.getImage(recipe.iconName())!=null;
            gp.gameState=GameState.PLAYING;
            selectQuickbarItem(gp, type.inventoryType());
            press(gp,KeyEvent.VK_E);
            assert gp.player.equipment.quickCount(type.inventoryType())==0;
            assert gp.player.equipment.count(type)==1;
            var target=new Specialist(gp,Specialist.Role.SAPPER,gp.player.x+43,gp.player.y);
            target.maxHp=target.hp=200;
            gp.waveManager.spawnMinion(target);
            for(int i=0;i<60;i++) gp.support.update();
            assert target.hp<200;
            if(type==EquipmentType.SPELLBOOK) assert target.isSlowed();
            if(type==EquipmentType.HUST_HEART) assert gp.support.allies().size()==3;
            if(type==EquipmentType.COMPANION) {
                assert gp.support.allies().size()==1;
                gp.player.takeDamage(3);
                assert gp.player.hp==gp.player.maxHp : "Nearby shield blocks one hit";
                gp.player.takeDamage(3);
                assert gp.player.hp==gp.player.maxHp-3;
                gp.player.x+=85;
                int previous=gp.support.allies().getFirst().x;
                target.takeDamage(target.hp);
                for(int i=0;i<45;i++) gp.support.update();
                Ally companion=gp.support.allies().getFirst();
                double companionDistance=Math.hypot(companion.getCenterX()-gp.player.getCenterX(),
                        companion.getCenterY()-gp.player.getCenterY());
                assert companion.x == previous && companionDistance > 35
                        : "Companion should remain independent when the player moves away";
            }
            gp.gameState=GameState.GAME_OVER;
            press(gp,java.awt.event.KeyEvent.VK_ENTER);
            assert gp.support.allies().isEmpty() && gp.ultimate.charge()==0;
            assert gp.player.equipment.count(type)==0;
        }
    }

    static void waves() {
        var gp=game();var seen=EnumSet.noneOf(Specialist.Role.class);
        for(int tick=0;tick<90000 && !gp.waveManager.isCompleted();tick++) {
            gp.waveManager.update();
            for(var m:gp.waveManager.getMonsters()) {
                if(m instanceof Specialist s) seen.add(s.role());
                m.takeDamage(m.maxHp);
            }
        }
        assert gp.waveManager.isCompleted() && seen.size()==Specialist.Role.values().length : seen;
    }
    static void bossesIgnoreGateWaveWarningAndUnifiedDefenseMenu() throws Exception {
        // 1. Non-IceBear bosses ignore ParabolGate while player is on the courtyard map,
        //    attack towers/defenses, and deal 2 damage/hit to ParabolGate while player is in Workshop.
        var gp = game();
        int gateHp = gp.gate.hp;
        var bhBoss = new BulletHellBoss(gp, gp.gate.x + gp.gate.solidArea.x + gp.gate.solidArea.width - 8, 250);
        gp.waveManager.spawnMinion(bhBoss);
        assert !bhBoss.canDamageGate();
        bhBoss.attack();
        assert gp.gate.hp == gateHp : "BulletHellBoss must not damage gate while player is on map";
        for (int i = 0; i < 120; i++) {
            bhBoss.update();
            for (var p : gp.world.projectiles()) p.update();
            gp.world.projectiles().removeIf(p -> !p.alive);
        }
        assert gp.gate.hp == gateHp : "BulletHellBoss ring bullets must not damage gate while player is on map";

        var calcBoss = new CalculusBookBoss(gp, gp.gate.x + gp.gate.solidArea.x + gp.gate.solidArea.width - 8, 250);
        assert !calcBoss.canDamageGate();
        calcBoss.attack();
        assert gp.gate.hp == gateHp : "CalculusBookBoss must not damage gate while player is on map";

        var touhou = new entity.monster.TouhouBoss(gp, 700, 210, false);
        assert !touhou.canDamageGate();
        touhou.attack();
        assert gp.gate.hp == gateHp : "TouhouBoss must not damage gate while player is on map";

        var chronos = new entity.monster.ChronosOverlordBoss(gp, 700, 210);
        assert !chronos.canDamageGate();
        chronos.attack();
        assert gp.gate.hp == gateHp : "ChronosOverlordBoss must not damage gate while player is on map";

        // While player is on map, boss Danmaku attacks towers/defenses
        var towerGp = game();
        var tower = new entity.defense.Autoturret(towerGp, 560, 240);
        towerGp.world.defenses().add(tower);
        int towerHpBefore = tower.hp;
        var touhouShot = new entity.DanmakuProjectile(towerGp, tower.getCenterX() + 30, tower.getCenterY(),
                Math.PI, 4.0, Projectile.Team.ENEMY_SIDE, "projectile/danmaku_orb_red", false, 2)
                .setPassesOverDefenses(false, false)
                .setWorkshopGateDamage(2);
        towerGp.world.projectiles().add(touhouShot);
        for (int i = 0; i < 20 && touhouShot.alive; i++) touhouShot.update();
        assert tower.hp < towerHpBefore : "Non-IceBear boss danmaku must damage towers on the courtyard";

        // While player is in Workshop, non-IceBear bosses attack ParabolGate for exactly 2 damage per hit
        var wsGp = game();
        wsGp.gameState = GameState.WORKSHOP;
        for (Monster boss : new Monster[]{
                new BulletHellBoss(wsGp, 360, 250),
                new CalculusBookBoss(wsGp, 360, 250),
                new entity.monster.TouhouBoss(wsGp, 700, 210, false),
                new entity.monster.ChronosOverlordBoss(wsGp, 700, 210)
        }) {
            assert boss.canDamageGate() : boss.getClass().getSimpleName() + " must attack gate in Workshop";
            int before = wsGp.gate.hp;
            boss.attack();
            assert wsGp.gate.hp == before - 2
                    : boss.getClass().getSimpleName() + " must deal exactly 2 damage per hit to gate in Workshop";
        }
        int gateBeforeShot = wsGp.gate.hp;
        var gateBox = wsGp.gate.getHitbox();
        var wsBullet = new Projectile(wsGp, gateBox.x + gateBox.width + 10, gateBox.y + gateBox.height / 2,
                -1, 0, Projectile.Team.ENEMY_SIDE, "projectile/boss_bullet_", true, 4, 1)
                .setWorkshopGateDamage(2);
        for (int i = 0; i < 20 && wsBullet.alive; i++) wsBullet.update();
        assert wsGp.gate.hp == gateBeforeShot - 2 : "Boss projectile in Workshop must deal 2 damage to gate";

        int gateBeforeDanmaku = wsGp.gate.hp;
        var wsDanmaku = new entity.DanmakuProjectile(wsGp, gateBox.x + gateBox.width + 16, gateBox.y + gateBox.height / 2.0,
                Math.PI, 4.0, Projectile.Team.ENEMY_SIDE, "projectile/danmaku_knife_purple", false, 3)
                .setPassesOverDefenses(false, false)
                .setWorkshopGateDamage(2);
        for (int i = 0; i < 20 && wsDanmaku.alive; i++) wsDanmaku.update();
        assert wsGp.gate.hp == gateBeforeDanmaku - 2 : "Boss Danmaku in Workshop must deal 2 damage to gate";

        // IceBearBoss luôn tấn công Cổng (canDamageGate() == true), mỗi cú cắn 4 sát thương và có hồi chiêu.
        var bearGp = game();
        var bear = new IceBearBoss(bearGp, 200, 250);
        assert bear.canDamageGate() : "IceBearBoss must be able to damage gate like a normal monster";
        int bearGateBefore = bearGp.gate.hp;
        bear.attack();
        assert bearGp.gate.hp == bearGateBefore - 4
                : "IceBearBoss bites the gate for its attack power (4)";
        bearGp.player.x = 0;
        assert bear.canDamageGate() : "IceBearBoss can attack the gate when the player hides behind it";
        bear.attack();
        assert bearGp.gate.hp == bearGateBefore - 4
                : "IceBearBoss must respect its attack cooldown between bites";

        // 2. wave_warning.wav loads cleanly via Java AudioSystem
        var url = SoundEffect.class.getResource("/sounds/wave_warning.wav");
        assert url != null : "wave_warning.wav must exist on classpath";
        try (var stream = javax.sound.sampled.AudioSystem.getAudioInputStream(url)) {
            assert stream.getFrameLength() > 0 : "wave_warning.wav must contain valid audio frames";
        }

        // 3. All 7 defense structures support Repair, Upgrade, Move (preserving level & HP), and Dismantle
        ItemType[] allTowers = {
            ItemType.SANDBAG, ItemType.AUTOTURRET, ItemType.SLOW_TOWER,
            ItemType.TESLA_TOWER, ItemType.SNIPER_TOWER, ItemType.ARTILLERY, ItemType.SPIKE_BARRICADE
        };
        for (ItemType type : allTowers) {
            var world = game();
            world.player.x = 384;
            world.player.y = 240;
            world.player.facingX = 1;
            world.player.facingY = 0;
            var def = type.createDefense(world, world.player.x + 32, world.player.y);
            world.world.defenses().add(def);
            def.hp = Math.max(1, def.maxHp - 3);
            world.player.inventory.clear();
            world.player.inventory.add(ItemType.PAPER, 2);
            world.player.inventory.add(ItemType.CONCRETE, 4);

            // Repair (index 0)
            press(world, KeyEvent.VK_E);
            press(world, KeyEvent.VK_E);
            assert def.hp == def.maxHp : type + " must be repairable";

            // Upgrade (index 1)
            press(world, KeyEvent.VK_E);
            press(world, KeyEvent.VK_S);
            press(world, KeyEvent.VK_E);
            assert def.getLevel() == 2 : type + " must be upgradeable to Lv.2";

            // Move (index 2) -> relocate to new tile preserving Lv.2
            int oldX = def.x, oldY = def.y;
            press(world, KeyEvent.VK_E);
            press(world, KeyEvent.VK_S);
            press(world, KeyEvent.VK_S);
            press(world, KeyEvent.VK_E);
            assert world.isPlacingDefense() && !world.world.defenses().contains(def) : type + " must enter move preview";
            // Cancel with X first to verify safe restoration
            press(world, KeyEvent.VK_X);
            assert !world.isPlacingDefense() && world.world.defenses().contains(def) && def.x == oldX && def.y == oldY
                    : type + " cancel move must restore original tile";
            // Move again and confirm at new tile
            press(world, KeyEvent.VK_E);
            press(world, KeyEvent.VK_S);
            press(world, KeyEvent.VK_S);
            press(world, KeyEvent.VK_E);
            world.player.x = 480;
            world.player.y = 240;
            press(world, KeyEvent.VK_SPACE);
            assert !world.isPlacingDefense() && world.world.defenses().contains(def)
                    && def.getLevel() == 2 && (def.x != oldX || def.y != oldY)
                    : type + " must relocate preserving Lv.2";

            // Dismantle (last option via wrap-up W)
            world.player.x = def.x;
            world.player.y = def.y;
            press(world, KeyEvent.VK_E);
            press(world, KeyEvent.VK_W);
            press(world, KeyEvent.VK_E);
            assert world.world.defenses().contains(def);
            press(world, KeyEvent.VK_E);
            assert !world.world.defenses().contains(def) : type + " must be dismantlable";
        }
    }

    static void offscreenSpawnedMonstersDoNotClipCornerWalls() {
        var gp = game();
        gp.player.x = 240;
        gp.player.y = 260;
        gp.world.defenses().add(new Sandbag(gp, 260, 320));

        // 1) Bottom offscreen spawns must walk through bottom opening [512..749], never diagonally across bottom-left wall
        java.util.List<Monster> bottomMonsters = java.util.List.of(
                new Monster(gp, MonsterType.GIAI_TICH_2, 580, Viewport.HEIGHT + 24),
                new Specialist(gp, Specialist.Role.SHIELD, 580, Viewport.HEIGHT + 24),
                new Specialist(gp, Specialist.Role.SAPPER, 580, Viewport.HEIGHT + 24),
                new PointFMonster(gp, 580, Viewport.HEIGHT + 24),
                new IceBearBoss(gp, 580, Viewport.HEIGHT + 24)
        );
        for (Monster m : bottomMonsters) {
            gp.waveManager.spawnMinion(m);
            for (int tick = 0; tick < 240; tick++) {
                m.update();
                var hb = m.getHitbox();
                if (!m.hasEnteredMap() && hb.y + hb.height > 496) {
                    assert hb.x >= 512 && hb.x + hb.width <= 749
                            : m.getClass().getSimpleName() + " clipped bottom corner wall at hitbox " + hb;
                }
            }
            assert m.hasEnteredMap() : m.getClass().getSimpleName() + " failed to enter arena from bottom";
            assert !gp.cChecker.willCollide(m, 0, 0) : m.getClass().getSimpleName() + " stuck inside wall after entering";
        }

        // 2) Top offscreen spawns must walk through top opening [465..701], never diagonally across top-left wall
        Monster topGhost = new Monster(gp, MonsterType.GIAI_TICH_2, 560, -60);
        gp.waveManager.spawnMinion(topGhost);
        for (int tick = 0; tick < 240; tick++) {
            topGhost.update();
            var hb = topGhost.getHitbox();
            if (!topGhost.hasEnteredMap() && hb.y < 62) {
                assert hb.x >= 465 && hb.x + hb.width <= 701
                        : "Top GIAI_TICH_2 clipped top corner wall at hitbox " + hb;
            }
        }
        assert topGhost.hasEnteredMap() && !gp.cChecker.willCollide(topGhost, 0, 0)
                : "Top offscreen monster failed to enter arena cleanly";
    }

    static void prefixSumMapMatchesAreaGeometry() {
        var gp = game();
        GameMap[] maps = { gp.courtyardMap(), gp.workshopMap() };
        int[][] sizes = { {1, 1}, {18, 18}, {32, 32}, {48, 36} };
        for (GameMap map : maps) {
            // Coarse sweep across entire screen + out-of-bounds margins
            for (int[] sz : sizes) {
                for (int y = -16; y <= GameMap.HEIGHT + 8; y += 13) {
                    for (int x = -16; x <= GameMap.WIDTH + 8; x += 13) {
                        var rect = new java.awt.Rectangle(x, y, sz[0], sz[1]);
                        assert map.contains(rect) == map.containsByArea(rect)
                                : "Prefix-sum mismatch for " + rect;
                    }
                }
            }
            // Pixel-dense sweep across courtyard bottom-left diagonal polygon edge
            for (int y = 470; y <= 540; y++) {
                for (int x = 125; x <= 260; x++) {
                    var unit = new java.awt.Rectangle(x, y, 1, 1);
                    assert map.contains(unit) == map.containsByArea(unit)
                            : "Diagonal unit mismatch at " + unit;
                    var box = new java.awt.Rectangle(x, y, 20, 20);
                    assert map.contains(box) == map.containsByArea(box)
                            : "Diagonal box mismatch at " + box;
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("quickbar")) {
            quickbarItemsUseTheAttackKey();
            System.out.println("PASS: selected quickbar items use without firing Pistol");
            return;
        }
        if (args.length > 0 && args[0].equals("companion")) {
            alliesActIndependentlyAndHelpLightly();
            System.out.println("PASS: companion moves independently, attacks enemies, and has 20 HP");
            return;
        }
        if (args.length > 0 && args[0].equals("artillery")) {
            craftedArtilleryIsPlaceableAndFragile();
            System.out.println("PASS: artillery is placeable, fires, and has low HP");
            return;
        }
        if (args.length > 0 && args[0].equals("inventory")) {
            inventoryCloseAndNavigation();
            System.out.println("PASS: B toggles the inventory; arrows navigate it");
            return;
        }
        if (args.length > 0 && args[0].equals("bosses")) {
            bossDefensesAndFinalLeap();
            System.out.println("PASS: boss shields, shield guards, and final leap");
            return;
        }
        if (args.length > 0 && args[0].equals("bunbo")) {
            buyAndEatBunBo();
            System.out.println("PASS: bun bo costs 300 points and heals when eaten");
            return;
        }
        if (args.length > 0 && args[0].equals("sniper")) {
            sniperTowerCraftingAndBalance();
            System.out.println("PASS: sniper tower is craftable and its base power is reduced");
            return;
        }
        File dir=new File(args.length==0?"target":args[0]);dir.mkdirs();
        // Chạy hết mọi bài, không dừng ở lỗi đầu tiên, để một lần chạy cho biết toàn bộ hỏng hóc.
        check("quickbar", CombatCheck::quickbarItemsUseTheAttackKey);
        check("allies", CombatCheck::alliesActIndependentlyAndHelpLightly);
        check("ultimate", CombatCheck::ultimateChargeIsPerWeapon);
        check("ultimates", () -> ultimates(dir));
        check("craftedEquipmentWaitsInHotbar", CombatCheck::craftedEquipmentWaitsInHotbar);
        check("craftedArtillery", CombatCheck::craftedArtilleryIsPlaceableAndFragile);
        check("craftedRelics", CombatCheck::craftedRelics);
        check("craftedWorkshopGear", CombatCheck::craftedWorkshopGear);
        check("laserPulls", CombatCheck::laserPullsAndDamagesNearbyTargets);
        check("laserPierces", CombatCheck::laserProjectileIsLargeAndPierces);
        check("firearmUpgrades", CombatCheck::firearmUpgradesUnlockNewAttackPatterns);
        check("cornMonster", CombatCheck::cornMonsterHoldsItsPositionAndDrawsCart);
        check("droppingItems", CombatCheck::droppingItems);
        check("inventoryNavigation", CombatCheck::inventoryCloseAndNavigation);
        check("armory", () -> armory(dir));
        check("armoryVerticalKeys", CombatCheck::armoryVerticalKeysClose);
        check("menuControls", CombatCheck::menuControls);
        check("escapePauses", CombatCheck::escapePausesAndResumesCurrentMode);
        check("pauseMenuReturnsToTitle", CombatCheck::pauseMenuReturnsToTitle);
        check("rangedWeapons", CombatCheck::rangedWeaponsShootFaster);
        check("laserReload", CombatCheck::laserShowsReloadProgressBelowPlayerHealth);
        check("opposingMovementKeys", CombatCheck::opposingMovementKeysPreferMostRecent);
        check("shotsFire", CombatCheck::shotsFireWithoutCharge);
        check("shieldAndMelee", CombatCheck::shieldAndMelee);
        check("lootCosts", CombatCheck::lootAndCraftingCostsAreReduced);
        check("bunBo", CombatCheck::buyAndEatBunBo);
        check("machineGunPlanted", CombatCheck::machineGunMustBePlanted);
        check("mine", CombatCheck::mineWaitsForContact);
        check("hammer", CombatCheck::hammerJumpsBeforeAreaDamage);
        check("specialAttacks", CombatCheck::specialAttacks);
        check("sabreDash", CombatCheck::sabreDashesAndDamagesAlongItsPath);
        check("yellowCalculus", CombatCheck::yellowCalculusChasesQuicklyNearby);
        check("calculusWeapons", CombatCheck::calculusMonstersDrawWeapons);
        check("bulletHellBoss", CombatCheck::bulletHellBossMovesWhileFiring);
        check("bossDefenses", CombatCheck::bossDefensesAndFinalLeap);
        check("bossGateWarning", CombatCheck::bossesIgnoreGateWaveWarningAndUnifiedDefenseMenu);
        check("offscreenSpawns", CombatCheck::offscreenSpawnedMonstersDoNotClipCornerWalls);
        check("prefixSumMap", CombatCheck::prefixSumMapMatchesAreaGeometry);
        check("workshopLayout", CombatCheck::workshopLayoutKeepsStationsAndParabolExitUsable);
        check("workshopHidesWeapons", CombatCheck::workshopDisablesAndHidesAllWeapons);
        check("dropPickupRules", () -> droppingAndPickingUpWeaponsAndDespawnRules(dir));
        check("waves", CombatCheck::waves);

        if (!failures.isEmpty()) {
            System.out.println();
            for (String failure : failures) System.out.println("FAIL " + failure);
            throw new AssertionError(failures.size() + " bài kiểm tra thất bại");
        }
        System.out.println("PASS: six-slot hotbar, per-weapon upgrades, combat roles and ten waves");
    }

    /** Một bài kiểm tra; ném ra bất cứ thứ gì khi hỏng. */
    private interface Check { void run() throws Exception; }

    private static final java.util.List<String> failures = new java.util.ArrayList<>();

    /** Chạy một bài, ghi lại lỗi và đi tiếp — nhờ vậy một lần chạy cho biết hết chỗ hỏng. */
    private static void check(String name, Check body) {
        try {
            body.run();
        } catch (Throwable t) {
            failures.add(name + where(t) + " — " + t);
        }
    }

    /** Vị trí dòng trong file này của khung gọi sâu nhất, để biết ngay assert nào hỏng. */
    private static String where(Throwable t) {
        for (StackTraceElement frame : t.getStackTrace()) {
            if ("game.CombatCheck".equals(frame.getClassName())) return ":" + frame.getLineNumber();
        }
        return "";
    }

    private static BufferedImage renderPlayerOnly(GamePanel gp) {
        var img = new BufferedImage(Viewport.WIDTH, Viewport.HEIGHT, BufferedImage.TYPE_INT_ARGB);
        var g = img.createGraphics();
        gp.player.draw(g);
        g.dispose();
        return img;
    }

    private static boolean imagesEqual(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) return false;
            }
        }
        return true;
    }

    private static int readIntField(Object target, String name) throws Exception {
        var f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(target);
    }

    static void workshopDisablesAndHidesAllWeapons() throws Exception {
        var gp = game();
        var gear = gp.player.equipment;
        gear.clear();
        for (var weapon : Weapons.CATALOG) {
            if (gear.level(weapon) == 0) gear.acquire(weapon);
        }
        gear.addQuickItem(ItemType.SANDBAG, 1);

        // Sanity check: outside in courtyard, holding Hammer visually differs from holding a Sandbag
        gp.player.x = 320;
        gp.player.y = 260;
        gp.player.facingX = 1;
        gp.player.facingY = 0;
        selectQuickbarItem(gp, ItemType.SANDBAG);
        var courtyardEmpty = renderPlayerOnly(gp);
        gear.selectWeapon(Weapons.HAMMER);
        assert gear.selectedWeapon() == Weapons.HAMMER;
        var courtyardHammer = renderPlayerOnly(gp);
        assert !imagesEqual(courtyardEmpty, courtyardHammer)
                : "Held weapon must be visible in courtyard";

        // Start a Hammer leap in courtyard, then switch into Workshop -> leap/impact must cancel cleanly
        gp.keyH.shootPressed = true;
        int windup = Weapons.HAMMER.windupFrames(gp.FPS);
        for (int i = 0; i <= windup + 2; i++) gp.update();
        gp.keyH.shootPressed = false;
        assert readIntField(gp.player, "hammerAirFrames") > 0 : "Hammer should leap in courtyard";
        gp.gameState = GameState.WORKSHOP;
        gp.update();
        assert readIntField(gp.player, "hammerAirFrames") == 0
                && readIntField(gp.player, "impactFrames") == 0
                && readIntField(gp.player, "hammerWindupFrames") == 0
                : "Entering Workshop must cancel in-progress hammer leap and impact";

        // Baseline render in Workshop with non-weapon item selected
        selectQuickbarItem(gp, ItemType.SANDBAG);
        var workshopBaseline = renderPlayerOnly(gp);

        // Every single weapon must be completely hidden and unusable in Workshop
        for (var weapon : Weapons.CATALOG) {
            gear.selectWeapon(weapon);
            assert gear.selectedWeapon() == weapon : "Should select " + weapon.label;
            var workshopWithWeapon = renderPlayerOnly(gp);
            assert imagesEqual(workshopBaseline, workshopWithWeapon)
                    : weapon.label + " and its weapon bars must not be drawn in Workshop";

            int energyBefore = readIntField(gp.player, "swordEnergyFrames");
            gp.world.projectiles().clear();
            press(gp, KeyEvent.VK_SPACE);
            gp.keyH.shootPressed = true;
            for (int i = 0; i < windup + 10; i++) gp.update();
            gp.keyH.shootPressed = false;
            gp.update();

            assert gp.world.projectiles().isEmpty()
                    : weapon.label + " must not fire projectiles in Workshop";
            assert !gp.isPlacingDefense()
                    : weapon.label + " must not start defense placement in Workshop";
            assert !gp.player.isDashing()
                    : weapon.label + " must not dash in Workshop";
            assert readIntField(gp.player, "hammerWindupFrames") == 0
                    && readIntField(gp.player, "hammerAirFrames") == 0
                    && readIntField(gp.player, "impactFrames") == 0
                    && readIntField(gp.player, "recoil") == 0
                    && readIntField(gp.player, "muzzleFlashFrames") == 0
                    : weapon.label + " must not trigger attack animations in Workshop";
            if (weapon == Weapons.SABRE) {
                assert readIntField(gp.player, "swordEnergyFrames") >= energyBefore
                        : "Sabre must not burn dash energy in Workshop";
            }
        }

        // Bún bò must still be usable (eatable) inside Workshop
        gear.removeQuickItem(ItemType.SANDBAG, 1);
        assert gear.addQuickItem(ItemType.BUN_BO, 1);
        selectQuickbarItem(gp, ItemType.BUN_BO);
        gp.player.hp = 6;
        gp.keyH.shootPressed = true;
        for (int i = 0; i < gp.FPS + 2; i++) gp.update();
        gp.keyH.shootPressed = false;
        assert gp.player.hp > 6 && gear.quickCount(ItemType.BUN_BO) == 0
                : "Eating bun bo must still work inside Workshop";
    }

    static void droppingAndPickingUpWeaponsAndDespawnRules(File dir) throws Exception {
        // 1. Verify material vs non-material classification across all ItemTypes
        for (ItemType type : ItemType.values()) {
            boolean expectedMaterial = !type.isQuickbarItem();
            assert type.isMaterial() == expectedMaterial : "Mismatch for " + type;
        }

        // 2. Test Q-dropping weapons in BOTH Courtyard (PLAYING) and Workshop (WORKSHOP)
        for (var map : new GameState[]{GameState.PLAYING, GameState.WORKSHOP}) {
            var gp = game();
            gp.gameState = map;
            gp.player.x = 420;
            gp.player.y = 260;
            gp.player.facingX = 1;
            gp.player.facingY = 0;

            var gear = gp.player.equipment;
            gear.acquire(Weapons.HAMMER);
            // Upgrade Hammer to Lv.2 + give partial mastery hits so we verify exact state preservation
            for (int i = 0; i < gear.masteryRequired(Weapons.HAMMER); i++) gear.practice(Weapons.HAMMER);
            gp.wallet.add(2000);
            assert gear.upgrade(Weapons.HAMMER, gp) && gear.level(Weapons.HAMMER) == 2;
            gear.practice(Weapons.HAMMER);
            gear.practice(Weapons.HAMMER);
            gear.practice(Weapons.HAMMER);
            assert gear.mastery(Weapons.HAMMER) == 3;

            gear.selectWeapon(Weapons.HAMMER);
            press(gp, KeyEvent.VK_Q);
            assert gear.level(Weapons.HAMMER) == 0 && !gear.isOnHotbar(Weapons.HAMMER)
                    : "Pressing Q must drop active weapon in " + map;
            var droppedHammer = gp.items.getDroppedItems().stream()
                    .filter(d -> d.getWeapon() == Weapons.HAMMER).findFirst().orElseThrow();
            assert droppedHammer.getWeaponLevel() == 2 && droppedHammer.getWeaponMastery() == 3
                    && !droppedHammer.expiresOverTime()
                    && droppedHammer.isInCourtyard() == (map == GameState.PLAYING);

            if (map == GameState.WORKSHOP) {
                capture(gp, new File(dir, "workshop_dropped_weapon.png"));
            }

            // Weapon must NOT disappear even after 2000 frames (well past 900-frame material timeout)
            for (int i = 0; i < 2000; i++) gp.items.update();
            assert gp.items.hasDroppedWeapon(Weapons.HAMMER)
                    : "Dropped weapon must never disappear in " + map;

            // Armory must block re-buying a weapon that is already lying on the floor
            if (map == GameState.WORKSHOP) {
                atWeaponBench(gp);
                press(gp, KeyEvent.VK_E); // open Armory
                press(gp, KeyEvent.VK_D); // Sabre
                press(gp, KeyEvent.VK_D); // Hammer
                int coinsBefore = gp.wallet.coins();
                press(gp, KeyEvent.VK_E); // try to buy Hammer while it is on floor
                assert gear.level(Weapons.HAMMER) == 0 && gp.wallet.coins() == coinsBefore
                        : "Armory must not sell a duplicate weapon while it is dropped on the floor";
                press(gp, KeyEvent.VK_W); // close Armory
            }

            // Switching to the OTHER room must NOT pick up the weapon
            gp.gameState = map == GameState.WORKSHOP ? GameState.PLAYING : GameState.WORKSHOP;
            gp.player.x = droppedHammer.x;
            gp.player.y = droppedHammer.y;
            gp.items.update();
            assert gp.items.hasDroppedWeapon(Weapons.HAMMER) && gear.level(Weapons.HAMMER) == 0
                    : "Dropped weapon must only be pickable in the room where it was dropped";

            // Return to original room, walk away then walk onto it -> picks back up with Lv.2 & 3 hits!
            gp.gameState = map;
            gp.player.x = 200;
            gp.player.y = 260;
            gp.items.update();
            gp.player.x = droppedHammer.x;
            gp.player.y = droppedHammer.y;
            gp.items.update();
            assert !gp.items.hasDroppedWeapon(Weapons.HAMMER)
                    && gear.isOnHotbar(Weapons.HAMMER)
                    && gear.level(Weapons.HAMMER) == 2
                    && gear.mastery(Weapons.HAMMER) == 3
                    : "Picked up weapon must restore exact level and mastery in " + map;
        }

        // 3. Dropping the LAST remaining weapon (Pistol) leaves player cleanly empty-handed without dupes
        var gp = game();
        gp.gameState = GameState.WORKSHOP;
        var gear = gp.player.equipment;
        gear.clear(); // only Pistol in slot 0
        gp.player.x = 420;
        gp.player.y = 260;
        press(gp, KeyEvent.VK_Q);
        assert gear.selectedWeapon() == null && gear.weapon() == null && gear.level(Weapons.PISTOL) == 0
                : "Dropping the only weapon must leave empty hands and not auto-spawn a free Pistol";
        assert gp.items.hasDroppedWeapon(Weapons.PISTOL);
        // Painting HUD and pressing SPACE / F empty-handed must not throw
        gp.gameState = GameState.PLAYING;
        press(gp, KeyEvent.VK_SPACE);
        press(gp, KeyEvent.VK_F);
        capture(gp, new File(dir, "empty_hand.png"));

        // Re-verify Armory does not give a free 0-xu duplicate Pistol while Pistol is on the Workshop floor
        gp.gameState = GameState.WORKSHOP;
        atWeaponBench(gp);
        press(gp, KeyEvent.VK_E); // open Armory (Pistol selected)
        press(gp, KeyEvent.VK_E); // try to buy free Pistol
        assert gear.level(Weapons.PISTOL) == 0 && !gear.isOnHotbar(Weapons.PISTOL)
                : "Armory must not allow duplicating free 0-xu Pistol while dropped on floor";
        press(gp, KeyEvent.VK_W);

        // Fill all 6 hotbar slots -> walking onto dropped Pistol must leave it safely on the floor
        gear.addQuickItem(ItemType.BUN_BO, 6);
        var droppedPistol = gp.items.getDroppedItems().stream()
                .filter(d -> d.getWeapon() == Weapons.PISTOL).findFirst().orElseThrow();
        gp.player.x = 200;
        gp.player.y = 260;
        gp.items.update();
        gp.player.x = droppedPistol.x;
        gp.player.y = droppedPistol.y;
        gp.items.update();
        assert gp.items.hasDroppedWeapon(Weapons.PISTOL) && gear.level(Weapons.PISTOL) == 0
                : "Full hotbar must not delete dropped weapon when walking over it";

        // Drop 1 Bún bò to free a slot -> walking away & onto Pistol picks it back up!
        press(gp, KeyEvent.VK_Q);
        gp.player.x = 200;
        gp.player.y = 260;
        gp.items.update();
        gp.player.x = droppedPistol.x;
        gp.player.y = droppedPistol.y;
        gp.items.update();
        assert !gp.items.hasDroppedWeapon(Weapons.PISTOL) && gear.isOnHotbar(Weapons.PISTOL)
                : "Freeing a hotbar slot must allow picking the dropped weapon back up";

        // 4. Verify despawn timer: raw materials vanish after LIFETIME_FRAMES, crafted items & weapons stay forever
        var timerGp = game();
        timerGp.gameState = GameState.PLAYING;
        timerGp.player.x = 120;
        timerGp.player.y = 260;
        timerGp.items.spawn(ItemType.CONCRETE, 600, 260);
        timerGp.items.spawn(ItemType.BOSS_CORE, 640, 260);
        timerGp.items.spawn(ItemType.SANDBAG, 680, 260);
        timerGp.items.spawn(ItemType.BATTLE_MECHA, 720, 260);
        timerGp.items.spawn(ItemType.MEDICAL_KIT, 760, 260);
        for (int i = 0; i < item.DroppedItem.LIFETIME_FRAMES + 10; i++) timerGp.items.update();
        assert timerGp.items.getDroppedItems().stream().noneMatch(d -> d.getType() != null && d.getType().isMaterial())
                : "All raw materials must disappear after LIFETIME_FRAMES";
        assert timerGp.items.getDroppedItems().stream().filter(d -> d.getType() == ItemType.SANDBAG).count() == 1
                && timerGp.items.getDroppedItems().stream().filter(d -> d.getType() == ItemType.BATTLE_MECHA).count() == 1
                && timerGp.items.getDroppedItems().stream().filter(d -> d.getType() == ItemType.MEDICAL_KIT).count() == 1
                : "Crafted items must never disappear";
    }
}
