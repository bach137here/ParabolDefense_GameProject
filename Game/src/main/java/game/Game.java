/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package game;

import javax.swing.JFrame;

/**
 *
 * @author Bach Phan
 */
public class Game {

    public static void main(String[] args) {
        //tao mot cai window
        JFrame window = new JFrame();
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(false);
        window.setTitle("Game Project OOP xin xo nhat the gioi");

        //tao va them do hoa game vao,
        GamePanel gamePanel = new GamePanel();
        window.add(gamePanel);
        window.setVisible(true);
        window.pack();
        window.setLocationRelativeTo(null);

        //bat dau game thread
        gamePanel.startGameThread();
    }
}
