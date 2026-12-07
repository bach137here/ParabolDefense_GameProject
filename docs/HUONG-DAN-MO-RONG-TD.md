# Giải thích Hệ thống & Hướng dẫn Tự Mở rộng Tower Defense

Tài liệu này tổng hợp toàn bộ những lỗi đã sửa, cơ chế mới đã bổ sung cho **Quái vật** & **Công trình Phòng thủ**, danh mục **17 Asset pixel-art mới** và **danh sách việc cần làm kèm khung code OOP** để bạn tự mở rộng game thành một bản Tower Defense hoàn chỉnh.

---

## 1. Các lỗi nghiêm trọng đã sửa & Cơ chế đã nâng cấp

### 1.1. Lỗi logic cũ đã khắc phục
| Thành phần | Lỗi trước đây | Cách đã sửa |
|---|---|---|
| `Monster.setAction()` | Gọi nhầm `cChecker` (lỗi biên dịch), thiếu `return;` nên quái đi xuyên công trình, gọi thẳng `attack(defense)` mỗi frame (60 đòn/giây). | Dùng `findBlockingDefense()` với vùng chạm mở rộng 6px, gọi `performAttack(defense, defenseDamageMultiplier)` có `attackCooldown` + `attackAnimation`, và `return;` để quái dừng lại đánh thật. |
| `GamePanel.paintComponent()` | Chỉ vẽ `gate`, `items`, `player`, `waveManager`, `projectiles`, **quên vẽ `defenses`** nên đặt ra không hiện hình. | Gom `gate`, `defenses`, `player`, `monsters` sắp xếp theo `Entity::getRenderBaselineY` (Y-sorting 2.5D) rồi vẽ đúng chiều sâu. |
| `Defense.drawHpBar()` | Công thức `y - solidArea.height / 2` làm thanh máu trôi lệch lên quá cao. | Căn giữa theo `tileSize` ngay phía trên đỉnh sprite + hiển thị thêm huy hiệu `Lv2`, `Lv3`. |
| `Autoturret` | Đo tầm bắn và sinh đạn từ góc `(x, y)` thay vì tâm; tầm bắn và tốc độ bắn là `static final` nên không nâng cấp được. | Đo tầm và sinh đạn từ tâm hitbox (`getCenterX()`, `getCenterY()`), thêm `TargetPriority` và cho phép nâng cấp Lv.1 → Lv.3. |
| `Projectile` | Đạn phe `ENEMY_SIDE` bay xuyên qua công trình phòng thủ. | Kiểm tra va chạm với `gp.defenses` trước khi chạm `player` và `gate`. |
| `CollisionChecker` | Không kiểm tra va chạm giữa `Monster` và `Defense`. | Chặn di chuyển của `Monster` khi gặp `Defense` có `blocksMonsters() == true`. |
| `WaveManager` | Có điểm spawn `(-48, 280)` nằm **sau lưng Cổng Parabol** và chỉ spawn 3 loại quái. | Bỏ cạnh trái, chỉ spawn từ cạnh phải & hai hành lang trên/dưới; mở khóa đủ 9 loại `MonsterType` theo 10 wave. |

### 1.2. Các cơ chế mới đã hoạt động sẵn
1. **Phân tầng hành vi Quái (`entity.monster`)**:
   - **Runner (`DeadlineGhost`)**: tốc độ cao (`speed = 3`), đánh nhanh (`attackInterval = 45`).
   - **Standard (`GIAI_TICH_1..3`, `DAI_SO`)**: lực lượng chủ lực mở khóa dần từ Wave 1 → 4.
   - **Siege (`MIDTERM`, `BTL`)**: máu dày, phá công trình gấp `1.5x` (`MIDTERM`) và `2.0x` (`BTL`).
   - **Ranged (`PointFMonster`)**: đứng tầm xa (`210px`) bắn `paper_shot` vào công trình/cổng/người chơi.
   - **Boss 2 Phase (`BulletHellBoss`)**: Phase 1 bắn vòng 8 đạn lửa chữ `F`; dưới 50% HP vào Phase 2 (hào quang đỏ), bắn vòng 12 đạn nhanh hơn và triệu hồi 2 `DeadlineGhost` hộ vệ.
   - **Tách đàn nhẹ (`applySeparation`)** và **chạm Player gây sát thương** (`checkPlayerContact`).
2. **Quản lý Công trình Phòng thủ (`Defense`, `Sandbag`, `Autoturret`, `GamePanel`)**:
   - **Chế độ Preview lưới 48×48**: chọn công trình trong túi đồ (`TAB` → `E`) để bật bóng mờ xanh/đỏ trước mặt nhân vật + vòng tầm bắn → bấm `E` đặt hoặc `ESC` hủy.
   - **Nâng cấp Lv.1 → Lv.3 (`U`)**: tốn 2 Mảnh bê tông ở Lv.1→2 và 3 Mảnh bê tông ở Lv.2→3. `Sandbag` tăng HP (25→40→60) và giáp giảm sát thương (`0 → -1 → -2`); `Autoturret` tăng sát thương (`3→5→7`), tầm (`240→275→310`) và tốc độ bắn.
   - **Sửa chữa (`R`)**: tốn 1 Giấy nháp hồi 12 HP.
   - **Đổi chế độ ngắm (`T`)**: chuyển qua lại giữa `Gần cổng nhất` / `Gần tháp nhất` / `Máu cao nhất` cho `Autoturret`.
   - **Tháo dỡ (`X`)**: hoàn lại công trình nếu HP >= 50%, ngược lại hoàn 1 Mảnh bê tông.
   - **Hiệu ứng làm chậm sẵn sàng trên `Entity` & `Projectile`**: gọi `applySlow(factor, durationFrames)` sẽ tự giảm tốc độ quái và hiện icon bông tuyết `ui/slow_status`.

---

## 2. Bảng phím điều khiển kiểm thử nhanh

> Để tiện test ngay khi chạy game, `Player.setDefaultValue()` đang cấp sẵn: `2 Bao cát`, `1 Tháp pháo`, `5 Giấy nháp`, `4 Mảnh bê tông` (nhớ gỡ hoặc thay bằng Shop ở bước M6).

| Phím | Chức năng |
|---|---|
| `W A S D` | Di chuyển & xoay hướng đặt công trình |
| `SPACE` | Bắn đạn người chơi |
| `TAB` | Mở / đóng Túi đồ |
| `Mũi tên` + `E` | Chọn công trình trong túi đồ → bật chế độ Preview đặt |
| `E` / `ENTER` | Xác nhận đặt công trình tại ô xanh |
| `ESC` | Hủy chế độ đặt công trình (hoặc Pause khi không đặt) |
| `R` | Đứng gần công trình: Sửa chữa (+12 HP, tốn 1 Giấy nháp) |
| `U` | Đứng gần công trình: Nâng cấp Lv.1 → Lv.3 |
| `T` | Đứng gần Tháp pháo: Đổi chế độ ưu tiên ngắm |
| `X` | Đứng gần công trình: Tháo dỡ công trình |
| `F1` | Bật / tắt chế độ Debug (xem hitbox + vòng tầm bắn) |

---

## 3. Bộ 17 Asset Pixel-Art mới đã vẽ (`48×48`)

| Nhóm | Key gọi qua `gp.assets.getImage(...)` | Dùng cho công trình / tính năng |
|---|---|---|
| Công trình | `defense/barricade_1`, `defense/barricade_2` | **Barricade** (Tường bê tông gai nguyên vẹn / nứt vỡ) |
| Công trình | `defense/slow_tower_1`, `defense/slow_tower_2` | **SlowTower** (Tháp cà phê đá chờ / phát xung băng) |
| Công trình | `defense/tesla_tower_1`, `defense/tesla_tower_2` | **TeslaTower** (Tháp cuộn dây đồng chờ / phóng sét) |
| Công trình | `defense/sniper_tower_1`, `defense/sniper_tower_2` | **SniperTower** (Tháp bắn tỉa Casio chờ / khai hỏa) |
| Đạn | `projectile/ice_shot_1`, `projectile/ice_shot_2` | Đạn đá lạnh làm chậm của **SlowTower** |
| Icon túi/shop | `items/barricade_icon`, `items/slow_tower_icon`, `items/tesla_tower_icon`, `items/sniper_tower_icon` | Biểu tượng trong `InventoryScreen` / `ShopScreen` |
| UI / Trạng thái | `ui/upgrade_icon`, `ui/repair_icon`, `ui/slow_status` | Icon nâng cấp, sửa chữa & bông tuyết trên đầu quái bị chậm |

---

## 4. Danh sách việc cần làm (TODO) để tự mở rộng thành Tower Defense hoàn chỉnh

### Việc 1: Thêm 4 công trình phòng thủ mới (dùng ngay bộ asset vừa vẽ)
1. Tạo các lớp con kế thừa `Defense` trong `Game/src/main/java/entity/defense/`:
   - **`SpikeBarricade.java`** (`MAX_HP = 50`, `COST = 25`): dùng `defense/barricade_1` & `barricade_2`. Khi quái đánh cận chiến (thêm hook `onDamagedBy(Monster attacker)` trong `Defense`), phản lại `1–2` sát thương lên `attacker`.
   - **`SlowTower.java`** (`MAX_HP = 15`, `COST = 35`): dùng `defense/slow_tower_1` & `slow_tower_2`. Bắn `Projectile` dùng sprite `"projectile/ice_shot_"` với constructor mới có `slowFactor = 0.55`, `slowDuration = 150` (2.5 giây).
   - **`TeslaTower.java`** (`MAX_HP = 18`, `COST = 60`): dùng `defense/tesla_tower_1` & `tesla_tower_2`. Trong `setAction()`, không bắn 1 viên đạn đơn lẻ mà đánh AOE lên tối đa `3 + level` quái trong bán kính `range = 160`, đồng thời vẽ tia sét nối từ tâm tháp tới từng quái bị giật!
   - **`SniperTower.java`** (`MAX_HP = 12`, `COST = 55`): dùng `defense/sniper_tower_1` & `sniper_tower_2`. Tầm rất xa (`range = 420`), bắn chậm (`fireInterval = 110`), sát thương lớn (`attackPower = 8`), ưu tiên quái máu cao nhất hoặc Boss.
2. Đăng ký thêm vào `ItemType.java`:
   - Thêm các enum `BARRICADE`, `SLOW_TOWER`, `TESLA_TOWER`, `SNIPER_TOWER` với `iconFile` tương ứng (`"barricade_icon"`, `"slow_tower_icon"`, ...).
   - Cập nhật `isDefense()` và `createDefense(...)` trong `ItemType.java`, và `itemTypeForDefense(...)` trong `GamePanel.java`.

#### Khung code mẫu cho `SlowTower.java`
```java
package entity.defense;

import entity.Projectile;
import entity.monster.Monster;
import game.GamePanel;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class SlowTower extends Defense {
    public static final int MAX_HP = 15;
    public static final int COST = 35;

    private int range = 200;
    private int fireInterval = 60;
    private int flashTimer = 0;

    public SlowTower(GamePanel gp, int x, int y) {
        super(gp, x, y, MAX_HP, COST);
        this.attackPower = 1;
    }

    @Override
    public int getRange() { return range; }

    @Override
    public String getDisplayName() { return "Tháp Cà Phê Đá"; }

    @Override
    protected void onUpgrade() {
        maxHp += 6;
        range += 25;
        fireInterval = Math.max(30, fireInterval - 10);
    }

    @Override
    public void setAction() {
        if (shootCooldown > 0) shootCooldown--;
        if (flashTimer > 0) flashTimer--;
        if (shootCooldown > 0) return;

        // Ưu tiên bắn quái chưa bị làm chậm trong tầm
        Monster target = null;
        double bestDist = range;
        for (Monster m : gp.waveManager.getMonsters()) {
            if (!m.isAlive()) continue;
            double d = Math.hypot(m.getCenterX() - getCenterX(), m.getCenterY() - getCenterY());
            if (d <= range && (!m.isSlowed() || target == null) && d < bestDist) {
                bestDist = d;
                target = m;
            }
        }
        if (target == null) return;

        double vx = target.getCenterX() - getCenterX();
        double vy = target.getCenterY() - getCenterY();
        double dist = Math.hypot(vx, vy);
        if (dist == 0) return;

        int spawnX = (int) Math.round(getCenterX() - gp.tileSize / 2.0);
        int spawnY = (int) Math.round(getCenterY() - gp.tileSize / 2.0);
        gp.projectiles.add(new Projectile(
                gp, spawnX, spawnY, vx / dist, vy / dist,
                Projectile.Team.PLAYER_SIDE, "projectile/ice_shot_", true,
                7, attackPower, 0.5, 150
        ));
        shootCooldown = fireInterval;
        flashTimer = 10;
    }

    @Override
    public void draw(Graphics2D g2) {
        String key = (flashTimer > 0) ? "defense/slow_tower_2" : "defense/slow_tower_1";
        BufferedImage img = gp.assets.getImage(key);
        g2.drawImage(img, x, y, gp.tileSize, gp.tileSize, null);
        drawHpBar(g2);
    }
}
```

### Việc 2: Mở rộng thêm kỹ năng đặc biệt cho Quái & Boss
1. **Giải tích 3 (`SplitterMonster`)**: tách lớp từ `StandardMonster`, override `takeDamage` khi vừa chết (`wasAlive && !alive`) gọi `gp.waveManager.spawnMinion(...)` sinh ra 2 `DeadlineGhost` hoặc 2 `GIAI_TICH_1` nhỏ.
2. **Đại số (`ArmoredMonster`)**: override `takeDamage(int amount)` giảm 1 sát thương từ đạn thường (tối thiểu nhận 1), buộc người chơi dùng `SniperTower` hoặc `TeslaTower` để xuyên giáp.
3. **Boss Phase 3 (khi HP <= 20%)**: trong `BulletHellBoss.java`, thêm đòn lao nhẹ hoặc bắn 2 vòng đạn ngược chiều nhau.

### Việc 3: Hệ thống Kinh tế Coin, Shop & Âm thanh (M5–M7)
1. Thêm `private int coins` vào `Player` và cộng `monster.getCoinReward()` khi quái chết trong `WaveManager.update()` (hoặc dùng `items/coin.png` cho đồng xu rơi ra sân).
2. Xây dựng `ShopScreen` + `WorkshopScreen` (nơi Xưởng đã có sẵn bản đồ `GameMap.workshop()`): cho mua `SANDBAG`, `AUTOTURRET`, `BARRICADE`, `SLOW_TOWER`, `TESLA_TOWER`, `SNIPER_TOWER` bằng coin thay cho việc cấp sẵn trong `Player.setDefaultValue()`.
3. Tạo `SoundManager` theo mẫu trong `docs/ASSETS.md` để phát `turret_shoot.wav`, `place.wav`, `gate_hit.wav`, `boss_spawn.wav`, `monster_die.wav`.
4. Thêm **hiệu ứng nổ/trúng đạn** (`effects/hit_1..3.png`, `effects/explosion_1..4.png`) thông qua một danh sách `VisualEffect` nhỏ trong `GamePanel`.

---

## 5. Các điểm OOP nổi bật để trình bày khi bảo vệ đồ án
- **Template Method**:
  - `Entity.update()` cố định thứ tự `hiệu ứng -> setAction() -> move() -> animate()`.
  - `Defense.upgrade()` cố định quy trình kiểm tra cấp tối đa + hồi máu + tăng giá, ủy quyền phần tăng chỉ số cho hook `onUpgrade()` ở từng tháp.
  - `Monster.performAttack()` cố định kiểm tra `attackCooldown` và animation tấn công.
- **Đa hình & Composition**:
  - `MonsterType` dùng Composition lưu chỉ số + vai trò (`Role`) cho 9 loại quái; `WaveManager` quản lý chung qua `List<Monster>` mà không cần `if/else` dài trong vòng lặp cập nhật.
  - `Projectile` dùng chung một class cho đạn người chơi, tháp pháo, tháp băng, quái đánh xa và Boss nhờ `Team` và tham số hiệu ứng.
- **Nguyên lý mở rộng (Open/Closed Principle)**: muốn thêm tháp mới hay quái mới, chỉ cần tạo class kế thừa `Defense` hoặc `Monster` và đăng ký vào `ItemType` / `WaveManager` mà không phải sửa vòng lặp cốt lõi trong `GamePanel`.
