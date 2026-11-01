package game;

import javax.swing.JFrame;

public class Game {

    public static void main(String[] args) {
        JFrame window = new JFrame();
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(false);
        window.setTitle("Cổng Parabol");

        GamePanel gamePanel = new GamePanel();
        window.add(gamePanel);
        window.setVisible(true);
        window.pack();
        window.setLocationRelativeTo(null);

        gamePanel.startGameThread();
    }
}
