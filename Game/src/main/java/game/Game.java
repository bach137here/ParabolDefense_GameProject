package game;

import javax.swing.JFrame;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;

public class Game {

    public static void main(String[] args) {
        GraphicsDevice screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        JFrame window = new JFrame();
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(false);
        window.setUndecorated(true);
        window.setTitle("Cổng Parabol");

        GamePanel gamePanel = new GamePanel();
        window.add(gamePanel);
        window.setBounds(screen.getDefaultConfiguration().getBounds());
        window.setVisible(true);
        screen.setFullScreenWindow(window);
        gamePanel.requestFocusInWindow();
        gamePanel.startGameThread();
    }
}
