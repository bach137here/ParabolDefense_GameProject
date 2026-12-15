# Kiến trúc Parabol Defense

Tài liệu này mô tả **module nào giữ việc gì, seam nằm ở đâu, và vì sao**. Từ vựng dùng đúng theo
[`GLOSSARY.md`](../GLOSSARY.md): *module, interface, depth, seam, adapter, leverage, locality*.
Quyết định kiến trúc được ghi thành ADR trong [`adr/`](adr/).

## 1. Bản đồ module

| Module | Seam (interface) | Việc nó giữ kín | Ai gọi |
| --- | --- | --- | --- |
| `game.GamePanel` | vòng lặp + `update()`/`paintComponent()` | điều phối một frame, định tuyến input, chuyển trạng thái màn hình | `game.Game` |
| `world.World` | `defenses()`, `bombs()`, `projectiles()`, `tick*()`, `sortForDrawing()` | nội dung sống của thế giới, luật dọn xác, luật vẽ chồng theo đường chân | `GamePanel`, entity, ui |
| `world.Wallet` | `coins()`, `add()`, `spend()`, `spendForShop()`, `recordKill()` | số dư, tổng xu, số quái hạ | `WaveManager`, `BaseStations`, `Equipment`, `HUD` |
| `view.Viewport` | `WIDTH/HEIGHT/TILE`, `scaleFor()`, `toLogicalX/Y()` | tỉ lệ letterbox, phần bù, quy đổi toạ độ chuột | 25 file vẽ và xử lý chuột |
| `entity.monster.Boss` | `isBoss()`, `canDamageGate()`, `attack()`, `drawBossHud()` | luật cắn Cổng, rơi lõi boss, HUD boss | `WaveManager`, `GamePanel`, các boss |
| `entity.combat.TargetScan` | `inRadius()`, `inRadiusNearestFirst()`, `best()`, `matching()` | vòng quét mục tiêu và luật bỏ qua mục tiêu không hợp lệ | 4 công trình phòng thủ |
| `entity.Monster` | `canBeTargeted()`, `shieldsShots()`, `isBoss()` | vị từ "có thể bị nhắm" (đa hình, không `instanceof`) | 16 chỗ trong toàn dự án |
| `game.CollisionChecker` | `willCollide()`, `isColliding()`, `isNear()` | hình học va chạm với bản đồ và công trình | mọi thực thể |
| `item.CraftingManager` | `craft()`, `getRecipes()` | luật chế tạo, kết quả `Result` | `WorkshopScreen`, test |
| `wave.WaveManager` | `update()`, `getMonsters()`, `purchase()`, `spawnMinion()` | lịch đợt, độ khó, chỗ đặt boss, luật giữ tiền mua Kiếm | `GamePanel`, boss, ui |
| `ui.HUD` / `ui.GameMenu` / `ui.MenuPanel` | `draw(g)` | hình thức HUD và khung menu | `GamePanel` |

`GamePanel` **không** còn giữ: danh sách thực thể, số dư, kích thước màn hình, hay luật kinh tế.

## 2. Trước và sau

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Lượt truy cập trực tiếp vào thành viên `public` của `GamePanel` (`gp.*`) | 1.376 | 1.112 |
| File tham chiếu `GamePanel` | 59 / 99 | 60 / 94 |
| Field `public` hình học màn hình trong `GamePanel` | 5 | 0 |
| Method kinh tế trong `WaveManager` | 8 | 0 (còn `purchase()` là luật, không giữ tiền) |
| Bản sao luật "bỏ qua quái đang bay" | 16 | 1 (override ở `Specialist`) |
| Bản sao vòng quét mục tiêu | 4 | 0 (`TargetScan`) |
| Lớp con `Monster` chỉ để khai bảng rơi | 2 | 0 (`MonsterType.lootTable()`) |
| Bài kiểm tra báo cáo **tất cả** lỗi trong một lần chạy | không | có |

Lượt truy cập giảm 264, nhưng số file vẫn còn 60/94: `Boss` và các module mới vẫn **nhận** `GamePanel`
để đọc trạng thái khi vẽ, nên chúng vẫn đếm là "có tham chiếu". Điều đã đổi là *quyền sở hữu*: trạng
thái thế giới, số dư và hình học màn hình không còn nằm trong `GamePanel`. Phần lớn 1.112 lượt còn lại
là **đọc để vẽ** (`gp.player`, `gp.assets`, `gp.isInCourtyard()`) — đó là bước tiếp theo, không phải
việc đã xong.

## 3. Nguyên tắc đã dùng

- **Phép thử xoá.** `CollisionChecker`, `AssetManager`, `World`, `Wallet` đều qua phép thử: xoá đi thì
  độ phức tạp *mọc lại* ở nhiều caller. `StandardMonster` và `DeadlineGhost` thì không — xoá đi, độ
  phức tạp chỉ chuyển sang `MonsterType`, nên chúng đã bị xoá (ADR-0005).
- **Interface chính là mặt test.** `Wallet`, `Viewport`, `TargetScan`, `LootTable.rollBag(Random)` là
  module thuần: test được bằng vài dòng, không cần dựng `GamePanel` (ADR-0004).
- **Hai adapter mới đáng dựng seam.** Bộ kiểm tra có hai adapter thật: headless (render ra
  `BufferedImage`) và cửa sổ + vòng lặp thật.

## 4. Việc còn lại (đã có thiết kế, chưa làm)

1. **Seam `ui.Screen`** cho 6 màn hình. Hiện `GamePanel` vẫn if theo `gameState` rồi gọi từng tên class
   (`GamePanel:755-772`, `1846-1855`), và mỗi màn hình tự vẽ lại khung/nút/vòng hover (~20 bản chép).
   Hướng: interface `Screen { boolean isActive(); void update(); void draw(Graphics2D); }`, các màn
   hình thành adapter, `GamePanel` chỉ giữ "màn hình hiện tại"; phần vẽ chung gom vào `ui.Widgets`.
2. **Gom cơ chế boss trùng** (buff tự thân, quét tia laser, HUD ~90 dòng, chùm đạn tròn) vào `Boss`.
   ADR-0003 ghi rõ cơ chế; phần này cần đọc kỹ gameplay từng boss nên chưa gộp.
3. **`test/harness/GameHarness`** dựng thế giới dùng chung cho 7 file kiểm tra (hiện mỗi file tự khai
   lại `new GamePanel()`, helper bấm phím, helper render PNG). Phần runner đã tách xong
   (`harness.TestRun`), `scripts/verify.sh` đã là bước đầu.
4. **Giảm nốt 1.122 lượt đọc `gp.*`**: `Player` còn ~9 trách nhiệm (di chuyển, né, chém, bắn, lái
   Mecha, túi đồ, vẽ, âm thanh) — tách `PlayerCombat`/`PlayerRenderer` là bước tiếp theo.

## 5. Chạy kiểm chứng

```bash
scripts/verify.sh
```

Script biên dịch `src/main` + `src/test` bằng `javac --release 21` với jar Jackson trong `~/.m2`, chạy
7 lớp kiểm tra ở chế độ headless, và in PASS/FAIL. Không cần Maven (Maven trên một số máy không nạp
được `classworlds`).