# ADR-0004 — Bộ kiểm tra dùng harness chung, không thêm JUnit

- **Trạng thái:** đã chấp nhận

> **Tình trạng thực hiện (2026-12-12):** `scripts/verify.sh` đã có; `CombatCheck.main()` chạy hết và báo mọi lỗi kèm số dòng; 6 kỳ vọng cũ đã được đồng bộ với gameplay hiện hành. `harness/TestRun` đã tách (chạy hết, gom lỗi, báo cáo một lần); phần dựng thế giới/giả lập input (`GameHarness`) vẫn chưa gom — xem §4 tài liệu kiến trúc.

- **Ngày:** 2026-12-12
- **Liên quan:** ứng viên 4, 5, 6 của báo cáo rà soát kiến trúc; README mục "Chạy kiểm tra"

## Bối cảnh

`Game/pom.xml` chỉ khai `jackson-core`, không có JUnit, không có Surefire. Tám file trong
`Game/src/test/java/` là các chương trình `public static void main` dùng `assert` của Java, phải chạy
bằng `mvn test-compile exec:exec` và **đổi tên lớp bằng tay** cho từng lần:

- Không có lớp fixture/harness chung. Mỗi file tự khai lại `new GamePanel()` (~15 chỗ), helper bấm
  phím (3 bản: `CombatCheck.press:26`, `MechaBossSuiteCheck.pressKey:42`, `TitleAndIntroCheck.pressKey:21`),
  helper click (2 bản), helper render PNG (3 bản).
- `CombatCheck` 1.912 dòng chỉ có ~120 dòng là harness dùng lại được (khoảng 6%).
- Để kiểm tra state bên trong, test phải soi field `private` bằng reflection
  (`CombatCheck.readIntField:1671-1675`), tức đang test *vượt qua* interface — dấu hiệu module sai hình dạng.
- State tĩnh toàn tiến trình (`SoundEffect:33-38`, `StoryRegistry:19,43`) và I/O đĩa trong constructor
  (`StoryCampaignProgress:21-25,76-104`) làm kết quả khác nhau giữa các lần chạy.

Máy phát triển hiện tại còn có Maven hỏng (`Could not find or load main class
org.codehaus.plexus.classworlds.launcher.Launcher`), nên quy trình chạy test trong README không dùng
được ngay.

## Quyết định

1. Thêm **`test/harness/GameHarness.java`** làm seam cho mọi bài kiểm tra: dựng thế giới, gõ phím,
   click, chạy tick, render ra `BufferedImage`, và các hàm assert theo tick.
2. Giữ **không phụ thuộc JUnit** ở giai đoạn này: harness trả về kết quả và ném `AssertionError`, chạy
   được bằng `java -ea`. Lý do: không thêm dependency mới cho một đồ án đang nộp, và bộ kiểm tra hiện
   có vẫn chạy được trong lúc chuyển tiếp.
3. Thêm **`scripts/verify.sh`**: biên dịch `src/main` + `src/test` bằng `javac` với classpath Jackson
   trong `~/.m2`, chạy mọi lớp kiểm tra, in PASS/FAIL — để việc kiểm chứng không phụ thuộc Maven.
4. Từ nay state cần kiểm tra phải lộ ra qua **interface của module tương ứng** (`World`, `Wallet`,
   `Boss`), không đọc bằng reflection.

## Hệ quả

- **Tốt:** thêm một bài kiểm tra = viết một hàm dùng harness, không dựng lại thế giới.
- **Tốt:** hai adapter của harness đã có thật và đều dùng được: headless (`BufferedImage`) và có cửa
  sổ + vòng lặp thật — đây là seam thật theo nguyên tắc "hai adapter mới đáng dựng seam".
- **Tốt:** chạy được trên máy không có Maven.
- **Xấu:** không có báo cáo test chuẩn (XML) như Surefire; phải tự đọc output.
- **Xấu:** reflection hiện có trong test cũ vẫn còn, cần dọn dần khi module tương ứng có interface.

## Phương án đã cân nhắc và loại

- **Thêm JUnit 5 qua Maven.** Loại ở giai đoạn này: Maven trên máy đang hỏng, thêm dependency khi
  chưa có mạng/ kho ổn định sẽ làm bộ kiểm tra không chạy được — rủi ro lớn hơn lợi ích trước hạn nộp.
  ADR này có thể bị thay thế khi Maven được sửa; harness là seam đúng cho cả hai lựa chọn.
- **Viết một test runner tự chế quét annotation.** Loại: bắt chước framework là việc thừa; `main` +
  `assert` đủ cho quy mô đồ án.
