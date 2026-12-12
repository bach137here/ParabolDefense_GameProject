package game;

import entity.Projectile;
import item.weapon.Weapon;
import item.weapon.Weapons;
import java.util.HashMap;
import java.util.Map;

/** Per-weapon kill charge; activation uses the charge for the weapon currently held. */
public final class Ultimate {
    public static final int REQUIRED = 12;
    private final GamePanel game;
    private final Map<Weapon, Integer> charges = new HashMap<>();
    private int remaining, elapsed, originX, originY;
    private Weapon active;
    Ultimate(GamePanel game) { this.game=game; }

    public Weapon currentWeapon() {
        return game.controlledMachineGun() != null ? Weapons.MACHINE : game.player.equipment.weapon();
    }
    public int charge() { return charge(currentWeapon()); }
    public int charge(Weapon weapon) { return charges.getOrDefault(weapon, 0); }
    public int seconds() { return (remaining + game.FPS - 1) / game.FPS; }
    public boolean active(Weapon weapon) { return active != null && active == weapon; }
    public void onKill() { onKill(currentWeapon()); }
    public void onKill(Weapon weapon) {
        if (weapon == null) return;
        if (active != weapon) charges.put(weapon, Math.min(REQUIRED, charge(weapon) + 1));
    }
    void reset() {
        charges.clear();
        remaining=elapsed=0;
        active=null;
        game.player.equipment.setSelectionLocked(false);
    }
    void update(boolean allowCast) {
        Weapon selected = currentWeapon();
        if (remaining == 0 && allowCast && game.keyH.ultimatePressed && charge(selected) == REQUIRED) {
            active = selected;
            if (active == null) return;
            charges.put(active, 0);
            elapsed=0;
            remaining = active == Weapons.PISTOL ? 21 : active == Weapons.HAMMER ? 61 : 20*game.FPS;
            originX=(int)game.player.getCenterX(); originY=(int)game.player.getCenterY();
            if (active == Weapons.SABRE) {
                game.player.equipment.selectWeapon(Weapons.SABRE);
            }
            game.player.equipment.setSelectionLocked(active == Weapons.SABRE);
            SoundEffect.play("ultimate");
        }
        if (remaining == 0) return;
        if (game.isInCourtyard()) {
            if (active == Weapons.PISTOL && elapsed % 10 == 0) radialVolley();
            if (active == Weapons.HAMMER && elapsed % 12 == 0) {
                int wave=elapsed/12;
                double angle=wave*Math.PI*2/5;
                int r=wave==0 ? 0 : 78;
                game.support.quake(originX+(int)(Math.cos(angle)*r),originY+(int)(Math.sin(angle)*r));
            }
        }
        elapsed++;
    }
    void finishFrame() {
        if (remaining > 0 && --remaining == 0) {
            active=null;
            game.player.equipment.setSelectionLocked(false);
        }
    }
    private void radialVolley() {
        int level=game.player.equipment.level(Weapons.PISTOL);
        for (int i=0;i<16;i++) {
            double angle=i*Math.PI/8+elapsed*Math.PI/160;
            Projectile shot=new Projectile(game,game.player.x,game.player.y,Math.cos(angle),Math.sin(angle),
                    Projectile.Team.PLAYER_SIDE,Weapons.PISTOL.projectileSprite(),true,11,
                    Weapons.PISTOL.damageAtLevel(level,game.player.equipment));
            shot.setSourceWeapon(Weapons.PISTOL,level);
            game.world.projectiles().add(shot);
        }
    }
}
