package game;

import entity.Ally;
import entity.defense.BattleMecha;
import entity.defense.Sandbag;
import entity.monster.Monster;
import item.EquipmentType;
import item.ItemType;
import item.weapon.Weapons;

/** Dependency-free checks for the F3 Show Demo mode. Run with -ea. */
public final class ShowDemoCheck {
    public static void main(String[] args) {
        GamePanel game = new GamePanel();
        game.player.setDefaultValue();
        game.player.x = 500;
        game.player.y = 250;
        game.keyH.demoShowPressed = true;
        game.update();

        assert game.demoShowMode && game.waveManager.isDemoShowMode();
        for (var weapon : Weapons.CATALOG) {
            assert game.player.equipment.level(weapon) == item.Equipment.MAX_WEAPON_LEVEL
                    : weapon.label + " should be max level in Show Demo";
        }
        for (EquipmentType type : EquipmentType.values()) {
            assert game.player.equipment.count(type) == type.getMaxCount()
                    : type + " should be granted to its maximum stack";
        }

        for (var ally : game.support.allies()) ally.x += 300;
        game.player.invincibleCounter = 0;
        game.player.hp = 2;
        game.player.takeDamage(1000);
        assert game.player.hp == 1 && game.player.alive : "Demo player HP must not drop below one";
        game.gate.hp = 2;
        game.gate.takeDamage(1000);
        assert game.gate.hp == 1 && game.gate.alive : "Demo gate HP must not drop below one";

        var sandbag = new Sandbag(game, 300, 250);
        int sandbagHp = sandbag.hp;
        sandbag.takeDamage(1000);
        assert sandbag.hp == sandbagHp && sandbag.alive : "Demo defenses should be invulnerable";
        var mecha = new BattleMecha(game, 350, 250);
        int mechaHp = mecha.hp;
        mecha.takeDamage(1000);
        assert mecha.hp == mechaHp && mecha.alive : "Demo mecha should be invulnerable";
        var minion = new Ally(game, 0, false);
        int minionHp = minion.hp;
        minion.takeDamage(1000);
        assert minion.hp == minionHp && minion.alive : "Demo allied minions should be invulnerable";

        game.gameState = GameState.WORKSHOP;
        var freeRecipe = game.crafting.getRecipes().stream()
                .filter(recipe -> recipe.getItemResult() == ItemType.SNIPER_TOWER)
                .findFirst().orElseThrow();
        assert game.crafting.craft(freeRecipe) == item.CraftingManager.Result.OK
                : "Show Demo workshop crafting should not require materials";
        assert game.player.inventory.count(ItemType.RED_PEN) == 0;
        assert game.player.inventory.count(ItemType.GRADE_A) == 0;

        for (int i = 0; i < game.FPS * 4; i++) game.waveManager.update();
        long bosses = game.waveManager.getMonsters().stream().filter(ShowDemoCheck::isBoss).count();
        assert bosses == 1 : "Show Demo should spawn bosses one at a time";
        Monster firstBoss = game.waveManager.getMonsters().stream()
                .filter(ShowDemoCheck::isBoss).findFirst().orElseThrow();
        assert firstBoss.maxHp == 208 && firstBoss.hp == firstBoss.maxHp
                : "Demo Ice Bear should have slightly reduced HP";
        assert game.waveManager.getMonsters().stream().anyMatch(monster -> !isBoss(monster))
                : "Show Demo should also spawn random non-boss enemies";

        game.keyH.demoSpawnPausePressed = true;
        game.update();
        assert game.waveManager.areDemoSpawnsPaused() : "P should pause demo spawns";
        int pausedCount = game.waveManager.getMonsters().size();
        for (int i = 0; i < game.FPS * 4; i++) game.waveManager.update();
        assert game.waveManager.getMonsters().size() == pausedCount
                : "Paused demo should not spawn monsters or bosses";
        game.keyH.demoSpawnPausePressed = true;
        game.update();
        assert !game.waveManager.areDemoSpawnsPaused() : "P should resume demo spawns";
        for (int i = 0; i < 180; i++) game.waveManager.update();
        assert game.waveManager.getMonsters().size() > pausedCount
                : "Demo spawns should resume after P is pressed again";
        System.out.println("PASS: Show Demo gear, free crafting, immortality, sparse spawns, and P toggle");
    }

    private static boolean isBoss(Monster monster) {
        return monster instanceof entity.monster.IceBearBoss
                || monster instanceof entity.monster.BulletHellBoss
                || monster instanceof entity.monster.CalculusBookBoss
                || monster instanceof entity.monster.TouhouBoss
                || monster instanceof entity.monster.ChronosOverlordBoss;
    }
}
