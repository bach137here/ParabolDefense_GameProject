# GLOSSARY

Từ vựng dùng thống nhất trong toàn dự án. Khi đặt tên module/class trong code, khi viết tài liệu,
khi review pull request: **dùng đúng những từ ở đây**. Mục đích là để một người (hoặc một AI) đọc
codebase lần đầu vẫn đoán đúng chỗ cần sửa.

Hai nhóm từ: **thuật ngữ miền game** (dự án này có gì) và **từ vựng kiến trúc** (cách chia module).

---

## 1. Thuật ngữ miền game

| Thuật ngữ | Nghĩa | Nơi cư trú trong code |
| --- | --- | --- |
| **Cổng Parabol** (Parabol Gate) | Mục tiêu phải bảo vệ. Có máu, có vùng tương tác, có thể nâng cấp máu. | `entity.ParabolGate` |
| **Sân** (Arena / Courtyard) | Vùng chơi chính, nơi đặt công trình và quái đi vào. | `game.GameMap.courtyard` |
| **Xưởng** (Workshop) | Bản đồ riêng để chế tạo, mua sắm, ăn Bún bò. Không có quái. | `game.GameMap.workshop`, `item.CraftingManager` |
| **Đợt** (Wave) | Một lượt quái được sinh ra theo cấu hình. Có độ khó, số lượng, khoảng cách sinh. | `wave.Wave` (dữ liệu), `wave.WaveManager` (điều phối) |
| **Chặng** (Stage) | Một bước trong chương truyện: cấu hình đợt + hội thoại + lựa chọn + đoạn phim. | `story.ChapterStage` |
| **Chương** (Chapter) | Nhóm chặng của một màn cốt truyện. | `story.StoryChapter` |
| **Nhịp truyện** (Beat) | Một cảnh hội thoại hoặc một đoạn phim ngắn. | `story.StoryBeat` |
| **Lựa chọn** (Choice) | Ngã rẽ trong hội thoại; ghi cờ vào phiên chơi. | `story.StoryChoice`, `story.StorySession` |
| **Phiên truyện** (Session) | Tập cờ của lượt chơi hiện tại; quyết định chặng nào mở, hiệu ứng nào đã áp. | `story.StorySession` |
| **Tiến trình chiến dịch** (Campaign progress) | Phần đã hoàn thành, lưu xuống đĩa để lần sau chơi tiếp. | `story.StoryCampaignProgress` |
| **Thực thể** (Entity) | Bất cứ thứ gì có toạ độ, máu, va chạm và tự vẽ. | `entity.Entity` |
| **Quái** (Monster) | Thực thể có AI, đi theo đường, tấn công người chơi/công trình/cổng. | `entity.monster.Monster` |
| **Binh chủng** (Specialist role) | Biến thể quái có hành vi chuyên biệt (ROCKET, CORN, SHIELD, MINER, MEDIC, PILOT, SAPPER). | `entity.monster.Specialist` |
| **Boss** | Quái có vòng đời nhiều pha, có HUD riêng, có kỹ năng riêng. | `entity.monster.Boss` + các subtype |
| **Công trình** (Defense) | Thứ người chơi đặt xuống sân: bắn, chặn, làm chậm, gây sát thương. | `entity.defense.Defense` + subtype |
| **Mecha** | Công trình người chơi lái được; hấp thụ sát thương thay người chơi. | `entity.defense.BattleMecha` |
| **Vật phẩm** (Item) | Thứ nằm trong túi/ô nhanh: nguyên liệu, vũ khí, đồ dùng, công trình. | `item.ItemType`, `item.Inventory` |
| **Ô nhanh** (Quickbar) | Sáu ô dùng/đặt nhanh phía dưới màn hình. | `item.Equipment` |
| **Công thức** (Recipe) | Quy tắc đổi nguyên liệu thành vật phẩm ở Xưởng. | `item.Recipe`, `item.RecipeBook` |
| **Bảng rơi** (Loot table) | Quy tắc quái rơi ra gì. | `item.LootTable` |
| **Ví** (Wallet) | Số xu, điểm, số quái đã hạ. Một nơi giữ số dư. | `world.Wallet` |
| **Đạn** (Projectile / Danmaku) | Vật thể bay gây sát thương, của người chơi hoặc của quái. | `entity.Projectile`, `entity.DanmakuProjectile` |
| **Chùm đạn** (Danmaku ring) | Vòng đạn toả đều quanh một tâm — cơ chế dùng chung của các boss. | `entity.combat.DanmakuFactory` |
| **Chiêu cuối** (Ultimate) | Kỹ năng tích luỹ theo số mạng hạ được. | `game.Ultimate` |
| **Vòng đời trận boss** (Boss battle lifecycle) | Chuỗi pha → kỹ năng → hiệu ứng → HUD dùng chung cho mọi boss. | `entity.monster.Boss` |

## 2. Từ vựng kiến trúc

Dùng **chính xác** những từ này, không thay bằng "component", "service", "API", "boundary", "layer".

| Thuật ngữ | Nghĩa | Không dùng |
| --- | --- | --- |
| **module** | Bất cứ thứ gì có interface và implementation: một hàm, một class, một package, một nhóm xuyên tầng. | unit, component, service |
| **interface** | *Toàn bộ* điều người gọi phải biết: kiểu tham số, bất biến, thứ tự gọi, chế độ lỗi, cấu hình bắt buộc. | API, signature (quá hẹp) |
| **implementation** | Phần thân code bên trong module. | — |
| **depth** | Đòn bẩy tại interface: lượng hành vi mà người gọi (hoặc test) nhận được trên mỗi đơn vị interface phải học. **Deep** = interface nhỏ, hành vi lớn. | — |
| **shallow** | interface gần bằng implementation; hiểu nó phải nhảy qua nhiều chỗ. Cần tránh. | — |
| **seam** | Vị trí mà interface của module nằm ở đó — nơi có thể đổi hành vi mà không phải sửa tại chỗ. | boundary |
| **adapter** | Thứ cụ thể thoả interface tại seam; mô tả *vai trò*, không mô tả ruột. | — |
| **leverage** | Người gọi được gì từ depth: một implementation trả nợ cho N chỗ gọi và M test. | — |
| **locality** | Người bảo trì được gì từ depth: lỗi, tri thức, việc kiểm chứng tập trung một chỗ. | — |

### Hai nguyên tắc dùng để phán xét một module

- **Phép thử xoá (deletion test).** Tưởng tượng xoá module đi. Nếu độ phức tạp *biến mất* → nó chỉ là
  pass-through, nên xoá. Nếu độ phức tạp *mọc lại ở N chỗ gọi* → nó đang làm việc có ích, nên giữ.
- **Interface chính là mặt test.** Người gọi và test đi qua cùng một seam. Nếu buộc phải test *vượt qua*
  interface, module đang có hình dạng sai.

### Vị trí của từng module trong dự án

| Module | Seam | Việc nó giữ kín |
| --- | --- | --- |
| `world.World` | truy vấn trên thực thể (quái trong bán kính, công trình gần nhất, va chạm) | danh sách thực thể, thứ tự vẽ, hàng chờ sinh/huỷ |
| `world.Wallet` | cộng/trừ/kiểm tra số dư | xu, điểm, số quái hạ, luật nâng cấp ở Xưởng |
| `entity.monster.Boss` | vòng đời trận boss | pha, buff, hiệu ứng telegraph, HUD boss, trail chuyển động |
| `entity.combat.TargetScan` | ai nằm trong bán kính, ai bị bỏ qua | luật chọn mục tiêu, quy tắc bỏ qua quái đang bay |
| `entity.combat.DanmakuFactory` | dựng một chùm đạn | cấu hình rotate/motion/hitbox của đạn |
| `ui.Screen` | vòng đời màn hình (vào → cập nhật → vẽ) | mỗi adapter tự giữ state và luật riêng |
| `ui.Widgets` | vẽ khung, nút, hàng chọn, gợi ý phím | hình dáng pixel, màu, cách co chữ |
| `view.Viewport` | toạ độ logic ↔ toạ độ màn hình | tỉ lệ, phần bù, chuyển đổi click |

## 3. Quy ước đặt tên

- Package theo **tầng kiến trúc**, không theo "loại file": `world/` giữ trạng thái thế giới, `view/` giữ
  hình học màn hình, `entity/combat/` giữ cơ chế dùng chung của chiến đấu.
- Hậu tố `Manager` chỉ dùng khi module thật sự điều phối vòng đời của nhiều thứ (`WaveManager`).
  Không dùng `Helper`, `Util`, `Common`.
- Một class công khai thì tên phải nói được module: `TargetScan`, không phải `TargetingUtil`.
