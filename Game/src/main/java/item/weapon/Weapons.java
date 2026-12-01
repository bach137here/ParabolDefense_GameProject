package item.weapon;

import java.util.List;

public final class Weapons {
    public static final Weapon PISTOL = new Pistol();
    public static final Weapon SABRE = new Sabre();
    public static final Weapon HAMMER = new Hammer();
    public static final Weapon MACHINE = new MachineGun();
    public static final Weapon ELECTRIC = new ElectricGun();

    public static final List<Weapon> CATALOG = List.of(PISTOL, SABRE, HAMMER, MACHINE, ELECTRIC);

    private Weapons() { }
}
