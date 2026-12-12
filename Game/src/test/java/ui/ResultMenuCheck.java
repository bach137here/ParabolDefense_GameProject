package ui;


import view.Viewport;
import game.GamePanel;
import game.GameState;
import java.awt.Rectangle;

public final class ResultMenuCheck {
    private static void click(GamePanel gp, int index, boolean result) {
        Rectangle r = GameMenu.row(Viewport.WIDTH, Viewport.HEIGHT, index, result);
        gp.mouseH.mouseX = (int) r.getCenterX();
        gp.mouseH.mouseY = (int) r.getCenterY();
        gp.mouseH.leftClicked = true;
        gp.update();
    }

    private static void verifyPauseLayoutAndClicks(GamePanel gp) {
        Rectangle panel = GameMenu.pausePanel(Viewport.WIDTH, Viewport.HEIGHT);
        Rectangle prev = null;
        for (int i = 0; i < GameMenu.PAUSE_COUNT; i++) {
            Rectangle r = GameMenu.row(Viewport.WIDTH, Viewport.HEIGHT, i, false);
            int leftPad = r.x - panel.x;
            int rightPad = (panel.x + panel.width) - (r.x + r.width);
            assert leftPad == rightPad && leftPad >= 20 : "Pause row " + i + " must be centered horizontally inside panel";
            if (prev != null) {
                assert r.y > prev.y + prev.height : "Pause rows must not overlap";
            } else {
                assert r.y >= panel.y + 80 && r.y <= panel.y + 110 : "First pause row must sit cleanly below title";
            }
            prev = r;
        }
        assert prev != null && prev.y + prev.height + 4 <= panel.y + panel.height - 20
                : "Last pause row and shadow must stay well inside pause panel";

        gp.startGameplay();
        gp.gameState = GameState.PAUSED;
        // Hover over Pause row 2 must move selection highlight to index 2
        Rectangle row0 = GameMenu.row(Viewport.WIDTH, Viewport.HEIGHT, 0, false);
        Rectangle row2 = GameMenu.row(Viewport.WIDTH, Viewport.HEIGHT, 2, false);
        gp.mouseH.mouseX = (int) row0.getCenterX();
        gp.mouseH.mouseY = (int) row0.getCenterY();
        gp.update();
        gp.mouseH.mouseX = (int) row2.getCenterX();
        gp.mouseH.mouseY = (int) row2.getCenterY();
        gp.update();
        gp.keyH.restartPressed = true;
        gp.update();
        assert gp.getTitleScreen().isOptionsOpen() : "Hovering pause row 2 then pressing Enter must activate row 2";
        gp.keyH.escapePressed = true;
        gp.update();
        assert !gp.getTitleScreen().isOptionsOpen() && gp.gameState == GameState.PAUSED;

        click(gp, 0, false);
        assert gp.gameState == GameState.PLAYING : "Pause row 0 must resume gameplay";

        gp.gameState = GameState.PAUSED;
        click(gp, 2, false);
        assert gp.getTitleScreen().isOptionsOpen() : "Pause row 2 must open volume options";
        gp.keyH.escapePressed = true;
        gp.update();
        assert !gp.getTitleScreen().isOptionsOpen() && gp.gameState == GameState.PAUSED;

        click(gp, 3, false);
        assert gp.gameState == GameState.TITLE : "Pause row 3 must return to title";

        // Verify Tutorial 1/8 requires pressing B to open inventory, and 7/8 requires upgrading Pistol
        GamePanel tut = new GamePanel();
        tut.startGameplay();
        tut.tutorial.startForce();
        assert tut.tutorial.getStep() == game.TutorialManager.Step.MOVE_AND_DASH;
        tut.player.x += 40;
        tut.keyH.dodgePressed = true;
        tut.update();
        assert tut.tutorial.getStep() == game.TutorialManager.Step.MOVE_AND_DASH
                : "Step 1/8 must wait for opening inventory with B";
        tut.keyH.inventoryPressed = true;
        tut.update();
        assert tut.items.isInventoryOpen();
        tut.keyH.escapePressed = true;
        tut.update();
        assert !tut.items.isInventoryOpen() && tut.gameState == GameState.PLAYING
                : "ESC must close inventory without pausing";
        tut.update();
        assert tut.tutorial.getStep() == game.TutorialManager.Step.SHOOT
                : "Step 1/8 must advance after move, dash, and opening/closing bag";

        // Verify Tutorial 7/8 requires actually upgrading Pistol from Lv1 to Lv2
        tut.gameState = GameState.WORKSHOP;
        try {
            var stepField = game.TutorialManager.class.getDeclaredField("step");
            stepField.setAccessible(true);
            stepField.set(tut.tutorial, game.TutorialManager.Step.WORKSHOP_ARMORY);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        tut.player.x = 580;
        tut.player.y = 175;
        tut.update(); // triggers ensureStarterPistolUpgradeReady()
        // Open Armory (E) and close without upgrading -> must stay at WORKSHOP_ARMORY
        tut.keyH.interactPressed = true;
        tut.update();
        assert tut.stations.isOpen() : "E near weapon bench must open Armory";
        tut.keyH.navUpPressed = true;
        tut.update();
        assert !tut.stations.isOpen();
        tut.update();
        assert tut.tutorial.getStep() == game.TutorialManager.Step.WORKSHOP_ARMORY
                : "Step 7/8 must not advance until Pistol is upgraded to Lv2";
        // Open Armory (E), upgrade Pistol (E), then close -> must advance to WORKSHOP_FOOD
        tut.keyH.interactPressed = true;
        tut.update();
        assert tut.stations.isOpen();
        tut.keyH.interactPressed = true;
        tut.update();
        assert tut.player.equipment.level(item.weapon.Weapons.PISTOL) == 2
                : "Pressing E on Pistol in Armory during Tutorial 7/8 must upgrade Pistol to Lv2";
        tut.keyH.navUpPressed = true;
        tut.update();
        assert !tut.stations.isOpen();
        tut.update();
        assert tut.tutorial.getStep() == game.TutorialManager.Step.WORKSHOP_FOOD
                : "Step 7/8 must advance to 8/8 after upgrading Pistol and closing Armory";
    }

    public static void main(String[] args) {
        GamePanel gp = new GamePanel();
        verifyPauseLayoutAndClicks(gp);
        gp.startGameplay();
        gp.gameState = GameState.GAME_OVER;
        click(gp, 0, true);
        assert gp.gameState == GameState.PLAYING;
        gp.gameState = GameState.GAME_OVER;
        click(gp, 1, true);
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
