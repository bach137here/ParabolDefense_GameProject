package game;

import entity.Player;
import tile.TileManager;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JPanel;


public class GamePanel extends JPanel implements Runnable{
    
    // Setting screen
    final int originalTileSize = 16;
    final int scale = 3;  //phong to len 3 lan
    public final int tileSize = originalTileSize * scale;

    // so o vuong moi chieu
    final int maxScreenCol = 16;
    final int maxScreenRow = 12;
    final int screenWidth = tileSize * maxScreenCol;
    final int screenHeight = tileSize * maxScreenRow;

    KeyHandler keyH = new KeyHandler();
    Thread gameThread;

    // FPS Setting
    int FPS = 60;

    Player player = new Player(this, keyH);
    TileManager tileM = new TileManager(this);

    public GamePanel() {

        this.setPreferredSize(new Dimension(screenWidth, screenHeight));
        this.setBackground(Color.black);
        this.setDoubleBuffered(true);
        this.addKeyListener(keyH);
        this.setFocusable(true);
    }

    public void startGameThread(){

        player.setDefaultValue();
        gameThread = new Thread(this);
        gameThread.start();
        //System.out.println("started");
    }

    @Override
    public void run() {

        // Implement FPS
        double paintInterval = 1000000000 / FPS;
        double delta = 0;
        long lastTime = System.nanoTime();
        long currentTime;

        while(gameThread != null){

            currentTime = System.nanoTime();

            delta += (currentTime - lastTime) / paintInterval;
            lastTime = currentTime;

            if(delta >= 1){
                update();
                repaint(); //call paintComponent() method
                delta--;
            }

            // Wait a bit so the loop doesn't spin at 100% CPU.
            // This is what makes the FPS limiter actually cap at 60 FPS.
            try{
                Thread.sleep(1000 / FPS);
            }catch(InterruptedException e){
                e.printStackTrace();
            }
        }

    }

    public void update() {
        //Goc toa do o goc tren ben trai
        player.update();
    }
    public void paintComponent(Graphics g) {

        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D)g; //Graphics2D: extends Graphics but offers more methods to use for 2D Game
        tileM.draw(g2);
        player.paintComponent(g2);
        g2.dispose();
    }
}
