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

    static void armory(File dir) throws Exception {
        var gp=game();
        var gear=gp.player.equipment;
        assert gear.slot(0)==Weapons.PISTOL && gear.slot(1)==null && gear.slot(2)==null;
        for (int i=0;i<100;i++) {
            var ghost=new DeadlineGhost(gp,800,300);
            gp.waveManager.spawnMinion(ghost);ghost.takeDamage(ghost.maxHp);
        }
        gp.update(); gp.gameState=GameState.WORKSHOP;
        gp.player.x=505;gp.player.y=213;
        press(gp,69);assert gp.stations.isOpen();
        press(gp,68);press(gp,69);assert gear.weapon()==Weapons.SABRE && gear.slot(1)==Weapons.SABRE;
        int points=gp.waveManager.getScore();
        press(gp,69);assert gear.level(Weapons.SABRE)==1 && gp.waveManager.getScore()==points;
        gp.player.inventory.clear();gp.player.inventory.add(ItemType.CIRCUIT,10);
        press(gp,69);assert gear.level(Weapons.SABRE)==2 && gp.waveManager.getScore()==points-650;
        press(gp,69);assert gear.level(Weapons.SABRE)==2 && gp.player.inventory.count(ItemType.CIRCUIT)==8;
        gp.player.inventory.add(ItemType.CORE,1);press(gp,69);
        assert gear.level(Weapons.SABRE)==3 && gear.level(Weapons.PISTOL)==1;
        capture(gp,new File(dir,"armory.png"));
        press(gp,51);assert gear.slot(2)==Weapons.SABRE && gear.slot(1)==null;
        press(gp,27);press(gp,49);assert gear.weapon()==Weapons.PISTOL;
        gp.gameState=GameState.PLAYING;capture(gp,new File(dir,"hotbar.png"));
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
        press(gp,69); press(gp,27);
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
        gp.player.x=180; gp.player.y=177;
        gp.player.inventory.clear();gp.player.inventory.add(ItemType.CONCRETE,10);
        press(gp,69);assert gp.crafting.isOpen() && !gp.items.isInventoryOpen();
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

    static void electricShotChainsToNearestTarget() {
        var game = game();
        game.player.equipment.acquire(Weapons.ELECTRIC);
        game.player.facingX = 1;
        game.player.facingY = 0;
        var first = new Specialist(game, Specialist.Role.SAPPER, game.player.x + 35, game.player.y);
        var nearby = new Specialist(game, Specialist.Role.SAPPER, first.x + 55, first.y);
        var distant = new Specialist(game, Specialist.Role.SAPPER, first.x + 180, first.y);
        game.waveManager.spawnMinion(first);
        game.waveManager.spawnMinion(nearby);
        game.waveManager.spawnMinion(distant);

        game.keyH.attackTapped = true;
        game.player.update();
        var shot = game.projectiles.getFirst();
        for (int frame = 0; frame < 10 && shot.alive; frame++) shot.update();

        assert first.hp == first.maxHp - Weapons.ELECTRIC.damage;
        assert nearby.hp == nearby.maxHp - Weapons.ELECTRIC.damage / 2;
        assert distant.hp == distant.maxHp;
    }

    static void chargedShot() {
        var gp=game();
        gp.keyH.attackTapped=true;
        gp.keyH.shootPressed=true;
        for (int i=0;i<2*gp.FPS;i++) {
            gp.player.update();
            gp.keyH.attackTapped=false;
        }
        assert gp.projectiles.isEmpty();
        gp.keyH.shootPressed=false;
        gp.player.update();
        assert gp.projectiles.size()==1;
        assert gp.projectiles.getFirst().attackPower==2*Weapons.PISTOL.damage;
        assert gp.projectiles.getFirst().getHitbox().width>16;
    }

    static void shieldAndMelee() {
        var gp=game();var shield=new Specialist(gp,Specialist.Role.SHIELD,560,250);
        gp.waveManager.spawnMinion(shield);
        var bullet=new Projectile(gp,530,250,1,0);
        int hp=gp.player.hp;
        for(int i=0;i<40 && bullet.alive;i++) bullet.update();
        assert gp.player.hp<hp && shield.hp==shield.maxHp;
        gp.player.equipment.acquire(Weapons.SABRE);gp.player.facingX=1;gp.player.facingY=0;
        gp.keyH.attackTapped=true;gp.player.update();
        gp.keyH.attackTapped=false;
        for(int i=1;i<2*gp.FPS;i++) gp.player.update();
        assert shield.hp==shield.maxHp : "No damage during the two-second windup";
        gp.player.update();
        assert shield.hp==shield.maxHp-Weapons.SABRE.damage && gp.projectiles.isEmpty();
        gp.keyH.shootPressed=false;hp=gp.player.hp;
        for(int i=0;i<180;i++) shield.update();
        assert gp.player.hp==hp;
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
        electricShotChainsToNearestTarget();droppingItems();armory(dir);menuControls();chargedShot();shieldAndMelee();specialAttacks();waves();
        System.out.println("PASS: three slots, per-weapon upgrades, combat roles and ten waves");
    }
}
