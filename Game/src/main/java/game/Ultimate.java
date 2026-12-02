package game;

import entity.Projectile;
import item.weapon.Weapon;
import item.weapon.Weapons;

/** A shared kill meter; the weapon held at activation determines the effect. */
public final class Ultimate {
    public static final int REQUIRED = 12;
    private final GamePanel game;
    private int charge, remaining, elapsed, originX, originY;
    private Weapon active;
    Ultimate(GamePanel game) { this.game=game; }

    public int charge() { return charge; }
    public int seconds() { return (remaining + game.FPS - 1) / game.FPS; }
    public boolean active(Weapon weapon) { return active != null && active == weapon; }
    public void onKill() { if (active == null) charge = Math.min(REQUIRED,charge+1); }
    void reset() {
        charge=remaining=elapsed=0;
        active=null;
        game.player.equipment.setSelectionLocked(false);
    }
    void update(boolean allowCast) {
        if (remaining == 0 && allowCast && game.keyH.ultimatePressed && charge == REQUIRED) {
            active = game.controlledMachineGun() != null ? Weapons.MACHINE : game.player.equipment.weapon();
            if (active == null) return;
            charge=elapsed=0;
            remaining = active == Weapons.PISTOL ? 21 : active == Weapons.HAMMER ? 61 : 20*game.FPS;
            originX=(int)game.player.getCenterX(); originY=(int)game.player.getCenterY();
            game.player.equipment.setSelectionLocked(active == Weapons.SABRE);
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
            game.projectiles.add(shot);
        }
    }
}
