package ui;


import view.Viewport;
import entity.monster.BulletHellBoss;
import entity.monster.CalculusBookBoss;
import entity.monster.ChronosOverlordBoss;
import entity.monster.DeadlineGhost;
import entity.monster.IceBearBoss;
import entity.monster.Monster;
import entity.monster.MonsterType;
import entity.monster.PointFMonster;
import entity.monster.Specialist;
import entity.monster.StandardMonster;
import entity.monster.TouhouBoss;
import game.GamePanel;
import item.Equipment;
import item.ItemType;
import item.weapon.Weapon;
import item.weapon.Weapons;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Cửa sổ riêng biệt (mở bằng phím F2) cho phép người chơi tùy chỉnh và spawn quái / boss / vật phẩm / vũ khí.
 */
public class DebugSpawnWindow extends JFrame {

    @FunctionalInterface
    private interface MonsterFactory {
        Monster create(GamePanel gp, int x, int y);
    }

    private record MonsterPreset(String label, int defaultHp, int defaultSpeed, int defaultAttack, MonsterFactory factory) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record WeaponPreset(Weapon weapon) {
        @Override
        public String toString() {
            return weapon.label + " (Lv." + Equipment.MAX_WEAPON_LEVEL + " Max)";
        }
    }

    private record ItemPreset(String category, ItemType type, boolean material) {
        @Override
        public String toString() {
            return "[" + category + "] " + type.getDisplayName();
        }
    }

    private enum SpawnLocation {
        RANDOM("Ngẫu nhiên (3 hướng Wave)"),
        RIGHT("Cạnh phải (x=mép phải, y=260)"),
        TOP("Hành lang trên (x=560, y=-48)"),
        BOTTOM("Hành lang dưới (x=560, y=mép dưới)"),
        CUSTOM("Tùy chỉnh tọa độ (X, Y)");

        private final String label;

        SpawnLocation(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private enum ItemSpawnMode {
        DIRECT("Thêm thẳng vào túi / thanh nhanh"),
        DROP_ON_GROUND("Rơi ra sân (gần người chơi)");

        private final String label;

        ItemSpawnMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final List<MonsterPreset> MONSTER_PRESETS = List.of(
            presetFromType("Quái - Deadline Ghost", MonsterType.DEADLINE_GHOST, DeadlineGhost::new),
            presetFromType("Quái - Giải tích 1", MonsterType.GIAI_TICH_1, (gp, x, y) -> new StandardMonster(gp, MonsterType.GIAI_TICH_1, x, y)),
            presetFromType("Quái - Giải tích 2", MonsterType.GIAI_TICH_2, (gp, x, y) -> new StandardMonster(gp, MonsterType.GIAI_TICH_2, x, y)),
            presetFromType("Quái - Giải tích 3", MonsterType.GIAI_TICH_3, (gp, x, y) -> new StandardMonster(gp, MonsterType.GIAI_TICH_3, x, y)),
            presetFromType("Quái - Đại số", MonsterType.DAI_SO, (gp, x, y) -> new StandardMonster(gp, MonsterType.DAI_SO, x, y)),
            presetFromType("Quái - Thi giữa kỳ (Midterm)", MonsterType.MIDTERM, (gp, x, y) -> new StandardMonster(gp, MonsterType.MIDTERM, x, y)),
            presetFromType("Quái - Bài tập lớn (BTL)", MonsterType.BTL, (gp, x, y) -> new StandardMonster(gp, MonsterType.BTL, x, y)),
            presetFromType("Quái - Điểm F (Point F)", MonsterType.POINT_F, PointFMonster::new),

            new MonsterPreset("Đặc biệt - Rocket", 11, 2, 1, (gp, x, y) -> new Specialist(gp, Specialist.Role.ROCKET, x, y)),
            new MonsterPreset("Đặc biệt - Corn", 11, 2, 1, (gp, x, y) -> new Specialist(gp, Specialist.Role.CORN, x, y)),
            new MonsterPreset("Đặc biệt - Shield", 16, 2, 1, (gp, x, y) -> new Specialist(gp, Specialist.Role.SHIELD, x, y)),
            new MonsterPreset("Đặc biệt - Miner", 11, 2, 1, (gp, x, y) -> new Specialist(gp, Specialist.Role.MINER, x, y)),
            new MonsterPreset("Đặc biệt - Medic", 9, 2, 1, (gp, x, y) -> new Specialist(gp, Specialist.Role.MEDIC, x, y)),
            new MonsterPreset("Đặc biệt - Pilot", 11, 2, 1, (gp, x, y) -> new Specialist(gp, Specialist.Role.PILOT, x, y)),
            new MonsterPreset("Đặc biệt - Sapper", 16, 2, 2, (gp, x, y) -> new Specialist(gp, Specialist.Role.SAPPER, x, y)),

            new MonsterPreset("Boss - Bullet Hell", 380, 1, 4, BulletHellBoss::new),
            new MonsterPreset("Boss - Ice Bear", 260, 2, 4, IceBearBoss::new),
            new MonsterPreset("Boss - Calculus Book", 1700, 2, 4, CalculusBookBoss::new),
            new MonsterPreset("Boss - Touhou (Thường)", 680, 2, 4, (gp, x, y) -> new TouhouBoss(gp, x, y, false)),
            new MonsterPreset("Boss - Touhou EX (Tím)", 920, 2, 4, (gp, x, y) -> new TouhouBoss(gp, x, y, true)),
            new MonsterPreset("Boss - Chronos Overlord", 1250, 2, 5, ChronosOverlordBoss::new)
    );

    private static final List<ItemPreset> ITEM_PRESETS = List.of(
            // Nguyên liệu
            new ItemPreset("Nguyên liệu", ItemType.PAPER, true),
            new ItemPreset("Nguyên liệu", ItemType.ENERGY_CAN, true),
            new ItemPreset("Nguyên liệu", ItemType.CONCRETE, true),
            new ItemPreset("Nguyên liệu", ItemType.CIRCUIT, true),
            new ItemPreset("Nguyên liệu", ItemType.GRADE_A, true),
            new ItemPreset("Nguyên liệu", ItemType.RED_PEN, true),
            new ItemPreset("Nguyên liệu", ItemType.CALCULUS_HEART, true),
            new ItemPreset("Nguyên liệu", ItemType.BOSS_CORE, true),

            // Công trình phòng thủ
            new ItemPreset("Công trình", ItemType.SANDBAG, false),
            new ItemPreset("Công trình", ItemType.SPIKE_BARRICADE, false),
            new ItemPreset("Công trình", ItemType.AUTOTURRET, false),
            new ItemPreset("Công trình", ItemType.MACHINE_GUN, false),
            new ItemPreset("Công trình", ItemType.SLOW_TOWER, false),
            new ItemPreset("Công trình", ItemType.SNIPER_TOWER, false),
            new ItemPreset("Công trình", ItemType.TESLA_TOWER, false),
            new ItemPreset("Công trình", ItemType.ARTILLERY, false),
            new ItemPreset("Công trình", ItemType.BATTLE_MECHA, false),

            // Tiêu hao
            new ItemPreset("Tiêu hao", ItemType.BUN_BO, false),
            new ItemPreset("Tiêu hao", ItemType.MEDICAL_KIT, false),
            new ItemPreset("Tiêu hao", ItemType.BOMB, false),

            // Trang bị
            new ItemPreset("Trang bị", ItemType.HUST_HEART, false),
            new ItemPreset("Trang bị", ItemType.SPELLBOOK, false),
            new ItemPreset("Trang bị", ItemType.COMPANION, false),
            new ItemPreset("Trang bị", ItemType.AUTO_CARD, false),
            new ItemPreset("Trang bị", ItemType.GATE_UPGRADE, false),
            new ItemPreset("Trang bị", ItemType.HUST_ARMOR, false),
            new ItemPreset("Trang bị", ItemType.BACKPACK, false)
    );

    private static MonsterPreset presetFromType(String label, MonsterType type, MonsterFactory factory) {
        return new MonsterPreset(label, type.getMaxHp(), type.getSpeed(), type.getAttackPower(), factory);
    }

    private final GamePanel gp;
    private final JComboBox<MonsterPreset> monsterCombo;
    private final JSpinner countSpinner;
    private final JCheckBox overrideStatsCheck;
    private final JSpinner hpSpinner;
    private final JSpinner speedSpinner;
    private final JSpinner attackSpinner;
    private final JComboBox<SpawnLocation> locationCombo;
    private final JSpinner customXSpinner;
    private final JSpinner customYSpinner;
    private final JCheckBox disableNormalSpawnsCheck;

    private final JComboBox<WeaponPreset> weaponCombo;
    private final JComboBox<ItemPreset> itemCombo;
    private final JSpinner itemCountSpinner;
    private final JComboBox<ItemSpawnMode> itemModeCombo;

    private final JLabel statusLabel;
    private boolean positionedOnce = false;

    public DebugSpawnWindow(GamePanel gp) {
        super("Spawn Quái & Vật Phẩm (F2)");
        this.gp = gp;

        setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
        setAlwaysOnTop(true);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel header = new JLabel("BẢNG SPAWN TÙY CHỈNH (F2)");
        header.setFont(header.getFont().deriveFont(Font.BOLD, 14f));
        root.add(header, BorderLayout.NORTH);

        monsterCombo = new JComboBox<>(MONSTER_PRESETS.toArray(MonsterPreset[]::new));
        countSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 50, 1));
        overrideStatsCheck = new JCheckBox("Tùy chỉnh chỉ số (HP / Tốc độ / Sát thương)");
        hpSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 100000, 10));
        speedSpinner = new JSpinner(new SpinnerNumberModel(3, 0, 20, 1));
        attackSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 1000, 1));
        locationCombo = new JComboBox<>(SpawnLocation.values());
        customXSpinner = new JSpinner(new SpinnerNumberModel(Viewport.WIDTH + 48, -200, Viewport.WIDTH + 300, 10));
        customYSpinner = new JSpinner(new SpinnerNumberModel(260, -200, Viewport.HEIGHT + 200, 10));
        disableNormalSpawnsCheck = new JCheckBox("Tắt tự động spawn quái theo Wave");

        weaponCombo = new JComboBox<>(Weapons.CATALOG.stream().map(WeaponPreset::new).toArray(WeaponPreset[]::new));
        itemCombo = new JComboBox<>(ITEM_PRESETS.toArray(ItemPreset[]::new));
        itemCountSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        itemModeCombo = new JComboBox<>(ItemSpawnMode.values());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Spawn Quái", buildMonsterTab());
        tabs.addTab("Vật Phẩm & Vũ Khí", buildItemTab());
        root.add(tabs, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        JPanel sharedActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        JButton focusGameBtn = new JButton("Về game");
        focusGameBtn.addActionListener(e -> gp.requestFocusInWindow());
        sharedActions.add(focusGameBtn);
        footer.add(sharedActions);
        footer.add(Box.createRigidArea(new Dimension(0, 4)));

        statusLabel = new JLabel("Nhấn F2 để mở/ẩn cửa sổ này.");
        statusLabel.setForeground(new Color(60, 80, 110));
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);
        footer.add(statusLabel);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        pack();

        syncPresetDefaults();
        updateStatInputsEnabled();
        updateCoordinateInputsEnabled();
    }

    private JPanel buildMonsterTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 6, 4, 6));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = defaultGbc();
        int row = 0;
        addRow(form, gbc, row++, "Loại quái / Boss:", monsterCombo);
        addRow(form, gbc, row++, "Số lượng:", countSpinner);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        form.add(overrideStatsCheck, gbc);
        gbc.gridwidth = 1;

        addRow(form, gbc, row++, "Máu (HP):", hpSpinner);
        addRow(form, gbc, row++, "Tốc độ:", speedSpinner);
        addRow(form, gbc, row++, "Sát thương:", attackSpinner);
        addRow(form, gbc, row++, "Vị trí spawn:", locationCombo);
        addRow(form, gbc, row++, "Tọa độ X:", customXSpinner);
        addRow(form, gbc, row++, "Tọa độ Y:", customYSpinner);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        form.add(disableNormalSpawnsCheck, gbc);
        panel.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        JButton spawnBtn = new JButton("Spawn Quái");
        spawnBtn.setFont(spawnBtn.getFont().deriveFont(Font.BOLD));
        JButton clearBtn = new JButton("Xóa hết quái");
        buttons.add(spawnBtn);
        buttons.add(clearBtn);
        panel.add(buttons, BorderLayout.SOUTH);

        monsterCombo.addActionListener(e -> syncPresetDefaults());
        overrideStatsCheck.addActionListener(e -> updateStatInputsEnabled());
        locationCombo.addActionListener(e -> updateCoordinateInputsEnabled());
        disableNormalSpawnsCheck.addActionListener(e -> {
            boolean disabled = disableNormalSpawnsCheck.isSelected();
            gp.enqueueDebugAction(() -> gp.waveManager.setNormalSpawnsDisabled(disabled));
            setStatus(disabled ? "Đã tắt spawn quái wave thường." : "Đã bật lại spawn quái wave thường.");
        });
        spawnBtn.addActionListener(e -> triggerMonsterSpawn());
        clearBtn.addActionListener(e -> {
            gp.enqueueDebugAction(() -> gp.waveManager.clearAll());
            setStatus("Đã xóa toàn bộ quái và đòn tấn công trên sân.");
        });
        return panel;
    }

    private JPanel buildItemTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 6, 4, 6));

        JPanel sections = new JPanel();
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));

        // Phần 1: Vũ khí (Level Max)
        JPanel weaponBox = new JPanel(new GridBagLayout());
        weaponBox.setBorder(BorderFactory.createTitledBorder("Vũ khí (tự động Level Max " + Equipment.MAX_WEAPON_LEVEL + ")"));
        GridBagConstraints wgbc = defaultGbc();
        addRow(weaponBox, wgbc, 0, "Chọn vũ khí:", weaponCombo);

        JPanel weaponBtns = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        JButton spawnWeaponBtn = new JButton("Spawn Vũ Khí (Max Lv)");
        spawnWeaponBtn.setFont(spawnWeaponBtn.getFont().deriveFont(Font.BOLD));
        JButton maxAllWeaponsBtn = new JButton("Max tất cả vũ khí");
        weaponBtns.add(spawnWeaponBtn);
        weaponBtns.add(maxAllWeaponsBtn);
        wgbc.gridx = 0;
        wgbc.gridy = 1;
        wgbc.gridwidth = 2;
        weaponBox.add(weaponBtns, wgbc);
        sections.add(weaponBox);

        sections.add(Box.createRigidArea(new Dimension(0, 8)));

        // Phần 2: Vật phẩm / Công trình / Trang bị / Nguyên liệu
        JPanel itemBox = new JPanel(new GridBagLayout());
        itemBox.setBorder(BorderFactory.createTitledBorder("Vật phẩm / Trang bị / Công trình / Nguyên liệu"));
        GridBagConstraints igbc = defaultGbc();
        int row = 0;
        addRow(itemBox, igbc, row++, "Chọn vật phẩm:", itemCombo);
        addRow(itemBox, igbc, row++, "Số lượng:", itemCountSpinner);
        addRow(itemBox, igbc, row++, "Cách nhận:", itemModeCombo);

        JPanel itemBtns = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        JButton spawnItemBtn = new JButton("Spawn Vật Phẩm");
        spawnItemBtn.setFont(spawnItemBtn.getFont().deriveFont(Font.BOLD));
        JButton addCoinsBtn = new JButton("+1000 Xu");
        itemBtns.add(spawnItemBtn);
        itemBtns.add(addCoinsBtn);
        igbc.gridx = 0;
        igbc.gridy = row;
        igbc.gridwidth = 2;
        itemBox.add(itemBtns, igbc);
        sections.add(itemBox);

        panel.add(sections, BorderLayout.CENTER);

        spawnWeaponBtn.addActionListener(e -> triggerWeaponSpawn());
        maxAllWeaponsBtn.addActionListener(e -> triggerMaxAllWeapons());
        spawnItemBtn.addActionListener(e -> triggerItemSpawn());
        addCoinsBtn.addActionListener(e -> {
            gp.enqueueDebugAction(() -> gp.wallet.add(1000));
            setStatus("Đã cộng +1000 Xu.");
        });

        return panel;
    }

    private static GridBagConstraints defaultGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        return gbc;
    }

    private static void addRow(JPanel panel, GridBagConstraints gbc, int row, String label, Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void syncPresetDefaults() {
        MonsterPreset preset = (MonsterPreset) monsterCombo.getSelectedItem();
        if (preset == null) return;
        hpSpinner.setValue(preset.defaultHp());
        speedSpinner.setValue(preset.defaultSpeed());
        attackSpinner.setValue(preset.defaultAttack());
    }

    private void updateStatInputsEnabled() {
        boolean enabled = overrideStatsCheck.isSelected();
        hpSpinner.setEnabled(enabled);
        speedSpinner.setEnabled(enabled);
        attackSpinner.setEnabled(enabled);
    }

    private void updateCoordinateInputsEnabled() {
        boolean custom = locationCombo.getSelectedItem() == SpawnLocation.CUSTOM;
        customXSpinner.setEnabled(custom);
        customYSpinner.setEnabled(custom);
    }

    private void triggerMonsterSpawn() {
        MonsterPreset preset = (MonsterPreset) monsterCombo.getSelectedItem();
        if (preset == null) return;
        int count = ((Number) countSpinner.getValue()).intValue();
        boolean overrideStats = overrideStatsCheck.isSelected();
        int customHp = ((Number) hpSpinner.getValue()).intValue();
        int customSpeed = ((Number) speedSpinner.getValue()).intValue();
        int customAttack = ((Number) attackSpinner.getValue()).intValue();
        SpawnLocation location = (SpawnLocation) locationCombo.getSelectedItem();
        int customX = ((Number) customXSpinner.getValue()).intValue();
        int customY = ((Number) customYSpinner.getValue()).intValue();

        gp.enqueueDebugAction(() -> {
            for (int i = 0; i < count; i++) {
                int[] pos = resolveSpawnPos(location, customX, customY, i);
                Monster monster = preset.factory().create(gp, pos[0], pos[1]);
                if (overrideStats) {
                    monster.maxHp = Math.max(1, customHp);
                    monster.hp = monster.maxHp;
                    monster.speed = Math.max(0, customSpeed);
                    monster.attackPower = Math.max(0, customAttack);
                }
                gp.waveManager.spawnMinion(monster);
            }
        });
        setStatus("Đã spawn " + count + "x " + preset.label() + ".");
    }

    private void triggerWeaponSpawn() {
        WeaponPreset preset = (WeaponPreset) weaponCombo.getSelectedItem();
        if (preset == null) return;
        Weapon weapon = preset.weapon();
        gp.enqueueDebugAction(() -> {
            boolean ok = gp.player.equipment.acquireMaxLevel(weapon);
            String msg = ok
                    ? "Đã spawn " + weapon.label + " (Lv." + Equipment.MAX_WEAPON_LEVEL + " Max)."
                    : "Thanh nhanh đã đầy (6 ô), không thể thêm " + weapon.label + ".";
            SwingUtilities.invokeLater(() -> setStatus(msg));
        });
    }

    private void triggerMaxAllWeapons() {
        gp.enqueueDebugAction(() -> {
            int upgraded = 0;
            for (Weapon w : Weapons.CATALOG) {
                if (gp.player.equipment.acquireMaxLevel(w)) {
                    upgraded++;
                }
            }
            int total = Weapons.CATALOG.size();
            String msg = upgraded == total
                    ? "Đã mở khóa & nâng Max Lv." + Equipment.MAX_WEAPON_LEVEL + " toàn bộ vũ khí!"
                    : "Đã nâng Max " + upgraded + "/" + total + " vũ khí (thanh nhanh đầy).";
            SwingUtilities.invokeLater(() -> setStatus(msg));
        });
    }

    private void triggerItemSpawn() {
        ItemPreset preset = (ItemPreset) itemCombo.getSelectedItem();
        if (preset == null) return;
        int count = ((Number) itemCountSpinner.getValue()).intValue();
        ItemSpawnMode mode = (ItemSpawnMode) itemModeCombo.getSelectedItem();

        gp.enqueueDebugAction(() -> {
            if (mode == ItemSpawnMode.DROP_ON_GROUND) {
                int dropX = Math.clamp(gp.player.x + 28, 32, Viewport.WIDTH - 48);
                int dropY = Math.clamp(gp.player.y, 32, Viewport.HEIGHT - 48);
                for (int i = 0; i < count; i++) {
                    gp.items.spawn(preset.type(), dropX, dropY);
                }
                SwingUtilities.invokeLater(() -> setStatus("Đã thả " + count + "x " + preset.type().getDisplayName() + " ra sân."));
                return;
            }

            if (preset.material()) {
                int added = 0;
                for (int i = 0; i < count; i++) {
                    if (gp.player.inventory.add(preset.type(), 1)) {
                        added++;
                    } else {
                        break;
                    }
                }
                int finalAdded = added;
                String msg = finalAdded == count
                        ? "Đã thêm " + count + "x " + preset.type().getDisplayName() + " vào túi đồ."
                        : "Túi đồ đầy! Đã thêm " + finalAdded + "/" + count + "x " + preset.type().getDisplayName() + ".";
                SwingUtilities.invokeLater(() -> setStatus(msg));
            } else {
                boolean ok = gp.player.equipment.addQuickItem(preset.type(), count);
                String msg = ok
                        ? "Đã thêm " + count + "x " + preset.type().getDisplayName() + " vào thanh nhanh."
                        : "Thanh nhanh đã đầy (6 ô), không thể thêm " + preset.type().getDisplayName() + ".";
                SwingUtilities.invokeLater(() -> setStatus(msg));
            }
        });
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    private int[] resolveSpawnPos(SpawnLocation location, int customX, int customY, int index) {
        if (location == null) location = SpawnLocation.RANDOM;
        int spread = (index % 5) * 18 - 36;
        return switch (location) {
            case RIGHT -> new int[]{Viewport.WIDTH + 48, Math.clamp(260 + spread, 180, 380)};
            case TOP -> new int[]{560 + spread, -48};
            case BOTTOM -> new int[]{560 + spread, Viewport.HEIGHT + 48};
            case CUSTOM -> new int[]{customX, customY};
            case RANDOM -> {
                ThreadLocalRandom rng = ThreadLocalRandom.current();
                int dir = rng.nextInt(4);
                yield switch (dir) {
                    case 0, 1 -> new int[]{Viewport.WIDTH + 48, 210 + rng.nextInt(130)};
                    case 2 -> new int[]{530 + rng.nextInt(80), -48};
                    default -> new int[]{530 + rng.nextInt(80), Viewport.HEIGHT + 48};
                };
            }
        };
    }

    /** Đồng bộ trạng thái checkbox và hiển thị cửa sổ ở vị trí thuận tiện. */
    public void openWindow() {
        disableNormalSpawnsCheck.setSelected(gp.waveManager.isNormalSpawnsDisabled());
        if (!positionedOnce) {
            positionedOnce = true;
            Window owner = SwingUtilities.getWindowAncestor(gp);
            if (owner != null) {
                int x = Math.max(20, owner.getX() + owner.getWidth() - getWidth() - 24);
                int y = Math.max(20, owner.getY() + 60);
                setLocation(x, y);
            } else {
                setLocationByPlatform(true);
            }
        }
        setVisible(true);
        toFront();
    }
}
