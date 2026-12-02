package game;

import entity.Projectile;
import entity.defense.Sandbag;
import entity.monster.*;
import item.*;
import item.weapon.Weapons;
import java.awt.image.BufferedImage;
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

    static void capture(GamePanel gp, File out) throws Exception {
        gp.setSize(gp.screenWidth,gp.screenHeight);
        var frame=new BufferedImage(gp.screenWidth,gp.screenHeight,BufferedImage.TYPE_INT_RGB);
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
        assert gear.slot(0)==Weapons.PISTOL && gear.slot(1)==null && gear.slot(2)==null;
        for (int i=0;i<100;i++) {
            var ghost=new DeadlineGhost(gp,800,300);
            gp.waveManager.spawnMinion(ghost);ghost.takeDamage(ghost.maxHp);
        }
        gp.update(); gp.gameState=GameState.WORKSHOP;
        atWeaponBench(gp);
        capture(gp,new File(dir,"workshop.png"));
        press(gp,69);assert gp.stations.isOpen();
        press(gp,68);press(gp,69);assert gear.weapon()==Weapons.SABRE && gear.slot(1)==Weapons.SABRE;
        int points=gp.waveManager.getScore();
        press(gp,69);assert gear.level(Weapons.SABRE)==1 && gp.waveManager.getScore()==points;
        gp.player.inventory.clear();gp.player.inventory.add(ItemType.PENDANT,1);
        press(gp,69);assert gear.level(Weapons.SABRE)==2 && gp.waveManager.getScore()==points;
        press(gp,69);assert gear.level(Weapons.SABRE)==2 && gp.player.inventory.count(ItemType.PENDANT)==0;
        for(int i=0;i<gear.masteryRequired(Weapons.SABRE);i++) gear.practice(Weapons.SABRE);
        press(gp,69);
        assert gear.level(Weapons.SABRE)==3 && gear.level(Weapons.PISTOL)==1;
        capture(gp,new File(dir,"armory.png"));
        press(gp,51);assert gear.slot(2)==Weapons.SABRE && gear.slot(1)==null;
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
        assert gp.gameState == GameState.PAUSED && !gp.crafting.isOpen();
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.WORKSHOP;
    }

    static void pauseMenuOffersDisplayModeWithoutBindingItToEscape() {
        var gp = game();
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        press(gp, java.awt.event.KeyEvent.VK_DOWN);
        press(gp, java.awt.event.KeyEvent.VK_ENTER);
        assert gp.gameState == GameState.PAUSED : "Selecting display mode should not auto-resume without a window";
        press(gp, java.awt.event.KeyEvent.VK_ESCAPE);
        assert gp.gameState == GameState.PLAYING;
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
        press(gp,69);
        assert gp.items.isInventoryOpen();
        press(gp,39); press(gp,65); press(gp,69);
        assert gp.player.x==x && gp.player.y==y;
        assert gp.isPlacingDefense() && !gp.items.isInventoryOpen() && gp.defenses.isEmpty();
        gp.cancelDefensePlacement();
        press(gp,69); press(gp,java.awt.event.KeyEvent.VK_Z);
        assert !gp.items.isInventoryOpen() && gp.gameState==GameState.PLAYING;
        for (var type:new ItemType[]{ItemType.SANDBAG,ItemType.AUTOTURRET}) {
            var defense=type.createDefense(gp,x+35,y);
            gp.defenses.add(defense);
            defense.hp=defense.maxHp-4;
            int hp=defense.hp, paper=gp.player.inventory.count(ItemType.PAPER);
            press(gp,82); press(gp,88);
            assert defense.hp==hp && gp.defenses.contains(defense);
            assert gp.player.inventory.count(ItemType.PAPER)==paper;
            gp.defenses.clear();
        }
        gp.gameState=GameState.WORKSHOP;
        gp.player.x=385; gp.player.y=220;
        gp.player.inventory.clear();gp.player.inventory.add(ItemType.CONCRETE,7);
        press(gp,69);assert gp.crafting.isOpen() && !gp.items.isInventoryOpen();
        var frame = new BufferedImage(gp.screenWidth, gp.screenHeight, BufferedImage.TYPE_INT_ARGB);
        var graphics = frame.createGraphics(); gp.paintComponent(graphics); graphics.dispose();
        int gate=gp.gate.maxHp; press(gp,69);
        assert gp.gate.maxHp>gate;
        press(gp,65);assert !gp.crafting.isOpen();
    }

    static void droppingItems() {
        for (var map : new GameState[]{GameState.PLAYING,GameState.WORKSHOP}) {
            var gp=game(); gp.gameState=map;
            var type=gp.player.inventory.orderedTypes().getFirst();
            int count=gp.player.inventory.count(type);
            press(gp,69); press(gp,81);
            assert gp.player.inventory.count(type)==count-1;
            assert gp.items.getDroppedItems().size()==1;
            for(int i=0;i<1000;i++) gp.items.update();
            assert gp.items.getDroppedItems().size()==1;
            press(gp,27);
            gp.gameState=map==GameState.WORKSHOP?GameState.PLAYING:GameState.WORKSHOP;
            gp.items.update();
            assert gp.items.getDroppedItems().size()==1;
            gp.gameState=map; gp.items.update();
            assert gp.items.getDroppedItems().isEmpty() && gp.player.inventory.count(type)==count;
        }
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
        var shot = game.projectiles.getFirst();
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
        var laser = gp.projectiles.getFirst();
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
        assert Weapons.PISTOL.cooldown == 10;
        assert Weapons.MACHINE.cooldown == 5;
        assert Weapons.ELECTRIC.cooldown == 30;
        assert Weapons.ELECTRIC.damage == 10 && Weapons.ELECTRIC.projectileSpeed() == 4;
        assert Weapons.SABRE.cooldown == 15 && Weapons.HAMMER.cooldown == 55;
    }

    static void laserShowsReloadProgressBelowPlayerHealth() {
        var gp = game();
        gp.player.equipment.acquire(Weapons.ELECTRIC);
        gp.player.shootCooldown = Weapons.ELECTRIC.cooldown / 2;
        var image = new BufferedImage(gp.screenWidth, gp.screenHeight, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        gp.player.draw(graphics);
        graphics.dispose();

        int drawY = gp.player.y + gp.tileSize - 64;
        int reloadBarX = gp.player.x + (gp.tileSize - 64) / 2 + (64 - 40) / 2;
        int reloadBarY = drawY - 14 + 7;
        assert image.getRGB(reloadBarX, reloadBarY + 1) == new java.awt.Color(91, 225, 255).getRGB()
                : "Laser reload progress should render below the health bar";
    }

    static void shotsFireWithoutCharge() {
        var gp=game();
        gp.keyH.attackTapped=true;
        gp.keyH.shootPressed=true;
        gp.player.update();
        gp.keyH.attackTapped=false;
        assert gp.projectiles.size()==1;
        var shot = gp.projectiles.getFirst();
        int renderSize = Weapons.PISTOL.projectileRenderSize(1);
        int handX = gp.player.x + (gp.tileSize - 64) / 2 + 32
                + (int) Math.round(gp.player.facingX * 18);
        int handY = gp.player.y + gp.tileSize - 64 + 32
                + (int) Math.round(gp.player.facingY * 18);
        int muzzleX = (int) Math.round(handX + gp.player.facingX * 23);
        int muzzleY = (int) Math.round(handY + gp.player.facingY * 23);
        assert shot.x + (gp.tileSize - renderSize) / 2 + renderSize / 2 == muzzleX;
        assert shot.y + (gp.tileSize - renderSize) / 3 + renderSize / 2 == muzzleY;
        assert shot.attackPower==Weapons.PISTOL.damage;
        assert shot.getHitbox().width==16;
        for (int i=0;i<2*gp.FPS;i++) gp.player.update();
        assert gp.projectiles.size()==1 : "Holding fire must not charge or enlarge a pistol bullet";
    }

    static void shieldAndMelee() {
        var gp=game();var shield=new Specialist(gp,Specialist.Role.SHIELD,560,250);
        gp.waveManager.spawnMinion(shield);
        var bullet=new Projectile(gp,530,250,1,0);
        int hp=gp.player.hp;
        for(int i=0;i<40 && bullet.alive;i++) bullet.update();
        assert gp.player.hp<hp && shield.hp==shield.maxHp;
        assert gp.projectiles.isEmpty();
        hp=gp.player.hp;
        for(int i=0;i<180;i++) shield.update();
        assert gp.player.hp==hp;
    }

    static void sabreDashesAndDamagesAlongItsPath() {
        var gp = game();
        var target = new StandardMonster(gp, MonsterType.BTL, 545, 250);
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

    static void craftedWorkshopGear() {
        var gp = game();
        gp.gameState = GameState.WORKSHOP;
        gp.player.inventory.clear();
        gp.player.inventory.add(ItemType.CIRCUIT, 6);
        gp.player.inventory.add(ItemType.PAPER, 8);
        gp.player.inventory.add(ItemType.CONCRETE, 8);
        for (var recipe : gp.crafting.getRecipes()) {
            if (recipe.getResult() == EquipmentType.BACKPACK
                    || recipe.getItemResult() == ItemType.SANDBAG
                    || recipe.getItemResult() == ItemType.AUTOTURRET
                    || recipe.getItemResult() == ItemType.BOMB) {
                assert gp.crafting.craft(recipe) == CraftingManager.Result.OK;
            }
        }
        assert gp.player.inventory.capacity() == Inventory.SLOTS + 2;
        assert gp.player.inventory.count(ItemType.SANDBAG) == 1;
        assert gp.player.inventory.count(ItemType.AUTOTURRET) == 1;
        assert gp.player.inventory.count(ItemType.BOMB) == 1;
        assert gp.crafting.getRecipes().size() == 11 : "All workshop recipes are available";
    }

    static void lootAndCraftingCostsAreReduced() {
        Random random = new Random(7);
        int ghostPaper = 0, ghostEnergy = 0, pointFPens = 0, pointFConcrete = 0, bossCircuits = 0;
        for (int i = 0; i < 1000; i++) {
            var ghost = LootTable.GHOST.roll(random);
            var pointF = LootTable.POINT_F.roll(random);
            var boss = LootTable.BOSS.roll(random);
            long paper = ghost.stream().filter(item -> item == ItemType.PAPER).count();
            long energy = ghost.stream().filter(item -> item == ItemType.ENERGY_CAN).count();
            long pens = pointF.stream().filter(item -> item == ItemType.RED_PEN).count();
            long concrete = pointF.stream().filter(item -> item == ItemType.CONCRETE).count();
            long circuits = boss.stream().filter(item -> item == ItemType.CIRCUIT).count();
            assert paper <= 1 && energy <= 1 && pens <= 1 && concrete <= 1 && circuits <= 1;
            if (paper > 0) ghostPaper++;
            if (energy > 0) ghostEnergy++;
            if (pens > 0) pointFPens++;
            if (concrete > 0) pointFConcrete++;
            if (circuits > 0) bossCircuits++;
        }
        assert ghostPaper > 175 && ghostPaper < 300;
        assert ghostEnergy < 130;
        assert pointFPens > 100 && pointFPens < 220;
        assert pointFConcrete > 175 && pointFConcrete < 300;
        assert bossCircuits > 120 && bossCircuits < 280;

        var recipes = RecipeBook.defaults();
        assert recipes.get(0).getIngredients().get(ItemType.CONCRETE) == 7;
        assert recipes.get(1).getIngredients().get(ItemType.CIRCUIT) == 1;
        assert recipes.get(2).getIngredients().get(ItemType.PAPER) == 2;
        assert recipes.get(3).getIngredients().get(ItemType.PAPER) == 3;
        assert recipes.get(4).getIngredients().get(ItemType.CONCRETE) == 2;
        assert recipes.get(5).getIngredients().get(ItemType.CONCRETE) == 2;
        assert recipes.get(6).getIngredients().get(ItemType.PAPER) == 1;
    }

    static void buyAndEatBunBo() {
        var gp = game();
        var ghost = new DeadlineGhost(gp, 900, 300);
        gp.waveManager.spawnMinion(ghost);
        ghost.takeDamage(ghost.maxHp);
        gp.waveManager.update();
        assert gp.waveManager.getScore() == 50;
        gp.gameState = GameState.WORKSHOP;
        gp.player.x = BaseStations.foodCounter().x;
        gp.player.y = BaseStations.foodCounter().y - 48;
        gp.player.hp = 10;
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.waveManager.getScore() == 0 && gp.stations.mealsAvailable() == 1;
        gp.keyH.shootPressed = true;
        for (int i = 0; i < gp.FPS; i++) gp.update();
        gp.keyH.shootPressed = false;
        assert gp.player.hp == 16 : "One purchased bun bo heals six HP while Space is held";
        assert gp.projectiles.isEmpty() : "Eating consumes Space instead of firing";
    }

    static void machineGunMustBePlanted() {
        var gp = game();
        for (int i = 0; i < 100; i++) {
            var ghost = new DeadlineGhost(gp, 800, 300);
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
        assert gp.projectiles.isEmpty() : "Carried machine gun cannot fire";
        gp.keyH.shootPressed = false;
        press(gp, java.awt.event.KeyEvent.VK_G);
        var gun = gp.defenses.stream().filter(entity.defense.MachineGunEmplacement.class::isInstance)
                .map(entity.defense.MachineGunEmplacement.class::cast).findFirst().orElseThrow();
        assert gp.player.equipment.level(Weapons.MACHINE) == 0;
        assert gp.player.mannedMachineGun() == gun && gp.controlledMachineGun() == gun
                : "Planting the gun seats the player behind it";
        gp.keyH.upPressed = true;
        gp.keyH.shootPressed = true;
        gp.update();
        assert gp.projectiles.size() == 1;
        assert gp.projectiles.getFirst().dx > 0.99 && gp.projectiles.getFirst().dy < 0
                : "W rotates the gun continuously instead of snapping to cardinal directions";
        gp.keyH.upPressed = false;
        gp.keyH.shootPressed = false;
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.player.mannedMachineGun() == null && gp.controlledMachineGun() == null;
        assert gp.defenses.contains(gun) : "Leaving the seat keeps the planted gun";
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.player.mannedMachineGun() == gun : "E mounts an existing nearby gun again";
        press(gp, java.awt.event.KeyEvent.VK_E);
        gun.takeDamage(gun.maxHp);
        gp.update();
        assert !gp.defenses.contains(gun) && gp.player.inventory.count(ItemType.MACHINE_GUN) == 0;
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

        press(gp, java.awt.event.KeyEvent.VK_E);
        assert gp.items.isInventoryOpen();
        press(gp, java.awt.event.KeyEvent.VK_E);
        assert !gp.items.isInventoryOpen() && gp.player.inventory.count(ItemType.BOMB) == 0;
        assert gp.bombs.size() == 1;
        var bomb = gp.bombs.getFirst();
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
        for (int i = 0; i < 51; i++) gp.player.update();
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
        var canvas = new BufferedImage(gp.screenWidth, gp.screenHeight, BufferedImage.TYPE_INT_ARGB);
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
        var bag=new Sandbag(gp,650,260);gp.defenses.add(bag);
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
        var near = new StandardMonster(nearGame, MonsterType.GIAI_TICH_2, 380, 250);
        near.update();
        int nearStep = near.x - 380;

        var farGame = game();
        var far = new StandardMonster(farGame, MonsterType.GIAI_TICH_2, 200, 250);
        far.update();
        int farStep = far.x - 200;
        assert nearStep > farStep : "Yellow calculus should accelerate near the player";

        var slowedGame = game();
        var slowed = new StandardMonster(slowedGame, MonsterType.GIAI_TICH_2, 380, 250);
        slowed.applySlow(0.5, 30);
        slowed.update();
        assert slowed.x - 380 < nearStep : "Nearby acceleration must still respect slow effects";
    }

    static void calculusMonstersDrawWeapons() {
        for (var type : new MonsterType[]{MonsterType.GIAI_TICH_2, MonsterType.GIAI_TICH_3}) {
            var gp = game();
            var monster = new StandardMonster(gp, type, 64, 64);
            monster.direction = "right";
            var actual = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
            var graphics = actual.createGraphics();
            monster.draw(graphics);
            graphics.dispose();

            var spriteOnly = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
            graphics = spriteOnly.createGraphics();
            graphics.drawImage(gp.assets.getImage("monster/" + type.getSpritePrefix() + "_right_1"),
                    64, 64, gp.tileSize, gp.tileSize, null);
            graphics.dispose();
            int changedPixels = 0;
            for (int y = 64; y < 64 + gp.tileSize; y++) {
                for (int x = 64; x < 64 + gp.tileSize; x++) {
                    if (actual.getRGB(x, y) != spriteOnly.getRGB(x, y)) changedPixels++;
                }
            }
            assert changedPixels > 0 : type + " should draw its weapon over the sprite";
        }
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
            Monster m=new DeadlineGhost(gp,620,265);
            m.takeDamage(m.maxHp);
            m.takeDamage(m.maxHp);
            assert gp.ultimate.charge()==i+1 : "Each kill charges once";
        }
    }

    static void ultimates(File dir) throws Exception {
        var pistol=game();
        press(pistol,java.awt.event.KeyEvent.VK_F);
        assert pistol.projectiles.isEmpty();
        charge(pistol);
        press(pistol,java.awt.event.KeyEvent.VK_F);
        assert pistol.projectiles.size()==16 && pistol.ultimate.charge()==0;
        for(int i=0;i<20;i++) pistol.update();
        assert pistol.projectiles.size()==48 : "Three staggered radial volleys";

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
        press(machine,java.awt.event.KeyEvent.VK_G);
        assert machine.controlledMachineGun()!=null;
        charge(machine);
        machine.keyH.shootPressed=true;
        press(machine,java.awt.event.KeyEvent.VK_F);
        assert machine.projectiles.size()==5;
        for(int i=1;i<20*machine.FPS;i++) machine.ultimate.finishFrame();
        assert !machine.ultimate.active(Weapons.MACHINE);

        var electric=game();
        electric.player.equipment.acquire(Weapons.ELECTRIC);
        charge(electric);
        press(electric,java.awt.event.KeyEvent.VK_F);
        press(electric,java.awt.event.KeyEvent.VK_SPACE);
        var shot=electric.projectiles.getFirst();
        assert shot.getHitbox().width==3*Weapons.ELECTRIC.projectileHitboxSize();
        var a=new DeadlineGhost(electric,shot.x,shot.y);
        var b=new DeadlineGhost(electric,shot.x+110,shot.y);
        var c=new DeadlineGhost(electric,shot.x+230,shot.y);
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

    static void craftedRelics(File dir) throws Exception {
        for (EquipmentType type : new EquipmentType[]{EquipmentType.HUST_HEART,EquipmentType.COMPANION,
                EquipmentType.SPELLBOOK,EquipmentType.ARTILLERY}) {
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
            assert gp.crafting.craft(recipe)==CraftingManager.Result.MAXED;
            assert gp.assets.getImage(recipe.iconName())!=null;
            gp.gameState=GameState.PLAYING;
            var target=new Specialist(gp,Specialist.Role.SAPPER,gp.player.x+43,gp.player.y);
            target.maxHp=target.hp=200;
            gp.waveManager.spawnMinion(target);
            for(int i=0;i<60;i++) gp.support.update();
            if(type==EquipmentType.ARTILLERY) {
                assert target.hp==200 : "Shell spends a second in flight";
                gp.support.update();
                int impact=target.hp;
                assert impact<200;
                for(int i=0;i<30;i++) gp.support.update();
                assert target.hp<impact : "Fire persists after impact";
            } else {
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
                    assert gp.support.allies().getFirst().x>previous;
                }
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
    public static void main(String[] args) throws Exception {
        File dir=new File(args.length==0?"target":args[0]);dir.mkdirs();
        ultimates(dir); craftedRelics(dir);
        laserPullsAndDamagesNearbyTargets();laserProjectileIsLargeAndPierces();
        firearmUpgradesUnlockNewAttackPatterns();cornMonsterHoldsItsPositionAndDrawsCart();
        droppingItems();armory(dir);armoryVerticalKeysClose();
        menuControls();escapePausesAndResumesCurrentMode();pauseMenuOffersDisplayModeWithoutBindingItToEscape();
        rangedWeaponsShootFaster();laserShowsReloadProgressBelowPlayerHealth();
        shotsFireWithoutCharge();shieldAndMelee();
        craftedWorkshopGear();lootAndCraftingCostsAreReduced();buyAndEatBunBo();
        machineGunMustBePlanted();mineWaitsForContact();
        hammerJumpsBeforeAreaDamage();specialAttacks();sabreDashesAndDamagesAlongItsPath();
        yellowCalculusChasesQuicklyNearby();calculusMonstersDrawWeapons();
        workshopLayoutKeepsStationsAndParabolExitUsable();waves();
        System.out.println("PASS: three slots, per-weapon upgrades, combat roles and ten waves");
    }
}
