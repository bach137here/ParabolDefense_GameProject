package tile;

import game.Game;
import game.GamePanel;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class TileManager {

    GamePanel gp;
    Tile[] tiles;

    public TileManager(GamePanel gp){

        this.gp = gp;
        tiles = new Tile[10]; // so loai tile
        getTileImages();

    }
    public void getTileImages(){

        try{

            tiles[0] = new Tile();
            tiles[0].image = ImageIO.read(getClass().getResourceAsStream("/tiles/nen_gach.png"));

            tiles[1] = new Tile();
            tiles[1].image = ImageIO.read(getClass().getResourceAsStream("/tiles/co.png"));

        }catch(IOException e){
            e.printStackTrace();
        }
    }
    public void draw(Graphics2D g2){

        g2.drawImage(tiles[0].image, 0, 0, gp.tileSize, gp.tileSize, null);
    }
}
