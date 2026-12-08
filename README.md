<div align="center">

# 🎓 Parabol Defense

### Bách Khoa đang bị công thức giải tích bao vây. Hãy bảo vệ Cổng Parabol!

**Game thủ thành 2D · Java 21 · Swing · Maven · Đồ án Lập trình hướng đối tượng**

[Giới thiệu](#-giới-thiệu) · [Tính năng](#-tính-năng) · [Cài đặt](#-cài-đặt-và-chạy) · [Điều khiển](#-điều-khiển) · [Thiết kế OOP](#-thiết-kế-hướng-đối-tượng)

</div>

---

## 🕹️ Giới thiệu

Trong một chiều không gian khác, năm 3636, Đại học Bách khoa rơi vào hỗn loạn: Giải tích 1, Giải tích 2 và những thế lực đáng sợ hơn đã hóa thành quái vật. Sinh viên bị khuất phục, còn chúng đang tiến gần đến mục tiêu cuối cùng — **Cổng Parabol**.

Bạn vào vai người bảo vệ cuối cùng. Hãy chiến đấu, thu thập tài nguyên, chế tạo công trình và nâng cấp vũ khí để cầm cự qua từng đợt quái.

> **Mục tiêu:** sống sót, bảo vệ cổng và đánh bại các Boss.

## ✨ Tính năng

- **Chiến đấu top-down theo đợt:** di chuyển, né tránh, sử dụng nhiều loại vũ khí và chiêu cuối.
- **Hai chế độ chơi:** trải nghiệm phần cốt truyện hoặc thử sức với chế độ Vô tận.
- **Nhiều loại kẻ địch và Boss:** mỗi loại có cách tấn công và thử thách riêng.
- **Xưởng nâng cấp:** chế tạo vật phẩm, đặt công trình phòng thủ và nâng cấp vũ khí bằng xu hoặc thành tích chiến đấu.
- **Quản lý tài nguyên:** thu thập nguyên liệu từ quái và lựa chọn công thức phù hợp.
- **Hướng dẫn trong game:** làm quen với thao tác và các khu chức năng.
- **Tùy chỉnh âm lượng:** chỉnh âm lượng nhạc và hiệu ứng trong menu Tùy chọn, kể cả khi tạm dừng.

## 🧰 Công nghệ

| Thành phần | Sử dụng |
| --- | --- |
| Ngôn ngữ | Java 21 |
| Giao diện và vòng lặp game | Java Swing / AWT |
| Quản lý build | Apache Maven |
| Dữ liệu cấu hình | JSON và tài nguyên trong `src/main/resources` |

## 👥 Nhóm thực hiện

**Nhóm số 6 · 5 thành viên**

| Mã số sinh viên | Tên thành viên | Nhiệm vụ |
| --- | --- | --- |
| 202516200 | Nguyễn Khánh Nam | Thiết kế đồ hoạ; cân bằng game; kiểm thử game. |
| 202516165 | Phạm Lê Đức Mạnh | Thiết kế quái, boss, công trình chiến đấu, cốt truyện, nâng cấp UI, màn hình chờ. |
| 202516010 | Phan Viết Bách | Xây dựng ý tưởng game, làm prototype các tính năng cốt lõi, thiết kế Gameplay, sửa đổi và tối ưu Gameplay. |
| 202516205 | Nguyễn Trí Nghĩa | Phụ trách sound effect, thiết kế cơ chế quái, kiểm thử game. |
| 202516122 | Phạm Trần An Huy | Thiết kế hệ thống bàn chế tạo; thiết kế hệ thống vật phẩm rơi từ quái; kiểm thử game; làm báo cáo. |

## 🚀 Cài đặt và chạy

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

```bash
cd Game
mvn clean test
```

## 🎮 Điều khiển

| Phím | Tác vụ |
| --- | --- |
| `W A S D` hoặc `↑ ↓ ← →` | Di chuyển; điều hướng trong menu |
| `SPACE` | Tấn công bằng vũ khí đang chọn hoặc sử dụng vật phẩm đang chọn |
| `1`–`6` | Chọn ô vũ khí / vật phẩm trên thanh nhanh |
| `SHIFT` | Lướt né |
| `B` | Mở túi đồ |
| `E` | Tương tác với xưởng, trạm hoặc công trình |
| `F` | Kích hoạt chiêu cuối |
| `X` | Hủy thao tác đặt công trình |
| `ESC` | Tạm dừng / quay lại |
| `F11` | Bật hoặc tắt toàn màn hình |

Khi tạm dừng, chọn **Hướng dẫn chơi** để xem lại hướng dẫn điều khiển. Chọn **Tùy chọn âm lượng** để chỉnh âm lượng nhạc và hiệu ứng.

## 🧭 Cấu trúc dự án

```text
Game/src/main/java/
├── entity/       # Thực thể trong thế giới game
│   ├── defense/  # Công trình phòng thủ và Mecha
│   ├── monster/  # Quái thường và Boss
│   └── ...
├── game/         # GamePanel, vòng lặp, trạng thái, input, âm thanh và bản đồ
├── item/         # Túi đồ, trang bị, công thức chế tạo và vật phẩm
├── story/        # Dữ liệu và tiến trình cốt truyện
├── ui/           # Màn hình tiêu đề, HUD, menu và hội thoại
└── wave/         # Tạo và điều phối các đợt quái

Game/src/main/resources/  # Hình ảnh, âm thanh và dữ liệu JSON
Game/src/test/java/       # Các chương trình kiểm tra và kiểm thử của dự án
```

## 🧩 Thiết kế hướng đối tượng

Một số ví dụ có thể dùng khi trình bày:

- **Trừu tượng hóa:** `Entity` là lớp cơ sở trừu tượng cho các thực thể trong game; `Defense` và `Weapon` cung cấp những hành vi chung cho các nhóm đối tượng chuyên biệt.
- **Kế thừa:** `Player`, `Projectile` và các loại quái kế thừa từ `Entity`; các loại công trình cụ thể kế thừa từ `Defense`.
- **Đa hình:** các loại vũ khí có thể cung cấp cách tính sát thương, đạn và hành vi riêng thông qua các phương thức được override; những thực thể có thể nhận sát thương tuân theo hợp đồng `Damageable`.
- **Đóng gói:** `Inventory` và `Equipment` quản lý việc thêm, tiêu thụ và nâng cấp vật phẩm thông qua các phương thức của chính chúng, thay vì để nơi sử dụng tự quản lý các quy tắc đó.
- **Composition:** `GamePanel` phối hợp các thành phần như `WaveManager`, `ItemManager`, `TutorialManager`, `HUD` và các màn hình giao diện để vận hành một phiên chơi.

Các ví dụ trên là điểm bắt đầu để đọc code; khi thuyết trình, hãy mở lớp tương ứng và giải thích trách nhiệm cũng như cách các đối tượng phối hợp với nhau.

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

Nhạc nền của Kevin MacLeod được sử dụng theo giấy phép CC BY 4.0. Xem thông tin tác phẩm và giấy phép tại [`Game/src/main/resources/sounds/CREDITS.txt`](Game/src/main/resources/sounds/CREDITS.txt).

## 🤝 Đồ án học tập

Dự án được xây dựng để thực hành Java và các nguyên lý lập trình hướng đối tượng trong một sản phẩm có thể chạy và tương tác. Khi đóng góp, hãy giữ thay đổi tập trung, cập nhật test hoặc tài liệu liên quan và kiểm tra bằng Maven trước khi gửi pull request.
