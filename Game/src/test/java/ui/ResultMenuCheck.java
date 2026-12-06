package ui;

import game.GamePanel;
import game.GameState;
import java.awt.Rectangle;

public final class ResultMenuCheck {
    private static void click(GamePanel gp, int index) {
        Rectangle r = GameMenu.row(gp.screenWidth, gp.screenHeight, index, true);
        gp.mouseH.mouseX = (int) r.getCenterX();
        gp.mouseH.mouseY = (int) r.getCenterY();
        gp.mouseH.leftClicked = true;
        gp.update();
    }

    public static void main(String[] args) {
        GamePanel gp = new GamePanel();
        gp.startGameplay();
        gp.gameState = GameState.GAME_OVER;
        click(gp, 0);
        assert gp.gameState == GameState.PLAYING;
        gp.gameState = GameState.GAME_OVER;
        click(gp, 1);
        assert gp.gameState == GameState.TITLE;
        gp.startGameplay();
        gp.gameState = GameState.GAME_OVER;
        gp.keyH.restartPressed = true;
        gp.update();
        assert gp.gameState == GameState.PLAYING;
        gp.gameState = GameState.GAME_OVER;
        gp.keyH.navDownPressed = true;
        gp.update();
        gp.keyH.restartPressed = true;
        gp.update();
        assert gp.gameState == GameState.TITLE;
    }
}
