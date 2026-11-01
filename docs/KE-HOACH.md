# Kế hoạch dự án: Cổng Parabol

Game top-down pixel theo wave (xem `IntendedGameScreenshot.png`). Asset đơn giản, ưu tiên code OOP rõ ràng.

## 1. Luật chơi

- Người chơi (Student) bảo vệ **Cổng Parabol** khỏi quái đến theo từng wave, từ cả 4 hướng (giống Plants vs Zombies).
- Cổng hết HP thì thua.
- Quái chết rơi **vật phẩm**. Người chơi nhặt vào **túi đồ**.
- Người chơi đi vào cổng để sang **Xưởng** (workshop):
  - Craft trang bị theo công thức nguyên liệu (kiểu Minecraft).
  - Mua đồ phòng thủ bằng coin: bao cát, súng máy tự động...
- **Khi ở Xưởng, thế giới bên ngoài vẫn chạy**, quái vẫn đánh cổng. Chỉ đổi input và màn hình vẽ, không dừng update của quái và wave.

```mermaid
stateDiagram-v2
    [*] --> PLAYING
    PLAYING --> WORKSHOP: E gần cổng
    WORKSHOP --> PLAYING: thoát xưởng
    PLAYING --> PAUSED: ESC
    PAUSED --> PLAYING: ESC
    PLAYING --> GAME_OVER: cổng HP = 0
    WORKSHOP --> GAME_OVER: cổng HP = 0
    GAME_OVER --> PLAYING: chơi lại
```

Trạng thái lưu bằng `enum GameState` trong `GamePanel`. `update()` của world chạy khi `PLAYING` và `WORKSHOP`, không chạy khi `PAUSED` và `GAME_OVER`.

## 2. Phân công

| Vai trò | Người | Phụ trách |
|---|---|---|
| Asset 1 | 1 người | Sprite người chơi, quái, boss, đạn, hiệu ứng, animation |
| Asset 2 | 1 người | Tile map, UI vẽ (HUD, Xưởng), icon vật phẩm, âm thanh, cảm giác chơi |
| Dev A: Core | 1 người | `GamePanel`, `GameState`, `Entity`, `Player`, `Projectile`, `CollisionChecker`, `KeyHandler` |
| Dev B: Wave và Enemy | 1 người | `WaveManager`, `Monster` và các loại quái, spawn, AI, boss, `ParabolGate` |
| Dev C: Item và Shop | 1 người | `Item`, `Inventory`, `Recipe`, Xưởng, Shop, `Sandbag`, `AutoTurret`, coin |

### Giao tiếp giữa Logic và Asset

- Sprite gốc 16x16, scale x3 (`tileSize = 48`).
- Quy ước tên: `resources/<loại>/<tên>_<hướng>_<frame>.png`, mỗi hướng 2 frame (ví dụ `monster/ghost_left_1.png`). Vật phẩm: `items/<tên>.png`.
- Mọi ảnh load qua `AssetManager` (dùng chung, load một lần, có cache). Không gọi `ImageIO.read` rải rác trong entity.
- Asset đổi file mà giữ nguyên tên và kích thước thì code logic không phải sửa.

### Quy ước Git

- Mỗi tính năng một branch: `feature/<tên>`. Merge vào `main` qua pull request, ít nhất 1 người xem.
- Mỗi người sở hữu package riêng để ít conflict:
  - Dev A: `game`, `entity` (trừ `ParabolGate`).
  - Dev B: `entity.monster`, `wave`, `ParabolGate`.
  - Dev C: `item`, `entity.defense`, phần logic của `ui`.
  - Asset: `resources/`, phần vẽ của `ui`.
- `GamePanel` chỉ Dev A sửa. Người khác cần gì thì báo Dev A, hoặc tự thêm đúng 1 dòng và báo trong nhóm.

## 3. Cấu trúc package (`Game/src/main/java`)

```
game/             Game, GamePanel, GameState, KeyHandler, CollisionChecker, AssetManager
entity/           Entity, Player, ParabolGate, Projectile
entity/monster/   Monster (abstract), DeadlineGhost, PointFMonster, BulletHellBoss
entity/defense/   Defense (abstract), Sandbag, AutoTurret
item/             ItemType (enum), Item, DroppedItem, Inventory, Recipe, Equipment
wave/             WaveManager, Wave, SpawnPoint
ui/               HUD, WorkshopScreen, ShopScreen, GameOverScreen
tile/             Tile, TileManager
```

| Class | Trách nhiệm |
|---|---|
| `GamePanel` | Vòng lặp game, giữ trạng thái và các manager, gọi `update()` và `draw()`. Không chứa logic riêng của từng tính năng |
| `GameState` | Enum: PLAYING, WORKSHOP, PAUSED, GAME_OVER |
| `AssetManager` | Load và cache ảnh |
| `Entity` | Lớp cha: vị trí, HP, hitbox, `update()`, `draw()`, `takeDamage()` |
| `Player` | Đọc phím, di chuyển, bắn, có `Inventory` |
| `ParabolGate` | Cổng cần bảo vệ, HP, là điểm quái nhắm tới, cửa vào Xưởng |
| `Projectile` | Đạn bay thẳng, gây sát thương khi chạm |
| `Monster` | Abstract: HP, tốc độ, đi về cổng, `attack()`, `dropLoot()` |
| `DeadlineGhost`, `PointFMonster`, `BulletHellBoss` | Mỗi loại override hành vi và chỉ số |
| `Defense` | Abstract cho đồ phòng thủ đặt trên map |
| `Sandbag` | Chặn đường, có HP |
| `AutoTurret` | Tự bắn quái trong tầm |
| `ItemType` | Enum các loại vật phẩm |
| `DroppedItem` | Vật phẩm nằm trên đất, nhặt được |
| `Inventory` | `Map<ItemType,Integer>`: thêm, bớt, kiểm tra đủ nguyên liệu |
| `Recipe` | Công thức: nguyên liệu cần và kết quả |
| `Equipment` | Trang bị, có cấp và chỉ số cộng thêm |
| `WaveManager` | Tính số quái mỗi wave, timer spawn, chuyển wave |
| `SpawnPoint` | Vị trí spawn ở 4 cạnh map |
| `HUD`, `WorkshopScreen`, `ShopScreen`, `GameOverScreen` | Vẽ giao diện, nhận input theo state |

## 4. Sơ đồ lớp và điểm OOP cần trình bày

```mermaid
classDiagram
    class Entity {
        <<abstract>>
        +update()
        +draw(g2)
        +takeDamage(int)
    }
    class Monster {
        <<abstract>>
        +attack()
        +dropLoot()
    }
    class Defense {
        <<abstract>>
    }
    Entity <|-- Player
    Entity <|-- Monster
    Entity <|-- Defense
    Entity <|-- ParabolGate
    Entity <|-- Projectile
    Monster <|-- DeadlineGhost
    Monster <|-- PointFMonster
    Monster <|-- BulletHellBoss
    Defense <|-- Sandbag
    Defense <|-- AutoTurret
    Player *-- Inventory
    Inventory o-- ItemType
    Recipe o-- ItemType
    WaveManager o-- Monster
```

| Khái niệm OOP | Chỗ dùng |
|---|---|
| Kế thừa | `Entity` -> `Player`, `Monster`, `Defense`, `ParabolGate`, `Projectile` |
| Đa hình | `update()`, `draw()`, `attack()` override; `List<Monster>` chứa nhiều loại quái, gọi cùng một hàm |
| Trừu tượng | `Monster` và `Defense` là abstract, bắt lớp con tự cài hành vi |
| Đóng gói | Field của `Inventory`, `Recipe`, `WaveManager` là `private`, truy cập qua method |
| Composition | `Player` có `Inventory`; `Recipe` có `Map<ItemType,Integer>` |
| Enum | `GameState`, `ItemType` |
| Generics và collection | `List<Monster>`, `Map<ItemType,Integer>` |
| Interface (tuỳ chọn) | `Damageable` cho `Player`, `Monster`, `ParabolGate`, `Defense`. Chỉ thêm nếu thấy hợp lý |

## 5. Roadmap

Đánh dấu `[x]` khi xong. Chạy game để kiểm tra phần "Xong khi".

### M0: Chuẩn bị (cả nhóm)
- [ ] Mỗi người clone repo, chạy được `mvn clean compile exec:java`.
- [ ] Tạo package trống theo mục 3 và chia branch.
- [ ] Chốt quy ước tên file asset và `AssetManager` (Dev A).
- **Xong khi:** cả 5 người chạy được game và thấy nhân vật đi trên map.

### M1: Core (Dev A, Asset 2)
- [ ] `GameState` và chuyển state trong `GamePanel`.
- [ ] Đổi `Entity` thành abstract, thêm `draw()` để mỗi lớp tự vẽ.
- [ ] `AssetManager`.
- [ ] Map 16x12 mới, `ParabolGate` ở cạnh trái (Dev B nhận phần class sau khi M1 có `Entity`).
- [ ] `HUD` vẽ HP người chơi và HP cổng.
- **Xong khi:** thấy cổng, HP bar, người chơi đi lại và bị tường chặn.

### M2: Quái và wave (Dev B, Asset 1)
- [ ] `Monster` abstract và `DeadlineGhost`.
- [ ] `SpawnPoint` ở 4 cạnh, `WaveManager` với timer spawn.
- [ ] Quái đi thẳng về cổng, chạm thì đánh cổng.
- [ ] Cổng hết HP chuyển sang `GAME_OVER`.
- **Xong khi:** quái ập vào từ mọi hướng, cổng mất máu, thua được.

### M3: Chiến đấu (Dev A, Asset 1)
- [ ] `Projectile`, bắn bằng SPACE hoặc chuột theo hướng nhìn.
- [ ] Đạn trúng quái thì trừ HP, quái chết thì xoá khỏi danh sách.
- [ ] Hiển thị điểm và số wave trên HUD.
- **Xong khi:** giết được quái, qua được wave 1 và wave 2.

### M4: Vật phẩm (Dev C, Asset 2)
- [ ] `ItemType`, `DroppedItem`, `Inventory`.
- [ ] `Monster.dropLoot()` rơi đồ theo xác suất.
- [ ] Đi tới gần là nhặt, TAB mở túi đồ.
- **Xong khi:** giết quái, nhặt đồ và thấy số lượng trong túi.

### M5: Xưởng và craft (Dev C, Dev A, Asset 2)
- [ ] Đứng gần cổng bấm E để sang `WORKSHOP`.
- [ ] `Recipe` và `WorkshopScreen`: chọn công thức, đủ nguyên liệu thì craft.
- [ ] `Equipment` tăng chỉ số người chơi (sát thương, HP, tốc độ bắn).
- [ ] Đảm bảo world vẫn update khi ở Xưởng.
- **Xong khi:** craft được vũ khí và quái vẫn đánh cổng trong lúc craft.

### M6: Shop và phòng thủ (Dev C, Dev B)
- [ ] Coin rơi từ quái, hiển thị trên HUD.
- [ ] `ShopScreen` mua đồ.
- [ ] `Sandbag`: đặt trên map, chặn quái, quái đánh bao cát.
- [ ] `AutoTurret`: tự nhắm và bắn quái gần nhất trong tầm.
- **Xong khi:** mua và đặt được bao cát và súng máy, súng tự bắn quái.

### M7: Hoàn thiện (cả nhóm)
- [ ] `PointFMonster`, `BulletHellBoss` bắn đạn vòng.
- [ ] Tăng độ khó theo wave, cân bằng chỉ số.
- [ ] `GameOverScreen` và chơi lại bằng phím Enter.
- [ ] Âm thanh, hiệu ứng, animation mượt, tắt debug mặc định.
- **Xong khi:** chơi liền được 10 wave, có boss, thắng hoặc thua đều có màn hình kết thúc.

Thứ tự phụ thuộc: M0 -> M1 -> (M2 và M4 song song) -> M3 -> M5 -> M6 -> M7. M4 cần quái chết từ M3 để test rơi đồ, nên có thể làm `Inventory` trước, nối drop sau.

## 6. Dữ liệu mẫu (chỉnh khi cân bằng game)

**Vật phẩm**

| ItemType | Tên | Nguồn |
|---|---|---|
| `PAPER` | Giấy nháp | Deadline Ghost |
| `RED_PEN` | Bút đỏ | Point F |
| `ENERGY_CAN` | Lon nước tăng lực | Deadline Ghost (hiếm) |
| `CONCRETE` | Mảnh bê tông | Point F |
| `CIRCUIT` | Linh kiện điện tử | Boss |

**Quái**

| Quái | HP | Tốc độ | Sát thương | Rơi |
|---|---|---|---|---|
| Deadline Ghost | 3 | nhanh | 1 | Giấy nháp, lon nước |
| Monster Point F | 8 | trung bình | 2 | Bút đỏ, mảnh bê tông |
| Boss Bullet Hell | 60 | chậm | bắn đạn vòng | Linh kiện điện tử |

**Công thức**

| Kết quả | Nguyên liệu |
|---|---|
| Sổ tay ma thuật (vũ khí) | 5 giấy nháp + 1 bút đỏ |
| Balo gia cố (+HP) | 8 giấy nháp + 3 mảnh bê tông |
| Nước tăng lực (+tốc độ bắn) | 2 lon nước |
| Nâng cấp cổng (+HP cổng) | 10 mảnh bê tông |
| Súng điện tử (vũ khí mạnh) | 3 linh kiện + 5 bút đỏ |

**Shop**

| Món | Giá |
|---|---|
| Bao cát | 10 coin |
| Súng máy tự động | 40 coin |

**Wave:** số quái = `5 + wave * 3`. Cứ 5 wave có 1 boss.

## 7. Phím điều khiển

| Phím | Chức năng |
|---|---|
| W A S D | Di chuyển |
| SPACE hoặc chuột trái | Bắn |
| E | Nhặt đồ, vào cổng, đặt đồ phòng thủ |
| TAB | Mở túi đồ |
| ESC | Pause |
| F1 | Bật/tắt debug |

## 8. Lưu ý

- Không để `GamePanel` thành God class. Mỗi tính năng có manager hoặc class riêng, `GamePanel` chỉ điều phối.
- Tách `update()` và `draw()`. Không vẽ trong `update()`.
- Dùng timer đếm frame cho spawn, không dùng `Thread.sleep`.
- Load ảnh một lần qua `AssetManager`, đừng load trong vòng lặp.
- Khi duyệt `List` mà có phần tử bị xoá (quái chết, đạn trúng) thì dùng `Iterator` hoặc `removeIf`, tránh `ConcurrentModificationException`.
- Giữ đơn giản, đủ cho bài tập. Giải thích được OOP quan trọng hơn thêm tính năng.
