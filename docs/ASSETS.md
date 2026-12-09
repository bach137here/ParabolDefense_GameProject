# Danh sách Asset dự án Cổng Parabol

Tài liệu mô tả toàn bộ tài nguyên đồ hoạ pixel-art và âm thanh retro trong `Game/src/main/resources/`, xuất ở độ phân giải chuẩn `tileSize = 48` (`48x48` px theo [docs/KE-HOACH.md](KE-HOACH.md)). Bộ **Asset 1** (`monster/`, `projectile/`, `defense/`, `effects/`) đã được nâng cấp lên pixel-art chi tiết lưới `24x24` scale ×2 (`48x48`) và Boss lưới `48x48` scale ×2 (`96x96`), đồng bộ mật độ pixel với `player/` và `gate/`.

## 1. Quy ước kích thước và tỉ lệ vẽ

| Loại | Kích thước file PNG | Kích thước vẽ | Ghi chú |
|---|---:|---:|---|
| Tile, Quái thường, Defense, Projectile, Item, Effect, UI icon | `48x48` | `48x48` (`1×1` tile) | Projectile/DroppedItem có thể vẽ `24x24` hoặc `32x32` tuỳ hitbox |
| Boss (`BulletHellBoss`) | `96x96` | `96x96` (`2×2` tile) | Có 4 hướng × 2 frame |
| Cổng Parabol (`ParabolGate`) | `96x288` | `96x288` (`2×6` tile) | Đặt ở cạnh trái map (`col 0..1`, `row 3..8`) |
| UI Slot | `72x72` | `48x48` / `72x72` | Dùng cho túi đồ và hotbar |
| UI Panel | `144x144` | Scale hoặc 9-slice | Khung gỗ/giấy da cho HUD và Xưởng |

---

## 2. Danh mục file Asset chi tiết

### 2.1. Quái vật (`monster/`) — 72 file

| Thực thể | File (`resources/monster/...`) | Kích thước | Mô tả |
|---|---|---:|---|
| Quái Giải tích I | `giaitich1_up_1.png`, `giaitich1_up_2.png`, `giaitich1_down_1.png`, `giaitich1_down_2.png`, `giaitich1_left_1.png`, `giaitich1_left_2.png`, `giaitich1_right_1.png`, `giaitich1_right_2.png` | `48x48` | Quái giáo trình bìa xanh dương nhạt, vệt sáng chéo, logo Bách Khoa, nhai trang giấy |
| Quái Giải tích II | `giaitich2_up_1.png`, `giaitich2_up_2.png`, `giaitich2_down_1.png`, `giaitich2_down_2.png`, `giaitich2_left_1.png`, `giaitich2_left_2.png`, `giaitich2_right_1.png`, `giaitich2_right_2.png` | `48x48` | Quái giáo trình bìa xanh đậm, chữ vàng + hình mặt cong 3D |
| Quái Giải tích III | `giaitich3_up_1.png`, `giaitich3_up_2.png`, `giaitich3_down_1.png`, `giaitich3_down_2.png`, `giaitich3_left_1.png`, `giaitich3_left_2.png`, `giaitich3_right_1.png`, `giaitich3_right_2.png` | `48x48` | Quái giáo trình bìa cam-nâu, chữ vàng chanh + đồ thị vi phân |
| Quái Đại số | `daiso_up_1.png`, `daiso_up_2.png`, `daiso_down_1.png`, `daiso_down_2.png`, `daiso_left_1.png`, `daiso_left_2.png`, `daiso_right_1.png`, `daiso_right_2.png` | `48x48` | Quái giáo trình bìa nâu đồng, sóng hạt vàng + mặt yên ngựa 3D |
| Deadline Ghost | `ghost_up_1.png`, `ghost_up_2.png`, `ghost_down_1.png`, `ghost_down_2.png`, `ghost_left_1.png`, `ghost_left_2.png`, `ghost_right_1.png`, `ghost_right_2.png` | `48x48` | Hồn ma Deadline trắng xanh mang hào quang báo động đỏ `!` và vệt giấy nhớ |
| Point F Monster | `pointf_up_1.png`, `pointf_up_2.png`, `pointf_down_1.png`, `pointf_down_2.png`, `pointf_left_1.png`, `pointf_left_2.png`, `pointf_right_1.png`, `pointf_right_2.png` | `48x48` | Quái Điểm F mực đỏ có sừng, chữ `F` trắng trước ngực, răng nanh |
| Quái Thi Giữa Kì | `midterm_up_1.png`, `midterm_up_2.png`, `midterm_down_1.png`, `midterm_down_2.png`, `midterm_left_1.png`, `midterm_left_2.png`, `midterm_right_1.png`, `midterm_right_2.png` | `48x48` | Tờ đề Thi Giữa Kì viền xanh, dấu gạch đỏ `X`, cầm bút chì chiến đấu |
| Quái Bài Tập Lớn | `btl_up_1.png`, `btl_up_2.png`, `btl_down_1.png`, `btl_down_2.png`, `btl_left_1.png`, `btl_left_2.png`, `btl_right_1.png`, `btl_right_2.png` | `48x48` | Tập hồ sơ Bài Tập Lớn bìa đỏ dày cộp nhồi đầy giấy báo cáo |
| Trùm Thi Cuối Kì (`BulletHellBoss`) | `boss_up_1.png`, `boss_up_2.png`, `boss_down_1.png`, `boss_down_2.png`, `boss_left_1.png`, `boss_left_2.png`, `boss_right_1.png`, `boss_right_2.png` | `96x96` | Trùm Cuối Kì mặc áo thụng, đội mũ cử nhân có sừng vàng, ngực chữ `F` lửa, cầm bút đỏ & đề thi bay quanh |

### 2.2. Cổng Parabol (`gate/`) — 3 file

| File (`resources/gate/...`) | Kích thước | Trạng thái HP đề xuất |
|---|---:|---|
| `parabol_gate.png` | `96x288` | Nguyên vẹn (`HP > 50%`) |
| `parabol_gate_damaged.png` | `96x288` | Nứt vỡ vừa (`25% < HP <= 50%`) |
| `parabol_gate_critical.png` | `96x288` | Nguy kịch, cháy xém và có tia lửa (`HP <= 25%`) |

### 2.3. Công trình phòng thủ (`defense/`) — 18 file

| Thực thể | File (`resources/defense/...`) | Kích thước | Mô tả |
|---|---|---:|---|
| Sandbag | `sandbag_1.png`, `sandbag_2.png` | `48x48` | Chướng ngại vật bao cát kẹp sách giáo trình (`_1` nguyên vẹn, `_2` rách bung cát & giấy) |
| AutoTurret | `turret_up_1.png`, `turret_up_2.png`, `turret_down_1.png`, `turret_down_2.png`, `turret_left_1.png`, `turret_left_2.png`, `turret_right_1.png`, `turret_right_2.png` | `48x48` | Tháp pháo DIY sinh viên màu xanh-bạc có màn hình radar (`_1` chờ, `_2` bắn lửa) |
| Barricade (mở rộng) | `barricade_1.png`, `barricade_2.png` | `48x48` | Tường bê tông vạch vàng-đen có gai thép trên đỉnh (`_1` nguyên vẹn, `_2` nứt lộ cốt thép) |
| SlowTower (mở rộng) | `slow_tower_1.png`, `slow_tower_2.png` | `48x48` | Tháp cà phê đá làm chậm quái bằng tinh thể băng (`_1` chờ, `_2` phát xung băng) |
| TeslaTower (mở rộng) | `tesla_tower_1.png`, `tesla_tower_2.png` | `48x48` | Tháp cuộn dây đồng phóng điện AOE (`_1` tích điện, `_2` phóng tia sét) |
| SniperTower (mở rộng) | `sniper_tower_1.png`, `sniper_tower_2.png` | `48x48` | Tháp bắn tỉa Casio nòng dài có ống ngắm laser đỏ (`_1` chờ, `_2` khai hỏa) |

### 2.4. Đạn (`projectile/`) — 11 file

| Loại đạn | File (`resources/projectile/...`) | Kích thước | Dùng cho |
|---|---|---:|---|
| Đạn cơ bản | `player_bullet_1.png`, `player_bullet_2.png` | `48x48` | Đạn năng lượng xanh của người chơi |
| Máy bay giấy phép thuật | `paper_shot_1.png`, `paper_shot_2.png` | `48x48` | Máy bay giấy phát sáng của **Sổ tay ma thuật** & **PointFMonster** |
| Đạn điện | `electric_bullet_1.png`, `electric_bullet_2.png` | `48x48` | Đạn tia sét của **Súng điện tử** & **TeslaTower** |
| Đạn băng (mở rộng) | `ice_shot_1.png`, `ice_shot_2.png` | `48x48` | Viên đá lạnh làm chậm của **SlowTower** |
| Đạn tháp pháo | `turret_bullet.png` | `48x48` | Phi tiêu bút bi xanh của **AutoTurret** |
| Đạn Trùm Cuối Kì | `boss_bullet_1.png`, `boss_bullet_2.png` | `48x48` | Quả cầu lửa chữ `F` của **BulletHellBoss** |

### 2.5. Vật phẩm & Trang bị (`items/`) — 19 file

| Nhóm | File (`resources/items/...`) | Kích thước | Ánh xạ trong game |
|---|---|---:|---|
| Nguyên liệu (`ItemType`) | `paper.png` | `48x48` | `PAPER` (Giấy nháp) |
| Nguyên liệu (`ItemType`) | `energy_can.png` | `48x48` | `ENERGY_CAN` (Lon nước tăng lực) |
| Nguyên liệu (`ItemType`) | `concrete.png` | `48x48` | `CONCRETE` (Mảnh bê tông) |
| Nguyên liệu (`ItemType`) | `circuit.png` | `48x48` | `CIRCUIT` (Linh kiện điện tử) |
| Tiền tệ | `coin.png` | `48x48` | Biểu tượng điểm trong kho vũ khí |
| Đồ craft (`Workshop`) | `magic_notebook.png` | `48x48` | Sổ tay ma thuật |
| Đồ craft (`Workshop`) | `reinforced_backpack.png` | `48x48` | Balo gia cố |
| Đồ craft (`Workshop`) | `gate_upgrade.png` | `48x48` | Nâng cấp cổng |
| Đồ craft (`Workshop`) | `electric_gun.png` | `48x48` | Súng điện tử |
| Biểu tượng Shop | `sandbag_icon.png`, `turret_icon.png` | `48x48` | Bao cát, Súng máy tự động trong `ShopScreen` |
| Biểu tượng mở rộng | `barricade_icon.png`, `slow_tower_icon.png`, `tesla_tower_icon.png`, `sniper_tower_icon.png` | `48x48` | 4 công trình phòng thủ mở rộng |

### 2.6. Hiệu ứng (`effects/`) — 11 file

| Hiệu ứng | File (`resources/effects/...`) | Kích thước |
|---|---|---:|
| Trúng đạn | `hit_1.png`, `hit_2.png`, `hit_3.png` | `48x48` |
| Nổ / Quái chết | `explosion_1.png`, `explosion_2.png`, `explosion_3.png`, `explosion_4.png` | `48x48` |
| Chớp đầu nòng | `muzzle_1.png`, `muzzle_2.png` | `48x48` |
| Lấp lánh nhặt/craft | `sparkle_1.png`, `sparkle_2.png` | `48x48` |

### 2.7. Giao diện (`ui/`) — 23 file

| File (`resources/ui/...`) | Kích thước | Công dụng |
|---|---:|---|
| `heart_full.png`, `heart_half.png`, `heart_empty.png` | `48x48` | Thanh HP người chơi |
| `shield.png`, `energy.png`, `coin.png`, `gate_icon.png` | `48x48` | Icon giáp, năng lượng/tốc độ bắn, coin, HP cổng |
| `gpa_icon.png`, `clock_icon.png` | `48x48` | Icon mũ cử nhân GPA và đồng hồ báo thức Deadline trên HUD |
| `upgrade_icon.png`, `repair_icon.png`, `slow_status.png` | `48x48` | Icon nâng cấp, sửa chữa công trình và trạng thái làm chậm quái |
| `pause_btn.png`, `play_btn.png` | `48x48` | Nút tạm dừng / tiếp tục trên HUD |
| `key_e.png`, `key_tab.png`, `key_esc.png` | `48x48` | Gợi ý phím bấm (`E`, `TAB`, `ESC`) |
| `arrow_right.png`, `workshop_icon.png`, `shop_icon.png` | `48x48` | Giao diện Xưởng và Shop |
| `slot.png`, `slot_selected.png` | `72x72` | Ô chứa vật phẩm thường và ô đang chọn |
| `panel_bg.png` | `144x144` | Khung nền bảng gỗ/giấy da cho HUD, Xưởng, Shop |

### 2.8. Tile map (`tiles/` và `maps/`)

| File (`resources/tiles/...`) | Kích thước | Vai trò |
|---|---:|---|
| `pavement.png`, `pavement_alt.png`, `pavement_cracked.png` | `48x48` | Nền sân gạch xám khu vực chiến đấu |
| `grass.png`, `grass_flower.png` | `48x48` | Cỏ xanh và cỏ có hoa trang trí |
| `wall.png`, `bush.png` | `48x48` | Tường gạch và bụi cây chặn đường (`collision = true`) |
| `bench_left.png`, `bench_right.png` | `48x48` | Ghế đá/gỗ 2 ô ở viền sân trường |
| `road.png`, `curb.png` | `48x48` | Mặt đường nhựa và bó vỉa hè cạnh Cổng Parabol |
| `workshop_floor.png` | `48x48` | Sàn gỗ ấm bên trong màn hình Xưởng |
| `co.png` (`32x32`), `nen_gach.png` (`250x250`) | Cũ | Giữ nguyên cho `maps/world01.txt` hiện tại |

#### Bảng mã Tile cho `maps/campus01.txt` (`16×12`)

| Mã | Tile | Collision đề xuất |
|---:|---|---|
| `0` | `/tiles/pavement.png` | `false` |
| `1` | `/tiles/wall.png` | `true` |
| `2` | `/tiles/grass.png` | `false` |
| `3` | `/tiles/bush.png` | `true` |
| `4` | `/tiles/road.png` | `false` |
| `5` | `/tiles/curb.png` | `false` |
| `6` | `/tiles/pavement_cracked.png` | `false` |
| `7` | `/tiles/bench_left.png` | `true` |
| `8` | `/tiles/bench_right.png` | `true` |
| `9` | `/tiles/grass_flower.png` | `false` |

> Lưu ý: `maps/campus01.txt` chừa lối trống ở cả 4 cạnh bản đồ để `SpawnPoint` thả quái từ cả 4 hướng.

### 2.9. Người chơi (`player/` — giữ nguyên)

- `player_up_1.png`, `player_up_2.png`, `player_down_1.png`, `player_down_2.png`, `player_left_1.png`, `player_left_2.png`, `player_right_1.png`, `player_right_2.png` (`48x48`)
- `player_walk.png` (`192x192`)

### 2.10. Âm thanh (`sounds/`)

Các tệp WAV sử dụng PCM 16-bit ở 22.050 Hz. Nhạc nền dùng stereo, hiệu ứng dùng mono. [Nguồn âm thanh và giấy phép](../Game/src/main/resources/sounds/CREDITS.txt)

| File (`resources/sounds/...`) | Thời lượng ước lượng | Sự kiện kích hoạt |
|---|---|---|
| `shoot.wav` | ~0.25s | Người chơi bắn đạn cơ bản / giấy |
| `shoot_electric.wav` | ~0.20s | Người chơi bắn **Súng điện tử** |
| `turret_shoot.wav` | ~0.20s | Súng máy và tháp tự động bắn |
| `hit.wav` | ~0.09s | Đạn trúng quái hoặc vật cản |
| `claw.wav` | ~0.44s | Quái tấn công cận chiến |
| `monster_murmur.wav` | ~1.41s | Quái thường xuất hiện (có cooldown chống lặp) |
| `monster_die.wav` | ~0.24s | Quái bị tiêu diệt |
| `player_hurt.wav` | ~0.18s | Người chơi mất máu |
| `gate_hit.wav` | ~0.26s | Cổng Parabol bị đánh |
| `pickup.wav` | ~0.15s | Nhặt vật phẩm rơi |
| `craft.wav` | ~0.42s | Craft thành công trong Xưởng |
| `buy.wav` | ~0.30s | Mua đồ phòng thủ trong Shop |
| `place.wav` | ~0.13s | Đặt `Sandbag` / `AutoTurret` lên bản đồ |
| `wave_start.wav` | ~0.55s | Bắt đầu wave mới |
| `wave_warning.wav` | ~0.50s | Cảnh báo wave sắp tới |
| `boss_volley.wav` | ~0.30s | Boss bắn loạt đạn |
| `boss_spawn.wav` | ~0.85s | Boss xuất hiện |
| `boss_growl.wav` | ~1.08s | Boss xuất hiện / Ice Bear chuẩn bị lăn |
| `game_over.wav` | ~0.95s | Cổng hết HP -> `GAME_OVER` |
| `ui_click.wav` | ~0.05s | Bấm nút / chọn công thức / mở túi đồ |
| `bgm_menu.wav` | ~80s | Menu và cảnh dẫn chuyện |
| `bgm_battle.wav` | ~97s | Trận đông quái |
| `bgm_calm.wav` | ~27s | Xưởng và lúc ít quái |
| `bgm_ice.wav` | ~21s | Ice Bear |
| `bgm_calculus.wav` | ~13s | Calculus Book |
| `bgm_chronos.wav` | ~19s | Chronos Overlord |
| `bgm_touhou.wav` | ~13s | Touhou |
| `bgm_boss.wav` | ~76s | Bullet Hell Boss |

---

## 3. Gợi ý tích hợp Java (`AssetManager` & `SoundManager`)

### Load và cache ảnh (`AssetManager`)

```java
package game;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class AssetManager {
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    public static BufferedImage getImage(String path) {
        return CACHE.computeIfAbsent(path, key -> {
            try (InputStream is = AssetManager.class.getResourceAsStream(key)) {
                if (is == null) throw new IllegalArgumentException("Không tìm thấy asset: " + key);
                return ImageIO.read(is);
            } catch (IOException e) {
                throw new RuntimeException("Lỗi đọc ảnh: " + key, e);
            }
        });
    }
}
```

Ví dụ gọi: `AssetManager.getImage("/monster/ghost_left_1.png")`, `AssetManager.getImage("/gate/parabol_gate.png")`.

### Phát âm thanh chuẩn Java Sound (`SoundManager`)

```java
package game;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class SoundManager {
    private static final Map<String, Clip> CLIPS = new HashMap<>();

    public static void playSE(String path) {
        try (InputStream raw = SoundManager.class.getResourceAsStream(path);
             BufferedInputStream bis = new BufferedInputStream(raw);
             AudioInputStream ais = AudioSystem.getAudioInputStream(bis)) {
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            clip.addLineListener(ev -> {
                if (ev.getType() == LineEvent.Type.STOP) clip.close();
            });
            clip.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void loopBGM(String path) {
        try {
            Clip clip = CLIPS.get(path);
            if (clip == null) {
                try (InputStream raw = SoundManager.class.getResourceAsStream(path);
                     BufferedInputStream bis = new BufferedInputStream(raw);
                     AudioInputStream ais = AudioSystem.getAudioInputStream(bis)) {
                    clip = AudioSystem.getClip();
                    clip.open(ais);
                    CLIPS.put(path, clip);
                }
            }
            clip.setFramePosition(0);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```
