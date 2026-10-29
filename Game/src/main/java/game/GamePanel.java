package game;

import entity.Player;
import tile.TileManager;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;          // BONUS 2.6: tam o tile

import java.util.List;         // BONUS 2.6: danh sach o dang chan

import javax.swing.JPanel;


public class GamePanel extends JPanel implements Runnable{
    
    // Setting screen
    public final int originalTileSize = 16;
    public final int scale = 3;  //phong to len 3 lan
    public final int tileSize = originalTileSize * scale;

    // so o vuong moi chieu
    public int maxScreenCol = 16;
    public int maxScreenRow = 12;
    public int screenWidth = tileSize * maxScreenCol;
    public int screenHeight = tileSize * maxScreenRow;

    public KeyHandler keyH = new KeyHandler();
    public Thread gameThread;

    // FPS Setting
    public int FPS = 60;

    // BAI 1: bat/tat che do debug -> ve hitbox do + HP len man hinh cho de test.
    // Khi nop bai (hoac quay video demo) thi doi thanh false cho "sach".
    public boolean debugMode = true;

    public Player player = new Player(this, keyH);
    public TileManager tileM = new TileManager(this);

    // BAI 2: entity nao cung phai hoi cChecker truoc khi buoc sang o moi
    public CollisionChecker cChecker = new CollisionChecker(this);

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

        // TODO 2.10 (BONUS) - bam F1 de bat/tat che do debug:
        //   if(keyH.debugTogglePressed){ debugMode = !debugMode; }
        //   *** Phai dat TRUOC resetOneShotKeys() - vi reset se tra co ve false,
        //       dat sau thi co luon = false -> khong bao gio doc duoc.
        if(keyH.debugTogglePressed){
            debugMode = !debugMode;     // F1: bat <-> tat (de quay video demo khong bi hitbox che)
        }

        // TODO 1.8 - reset cac phim "nhan 1 lan" sau khi da su dung xong trong frame nay
        //   - keyH.resetOneShotKeys();
        //   - Thu xoa/comment dong nay roi giu phim H vai giay -> ban se thay HP tut lien tuc
        //     (vi debugDamagePressed ket o true). Do la ly do phai reset o cuoi frame.
        keyH.resetOneShotKeys();
    }
    public void paintComponent(Graphics g) {

        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D)g; //Graphics2D: extends Graphics but offers more methods to use for 2D Game
        tileM.draw(g2);
        player.paintComponent(g2);

        // TODO 1.9 - ve thong tin debug SAU KHI ve nhan vat (ve sau thi nam tren cung)
        //   - if(debugMode){ player.drawDebugHitbox(g2); }
        //   - Ve HP goc tren trai:
        //     g2.setColor(Color.white);
        //     g2.setFont(g2.getFont().deriveFont(20f));   // khong can import Font
        //     g2.drawString("HP: " + player.hp + "/" + player.maxHp, 10, 25);
        //   - Cau hoi: neu ve HP TRUOC tileM.draw(g2) thi se xay ra chuyen gi? Vi sao?
        if(debugMode){
            // TODO 1.9
            player.drawDebugHitbox(g2);
            g2.setColor(Color.white);
            g2.setFont(g2.getFont().deriveFont(20f));
            g2.drawString("HP: " + player.hp + "/" + player.maxHp, 10, 25);

            // =============================================================================
            // TODO 2.9 - ve "hitbox BONG" (vi tri hitbox se toi o frame sau) + doi mau khi bi chan
            //   1. Vi tri se toi: gx = player.x + Math.round(player.dx * player.speed) + player.solidArea.x
            //                     gy = player.y + Math.round(player.dy * player.speed) + player.solidArea.y
            //      (dung Math.round -> tra ve long, ep ve int khi truyen vao drawRect)
            //   2. Mau: neu player.collisionOn == true -> Color.yellow ; nguoc lai -> Color.cyan
            //   3. Ve vien (khong to dac, de van thay nhan vat): g2.drawRect(gx, gy, w, h)
            //      (dung player.solidArea.width / .height)
            //   Cau hoi 1: khi ban di sat tuong, hitbox bong khac hitbox that the nao?
            //              (tra loi xong ban se hieu vi sao va cham "dung lai" dung 1 pixel truoc tuong)
            //   Cau hoi 2: vi sao khong ve bong bang fillRect? (goi y: no se che mat nhan vat)
            //   BONUS: neu ban da lam BONUS 2.6, hay to mau cac o tile dang chan nguoi choi
            //          -> rat truc quan khi bao ve do an
            // =============================================================================
            // ===== TODO 2.9 - DAP AN THAM KHAO: ve "hitbox BONG" =====
            // Bong = hitbox o VI TRI SE TOI o frame sau (x + dx*speed, y + dy*speed).
            // So sanh bong (vien mau) voi hitbox that (to do mo o drawDebugHitbox):
            //   - Bong TRUNG hitbox that  -> dang dung im (dx = dy = 0)
            //   - Bong DI TRUOC hitbox that -> dang chay; khi bi chan, bong nam DE len tuong
            //     -> do la ly do nhan vat "dung lai truoc tuong 1 khoang" thay vi dan vao tuong.
            int stepX = (int) Math.round(player.dx * player.speed);
            int stepY = (int) Math.round(player.dy * player.speed);
            int gx = player.x + stepX + player.solidArea.x;
            int gy = player.y + stepY + player.solidArea.y;

            // Mau: vang = frame nay bi vat can chan, cyan = di duoc
            g2.setColor(player.collisionOn ? Color.yellow : Color.cyan);
            // drawRect (ve VIEN) chu khong fillRect: to dac se che mat nhan vat
            g2.drawRect(gx, gy, player.solidArea.width, player.solidArea.height);

            // ===== BONUS 2.6: to do cac o tile DANG CHAN nguoi choi =====
            // -> Bao ve do an: thay ro hitbox dang lap vao o nao, khong phai doan.
            List<Point> blocked = cChecker.collidedTiles(player, player.dx * player.speed, player.dy * player.speed);
            g2.setColor(new Color(255, 0, 0, 90));
            for(Point center : blocked){
                g2.fillRect(center.x - tileSize / 2, center.y - tileSize / 2, tileSize, tileSize);
            }
        }

        g2.dispose();
    }
}
