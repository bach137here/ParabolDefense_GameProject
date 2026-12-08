HUST Tower Defense (Game Thủ Thành Sinh Viên Bách Khoa)

Một tựa game Tower Defense (Thủ thành) 2D được lập trình hoàn toàn bằng ngôn ngữ Java, lấy cảm hứng từ hành trình học tập đầy thử thách nhưng cũng không kém phần thú vị của sinh viên Đại học Bách khoa Hà Nội (HUST).

# Mô tả ngắn gọn

Trong game, người chơi sẽ hóa thân thành một sinh viên Bách khoa kiên cường, vận dụng các "vũ khí học tập" (tháp phòng thủ) để chống lại các đợt tấn công dồn dập của "trượt môn" (bài tập về nhà, bài tập lớn, điểm danh đột xuất,...) và đánh bại các kỳ thi / Boss đầy cam go.

# Thể loại & Công nghệ

Thể loại: Tower Defense (Thủ thành) 2D, Chiến thuật.

Ngôn ngữ lập trình: Java.

# Nội dung & Tính năng chính

1. Chế độ Cốt truyện (Story Mode)

Bảo vệ "Nhà chính" đại diện cho từng môn học đại cương và chuyên ngành.

Vượt qua các đợt quái (waves) đặc trưng của môn học.

Hạ gục Boss giữa kỳ và Boss cuối kỳ để "pass môn" thành công và mở khóa các môn học tiếp theo trong lộ trình đào tạo.

2. Chế độ Vô tận (Endless / Retake Mode)

Thử thách sinh tồn không hồi kết nhằm bảo vệ mục tiêu tối thượng: "Bằng Tốt Nghiệp Xuất Sắc" / "CPA 4.0".

Cạnh tranh điểm số trực tiếp với các người chơi khác trên bảng xếp hạng.

# Mục tiêu & Kết quả đạt được

Hoàn thiện một tựa game thủ thành 2D chạy mượt mà trên nền tảng Java.

Xây dựng hệ thống cơ chế màn chơi phong phú và có chiều sâu:

Hệ thống tính toán sát thương đa dạng.

Cơ chế quản lý kinh tế, tài nguyên trong game.

Hệ thống phân tầng quái vật và Boss với các kỹ năng riêng biệt.

Tích hợp hệ thống lưu trữ và hiển thị Bảng xếp hạng thành tích (Leaderboard).

# Cổng Parabol

Game phòng thủ top-down theo wave (bài tập nhóm OOP, Java Swing + Maven).

Kế hoạch, phân công và roadmap: [docs/KE-HOACH.md](docs/KE-HOACH.md)

## Chạy game


```
cd game; mvn clean compile exec:java
```

Nhạc nền của Kevin MacLeod được sử dụng theo giấy phép CC BY 4.0. [Nguồn nhạc và giấy phép](Game/src/main/resources/sounds/CREDITS.txt)

## Cài đặt

- Doc Java: dev.java
- Git tutorial: https://www.youtube.com/watch?v=y-an0v208A0
- Maven: https://maven.apache.org/run.html
- Cài Maven: `winget install Apache.Maven`. Nếu không được thì tải binary ở https://maven.apache.org/download.cgi rồi thêm thư mục `bin` vào PATH.

## Bản tích hợp để chơi thử

Di chuyển bằng **WASD**, tấn công bằng **Space**, đổi ô vũ khí bằng **1–3**. Nhấn **E** để tương tác hoặc mở túi đồ. Chọn mìn rồi nhấn **E** để đặt dưới chân. Mìn nổ khi quái mặt đất giẫm lên. Chọn súng máy rồi nhấn **Space** để mở khung đặt xuống sân, nhấn **Space** (hoặc **E**) lần nữa để xác nhận đặt và **X** để hủy.

Hạ 12 quái để nạp đầy **Ulti**, rồi nhấn **F** ngoài sân. Súng ngắn bắn ba loạt đạn tỏa tròn. Kiếm cho 20 giây bất tử và khóa đổi vũ khí. Búa tạo sáu chấn động để lại lửa. Súng máy đặt sàn bắn năm tia mỗi phát trong 20 giây. Đạn súng điện có bán kính gấp ba và phóng điện dây chuyền trong 20 giây.

Trong xưởng, **bàn vũ khí** cho mua bằng điểm. Để nâng cấp, đánh trúng quái 8, 16 hoặc 24 lần bằng chính vũ khí đó, hoặc dùng nguyên liệu hiển thị trên bàn. Khi đủ số đòn trúng, người chơi giữ lại nguyên liệu.

**Bàn chế tạo** có bốn trang bị tự hoạt động ngoài sân. Mỗi món chế tạo được một lần trong một ván.

| Trang bị | Nguyên liệu | Tác dụng |
| --- | --- | --- |
| Trái tim Bách khoa | 2 Trái tim giải tích + 1 Điểm A giải tích | Ba linh thú theo chân và đánh quái |
| Sách phép thuật | 2 Điểm A giải tích + 2 Giấy nháp | Vòng độc làm chậm quái và gây sát thương mỗi nửa giây |
| Người yêu Bách khoa | 1 Trái tim giải tích + 2 Linh kiện điện tử | Đồng đội dùng kiếm và chặn một đòn mỗi ba giây khi đứng gần |
| Pháo bắn | 3 Mảnh bê tông + 3 Linh kiện điện tử | Tự nhắm quái gần nhất trong tầm, đạn rơi sau một giây và để lại lửa |
