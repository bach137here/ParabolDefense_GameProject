package entity.workshop_items;

import entity.Entity;
import game.GamePanel;


import java.awt.Rectangle;

public abstract class Items extends Entity{
    public int width;
    public int height;

    public Items(GamePanel gp, int x, int y, int width, int height){
        super(gp);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.solidArea = new Rectangle(0, 0, width, height);
    }
}