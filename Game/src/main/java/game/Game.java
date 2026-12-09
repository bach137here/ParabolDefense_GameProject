package game;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class Game {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Game::openWindow);
    }

    private static void openWindow() {
        JFrame window = new JFrame();
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setTitle("Parabol Defense");

        GamePanel gamePanel = new GamePanel();
        try {
            window.setIconImage(gamePanel.assets.getImage("ui/gate_icon"));
        } catch (RuntimeException ignored) {
            /* keep default icon if resource missing */
        }
        window.add(gamePanel);
        window.pack();
        window.setLocationRelativeTo(null);
        window.setExtendedState(JFrame.MAXIMIZED_BOTH);
        window.setVisible(true);
        gamePanel.requestFocusInWindow();
        gamePanel.openTitleScreen();
        gamePanel.startGameThread();
    }
}
