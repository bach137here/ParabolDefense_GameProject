package game;


import view.Viewport;
import entity.defense.BattleMecha;
import entity.defense.Defense;
import entity.monster.BulletHellBoss;
import entity.monster.CalculusBookBoss;
import entity.monster.ChronosOverlordBoss;
import entity.monster.IceBearBoss;
import entity.monster.Monster;
import entity.monster.TouhouBoss;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * Phòng test nhanh toàn bộ các Boss cùng Chiến Giáp Mecha được trang bị sẵn.
 *
 * <p>Chạy trực tiếp {@link #main(String[])} (hoặc truyền tên preset như {@code TOUHOU_EX},
 * {@code TOUHOU_3P}, {@code CHRONOS}, {@code ICE_BEAR}, {@code BULLET_HELL}, {@code CALCULUS_BOOK})
 * để vào thẳng đấu trường Sandbox có thanh công cụ gọi/đổi Boss chỉ bằng 1 cú click.
 */
public final class BossTestArena {

    enum BossPreset {
        TOUHOU_3P("Touhou (3 Phase)"),
        TOUHOU_EX("Touhou EX (4 Phase)"),
        CHRONOS("Siêu Boss 23:59"),
        ICE_BEAR("Ice Bear"),
        BULLET_HELL("Bullet Hell"),
        CALCULUS_BOOK("Sách Giải Tích");

        public final String label;

        BossPreset(String label) {
            this.label = label;
        }

        public Monster create(GamePanel gp) {
            int spawnX = Viewport.WIDTH + 48;
            return switch (this) {
                case TOUHOU_3P -> new TouhouBoss(gp, spawnX, 210, false);
                case TOUHOU_EX -> new TouhouBoss(gp, spawnX, 210, true);
                case CHRONOS -> new ChronosOverlordBoss(gp, spawnX, 195);
                case ICE_BEAR -> new IceBearBoss(gp, spawnX, 230);
                case BULLET_HELL -> new BulletHellBoss(gp, spawnX, 240);
                case CALCULUS_BOOK -> new CalculusBookBoss(gp, spawnX, 220);
            };
        }

        public static BossPreset fromArg(String arg) {
            if (arg == null || arg.isBlank()) {
                return TOUHOU_EX;
            }
            String normalized = arg.trim().toUpperCase().replace('-', '_');
            for (BossPreset preset : values()) {
                if (preset.name().equals(normalized)) {
                    return preset;
                }
            }
            return TOUHOU_EX;
        }
    }

    private BossTestArena() {
    }

    /** Khởi tạo sẵn đấu trường Sandbox với Mecha đang được lái và Boss được chọn. */
    static GamePanel prepareArena(BossPreset initialPreset) {
        GamePanel gp = new GamePanel();
        gp.setSize(Viewport.WIDTH, Viewport.HEIGHT);
        gp.startGameplay();
        gp.waveManager.setSandboxMode(true);
        gp.player.inventory.clear();
        gp.enableBossTestLock();
        clearArena(gp);
        resetMechaAndPlayer(gp);
        if (initialPreset != null) {
            spawnPreset(gp, initialPreset);
        }
        return gp;
    }

    /** Xóa sạch Boss/quái phụ, FieldAttack và đạn hiện có trên sân. */
    static void clearArena(GamePanel gp) {
        gp.waveManager.clearAll();
        gp.world.projectiles().clear();
    }

    /** Hồi đầy máu Gate/Player/Mecha và tự động đưa Player lên lái Mecha. */
    static BattleMecha resetMechaAndPlayer(GamePanel gp) {
        gp.gate.alive = true;
        gp.gate.hp = gp.gate.maxHp;

        gp.player.alive = true;
        gp.player.hp = gp.player.maxHp;
        gp.player.invincibleCounter = Math.max(gp.player.invincibleCounter, 30);
        if (gp.player.pilotedMecha() != null && !gp.player.pilotedMecha().alive) {
            gp.player.leaveMecha();
        }
        gp.wallet.ensureMinimum(2000);

        BattleMecha mecha = null;
        for (Defense defense : gp.world.defenses()) {
            if (defense instanceof BattleMecha existing && existing.alive) {
                mecha = existing;
                break;
            }
        }
        if (mecha == null) {
            mecha = new BattleMecha(gp, 320, 240);
            gp.world.defenses().add(mecha);
        }
        mecha.refillFull();
        if (!mecha.isPiloted()) {
            mecha.mount(gp.player);
        }
        return mecha;
    }

    /** Dọn sân cũ và triệu hồi ngay một Boss theo preset. */
    static Monster spawnPreset(GamePanel gp, BossPreset preset) {
        clearArena(gp);
        resetMechaAndPlayer(gp);
        Monster boss = preset.create(gp);
        gp.waveManager.spawnMinion(boss);
        return boss;
    }

    public static void main(String[] args) {
        BossPreset initial = BossPreset.fromArg(args.length > 0 ? args[0] : null);
        SwingUtilities.invokeLater(() -> openArenaWindow(initial));
    }

    private static void openArenaWindow(BossPreset initial) {
        JFrame frame = new JFrame("Parabol Defense — Phòng Test Boss");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        GamePanel gp = prepareArena(initial);
        JPanel toolbar = buildToolbar(gp);

        frame.add(toolbar, BorderLayout.NORTH);
        frame.add(gp, BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        gp.requestFocusInWindow();
        gp.startGameThread();
    }

    private static JPanel buildToolbar(GamePanel gp) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        bar.setBackground(new Color(20, 22, 34));

        JLabel title = new JLabel("TEST BOSS (BẤT TỬ):");
        title.setForeground(new Color(245, 200, 86));
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        bar.add(title);

        for (BossPreset preset : BossPreset.values()) {
            JButton btn = createToolButton(preset.label, new Color(46, 54, 82), Color.WHITE);
            btn.addActionListener(e -> {
                synchronized (gp) {
                    spawnPreset(gp, preset);
                }
                gp.requestFocusInWindow();
            });
            bar.add(btn);
        }

        JButton refillBtn = createToolButton("Hồi Full Mecha", new Color(40, 118, 86), Color.WHITE);
        refillBtn.addActionListener(e -> {
            synchronized (gp) {
                resetMechaAndPlayer(gp);
            }
            gp.requestFocusInWindow();
        });
        bar.add(refillBtn);

        JButton clearBtn = createToolButton("Xóa Quái / Đạn", new Color(138, 46, 58), Color.WHITE);
        clearBtn.addActionListener(e -> {
            synchronized (gp) {
                clearArena(gp);
            }
            gp.requestFocusInWindow();
        });
        bar.add(clearBtn);

        return bar;
    }

    private static JButton createToolButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFocusable(false);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        return btn;
    }
}
