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

## Cài đặt

- Doc Java: dev.java
- Git tutorial: https://www.youtube.com/watch?v=y-an0v208A0
- Maven: https://maven.apache.org/run.html
- Cài Maven: `winget install Apache.Maven`. Nếu không được thì tải binary ở https://maven.apache.org/download.cgi rồi thêm thư mục `bin` vào PATH.

## Bản tích hợp để chơi thử

Trong sân, nhấn **1** để đặt bao cát (10 điểm) hoặc **2** để đặt tháp pháo (40 điểm) trước mặt. Nhấn **Tab** để mở túi đồ. Đi qua khoảng trống giữa hai trụ cổng bên trái để vào xưởng, quay ra bằng lối bên phải xưởng.

Giải tích 1 xuất hiện từ wave 1. Đại số, Giải tích 2, Giữa kỳ, Giải tích 3 và Bài tập lớn lần lượt được thêm vào danh sách quái từ wave 2 đến wave 6. Ice Bear xuất hiện cùng từng lượt quái. Cuối wave 5 và 10 có thêm BulletHellBoss.
