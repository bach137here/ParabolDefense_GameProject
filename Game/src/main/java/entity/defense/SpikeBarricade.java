package entity.defense;



import view.Viewport;
import game.GamePanel;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import item.ItemType;
import entity.monster.Monster;
import java.awt.Graphics2D;

public class SpikeBarricade extends Defense{
    public static final int MAX_HP = 50;
    public static final int COST = 25;
    private int damageReduction = 1;
    private int thornDamage = 1;

    public SpikeBarricade(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST, new Rectangle(4, 14, 40, 30));
    }

    @Override
    public void takeDamage(int amount) {
        if (invincibleCounter > 0 || !alive || amount <= 0) {
            return;
        }
        int mitigatedDamage = Math.max(1, amount - damageReduction);
        super.takeDamage(mitigatedDamage);
    }

    @Override
    public void onDamageBy(Monster monster, int damage) {
        // Khi bị quái đánh, phản dame cho quái
        if (monster != null && monster.alive) {
            monster.takeDamage(thornDamage);
        }
    }

    @Override
    public void draw(Graphics2D g2) {
        String imageKey = ((double) hp / maxHp > 0.5) ? "defense/barricade_1" : "defense/barricade_2";
        // Vẽ hình ảnh của SpikeBarricade
        BufferedImage image = gp.assets.getImage(imageKey);
        g2.drawImage(image, x, y, Viewport.TILE, Viewport.TILE, null);

        // Vẽ thanh máu
        drawHpBar(g2);
    }

    @Override
    public String getDisplayName() {
        return "Hàng rào gai";
    }

    @Override
    public ItemType getItemType() {
        return ItemType.SPIKE_BARRICADE;
    }

    @Override
    protected void onUpgrade() {
        // Nâng cấp SpikeBarricade: tăng giảm sát thương và sát thương phản lại
        if(level == 1){
            maxHp = 60;
            damageReduction = 1;
            thornDamage = 1;
        }
        if(level == 2){
            maxHp = 75;
            damageReduction = 2;
            thornDamage = 2;
        }
        if(level == 3){
            maxHp = 100;
            damageReduction = 3;
            thornDamage = 3;
        }
    }

    @Override
    public String getStatusText() {
        return getDisplayName() + " Lv." + level + " (" + hp + "/" + maxHp + " HP, Giáp -" + damageReduction + ", Phản " + thornDamage + ")";
    }
}
