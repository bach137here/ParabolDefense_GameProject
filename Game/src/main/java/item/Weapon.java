package item;

/** Base combat stats, carried independently of the four material stacks. */
public enum Weapon {
    PISTOL("Súng ngắn", "sidearm", 0, 2, 15, 0),
    SABRE("Kiếm", "sabre", 180, 6, 22, 76),
    HAMMER("Búa tạ", "hammer", 540, 12, 55, 94),
    MACHINE("Súng máy", "machine", 780, 2, 7, 0),
    ELECTRIC("Súng điện", "electric_gun", 1100, 8, 31, 0);

    public final String label, icon;
    public final int price, damage, cooldown, reach;
    Weapon(String label, String icon, int price, int damage, int cooldown, int reach) {
        this.label = label; this.icon = "items/" + icon; this.price = price;
        this.damage = damage; this.cooldown = cooldown; this.reach = reach;
    }
    public boolean melee() { return reach > 0; }
}
