<div align="center">

# 🎓 Parabol Defense

### Bách Khoa đang bị công thức giải tích bao vây. Hãy bảo vệ Cổng Parabol!

**Game thủ thành 2D · Java 21 · Swing · Maven · Đồ án Lập trình hướng đối tượng**

[Giới thiệu](#-giới-thiệu) · [Tính năng](#-tính-năng) · [Cài đặt](#-cài-đặt-và-chạy) · [Điều khiển](#-điều-khiển) · [Thiết kế OOP](#-thiết-kế-hướng-đối-tượng)

</div>

---

## 🕹️ Giới thiệu

Lúc 23:59 đêm cuối hạn đăng ký học lại tại Đại học Bách khoa, một thí nghiệm Bài Tập Lớn bị lỗi biến **Cổng Parabol** thành tiêu điểm hội tụ của hàng nghìn vũ trụ song song. Từ khe nứt đa vũ trụ tràn ra hàng loạt quái vật nợ môn — từ Hồn Ma Deadline, Điểm F, Giải tích cho đến những Boss đáng gờm.

Đồng hành cùng **Sanbaka**, bạn phải chiến đấu, thu thập tài nguyên, chế tạo công trình phòng thủ và nâng cấp vũ khí để cầm cự qua từng đợt quái.

> **Mục tiêu:** sống sót, bảo vệ Cổng Parabol và đánh bại các Boss.

## ✨ Tính năng

- **Chiến đấu top-down theo đợt:** di chuyển, né tránh, đặt công trình phòng thủ trên sân, sử dụng nhiều loại vũ khí và chiêu cuối.
- **Hai chế độ chơi:** trải nghiệm chiến dịch cốt truyện 3 chương hoặc thử sức với chế độ Vô tận.
- **Nhiều loại kẻ địch và Boss:** mỗi loại có cách tấn công và thử thách riêng.
- **Xưởng:** chế tạo trang bị và công trình phòng thủ, mua Bún bò hồi máu, đồng thời mua và nâng cấp vũ khí (cần đủ số đòn trúng và xu).
- **Quản lý tài nguyên:** thu thập nguyên liệu từ quái và lựa chọn công thức phù hợp.
- **Hướng dẫn trong game:** làm quen với thao tác và các khu chức năng.
- **Tùy chỉnh âm lượng:** chỉnh âm lượng chung cho nhạc nền và hiệu ứng trong mục **Cài đặt** ở màn hình chính hoặc **Tùy chọn âm lượng** khi tạm dừng.

## 🧰 Công nghệ

| Thành phần | Sử dụng |
| --- | --- |
| Ngôn ngữ | Java 21 |
| Giao diện và vòng lặp game | Java Swing / AWT |
| Quản lý build | Apache Maven |
| Dữ liệu cấu hình | JSON (Jackson Core) và tài nguyên trong `Game/src/main/resources` |

## 👥 Nhóm thực hiện

**Nhóm số 6 · 5 thành viên**

| Mã số sinh viên | Tên thành viên | Nhiệm vụ |
| --- | --- | --- |
| 202516200 | Nguyễn Khánh Nam | Thiết kế đồ họa; cân bằng game; kiểm thử game. |
| 202516165 | Phạm Lê Đức Mạnh | Thiết kế quái, boss, công trình chiến đấu, cốt truyện, nâng cấp UI, màn hình chờ. |
| 202516010 | Phan Viết Bách | Xây dựng ý tưởng game, làm prototype các tính năng cốt lõi, thiết kế Gameplay, sửa đổi và tối ưu Gameplay. |
| 202516205 | Nguyễn Trí Nghĩa | Phụ trách sound effect, thiết kế cơ chế quái, kiểm thử game. |
| 202516122 | Phạm Trần An Huy | Thiết kế hệ thống bàn chế tạo; thiết kế hệ thống vật phẩm rơi từ quái; kiểm thử game; làm báo cáo. |

## 🚀 Cài đặt và chạy
Test nhanh game không cần tải source code các bạn tải file jar ở phần Release nhé: https://github.com/bach137here/ParabolDefense_GameProject/releases/tag/v1.1

### Yêu cầu

- JDK 21 trở lên
- Apache Maven
- Git (nếu clone repository)

### Chạy game

Từ thư mục gốc repository:

```bash
cd Game
mvn clean compile exec:java
```

Điểm vào chương trình là `game.Game`. Maven khai báo lớp này làm main class trong `Game/pom.xml`.

### Chạy kiểm tra

Các bài kiểm tra trong `Game/src/test/java/` là chương trình độc lập dùng `assert` của Java (không dùng JUnit). Cách nhanh nhất là chạy script có sẵn — nó biên dịch `src/main` + `src/test` rồi chạy **tất cả** lớp kiểm tra, không cần Maven:

```bash
scripts/verify.sh              # chạy hết
scripts/verify.sh CombatCheck  # chỉ chạy lớp có tên khớp
```

Muốn chạy một lớp bằng Maven như trước:

```bash
cd Game
mvn test-compile exec:exec "-Dexec.classpathScope=test" "-Dexec.executable=java" "-Dexec.args=-ea -Djava.awt.headless=true -cp %classpath game.AudioCheck"
```

Bộ kiểm tra hiện có: `game.CombatCheck` (chạy hết 41 bài và báo cáo mọi lỗi kèm số dòng), `game.MechaBossSuiteCheck`, `entity.monster.IceBearBossCheck`, `ui.ResultMenuCheck`, `ui.TitleAndIntroCheck`, `game.AudioCheck`, `game.ShowDemoCheck`.

## 🎮 Điều khiển

| Phím | Tác vụ |
| --- | --- |
| `WASD` / `↑↓←→` | Di chuyển và điều hướng |
| `SPACE` | Bắn / Chém / Đặt súng máy |
| `1 - 6` | Đổi nhanh ô vũ khí / vật phẩm |
| `SHIFT` | Lướt né |
| `E` | Tương tác / Quản lý công trình |
| `B` | Mở túi đồ |
| `Q` | Thả vũ khí / vật phẩm đang chọn |
| `F` | Kích hoạt chiêu cuối (Ulti) |
| `X` | Hủy đặt công trình |
| `ESC` | Tạm dừng trò chơi |
| `F11` | Bật / tắt toàn màn hình |

Khi tạm dừng, chọn **Hướng dẫn chơi** để xem lại hướng dẫn điều khiển. Chọn **Tùy chọn âm lượng** để chỉnh âm lượng chung cho nhạc nền và hiệu ứng.

## 🧭 Cấu trúc dự án

```text
Game/src/main/java/
├── entity/              # Thực thể trong thế giới game
│   ├── combat/          # Cơ chế chiến đấu dùng chung (TargetScan)
│   ├── defense/         # Công trình phòng thủ và Mecha
│   ├── monster/         # Quái thường và Boss (Boss = lớp cơ sở của mọi boss)
│   └── workshop_items/  # Vật thể tương tác trong Xưởng (Bàn chế tạo)
├── game/                # Vòng lặp, trạng thái, input, âm thanh, bản đồ
├── item/                # Túi đồ, trang bị, công thức chế tạo và vật phẩm
│   └── weapon/          # Lớp cơ sở Weapon và các loại vũ khí
├── story/               # Dữ liệu và tiến trình cốt truyện
├── ui/                  # Màn hình tiêu đề, HUD, menu và hội thoại
├── view/                # Hình học màn hình (Viewport)
├── wave/                # Tạo và điều phối các đợt quái
└── world/               # Trạng thái thế giới (World) và ví tiền (Wallet)

Game/src/main/resources/  # Hình ảnh, âm thanh và dữ liệu JSON
Game/src/test/java/       # Các chương trình kiểm tra tự động của dự án
scripts/verify.sh         # Biên dịch + chạy toàn bộ kiểm tra, không cần Maven
```

## 🧩 Thiết kế hướng đối tượng

Dự án áp dụng các nguyên lý lập trình hướng đối tượng xuyên suốt kiến trúc game:

- **Trừu tượng hóa:** `Entity` là lớp cơ sở trừu tượng cho các thực thể trong game; `Monster`, `Defense` và `Weapon` cung cấp khung hành vi chung cho từng nhóm đối tượng chuyên biệt.
- **Kế thừa:** `Player`, `Projectile`, `Monster` và `Defense` kế thừa từ `Entity`; các loại quái và công trình cụ thể mở rộng từ `Monster` và `Defense`.
- **Đa hình:** các loại vũ khí kế thừa `Weapon` cung cấp cách tính sát thương, đạn và hành vi riêng thông qua các phương thức được override; những thực thể có thể nhận sát thương tuân theo hợp đồng `Damageable`.
- **Đóng gói:** `Inventory` và `Equipment` quản lý việc thêm, tiêu thụ và nâng cấp vật phẩm thông qua các phương thức của chính chúng, thay vì để nơi sử dụng tự quản lý dữ liệu nội bộ.
- **Composition:** `GamePanel` phối hợp các module `world.World` (công trình, bom, đạn, thứ tự vẽ), `world.Wallet` (xu và điểm), `wave.WaveManager`, `item.ItemManager`, `game.TutorialManager`, `ui.HUD` để vận hành một phiên chơi.
- **Template method:** `entity.monster.Boss` giữ vòng đời trận boss dùng chung (luật sát thương Cổng, rơi lõi, seam vẽ HUD); boss cụ thể chỉ khai kỹ năng của mình.
- **Đa hình thay cho `instanceof`:** `Monster.canBeTargeted()` cho biết một con quái có đang là mục tiêu hợp lệ; `Specialist` override để loại binh chủng đang bay xuống. Trước đây luật này bị chép ở 16 nơi.

Xem `docs/ARCHITECTURE.md` để biết bản đồ module và lý do đằng sau từng seam, `docs/adr/` cho các quyết định kiến trúc, `GLOSSARY.md` cho từ vựng dùng thống nhất.

## 📂 Một số lớp đáng chú ý

| Lớp | Vai trò |
| --- | --- |
| `game.Game` | Khởi chạy ứng dụng Swing |
| `game.GamePanel` | Điều phối vòng lặp và trạng thái chính của game |
| `entity.Player` | Trạng thái và hành động của người chơi |
| `entity.defense.Defense` | Lớp cơ sở cho công trình phòng thủ |
| `entity.monster.Monster` | Lớp cơ sở cho các loại quái |
| `item.Inventory` / `item.Equipment` | Quản lý vật phẩm, trang bị và nâng cấp |
| `wave.WaveManager` | Điều phối vòng đời các đợt quái |
| `ui.TitleScreen` / `ui.GameMenu` | Màn hình tiêu đề và menu trong game |

## 🎵 Ghi nhận tài nguyên

Nhạc nền của Kevin MacLeod được sử dụng theo giấy phép CC BY 4.0, và một số hiệu ứng âm thanh lấy từ Freedoom 0.13.0 theo giấy phép BSD 3-Clause (cùng các bản nhạc riêng của dự án). Xem đầy đủ thông tin tác phẩm và giấy phép tại [`Game/src/main/resources/sounds/CREDITS.txt`](Game/src/main/resources/sounds/CREDITS.txt).

## 🤝 Đồ án học tập

Dự án được xây dựng để thực hành Java và các nguyên lý lập trình hướng đối tượng trong một sản phẩm có thể chạy và tương tác. Khi đóng góp, hãy giữ thay đổi tập trung, cập nhật test hoặc tài liệu liên quan và kiểm tra bằng Maven trước khi gửi pull request.
