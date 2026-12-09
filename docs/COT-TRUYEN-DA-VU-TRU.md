# Cốt truyện Parabol Defense (Năm 3636)

Tài liệu mô tả bối cảnh, dàn nhân vật và các nhánh lựa chọn của 3 chương trong `chapter1.json`, `chapter2.json` và `chapter3.json`.

## 1. Bối cảnh và dàn nhân vật

Năm 3636, ngay trước kỳ nghỉ lễ lớn của Đại học Bách khoa, sách giáo trình, đề thi, giấy nháp và những tờ điểm F bất ngờ mọc chân nổi loạn khắp sân trường. Lý do rất đơn giản: cả năm học sinh viên toàn vứt sách góc giường, lấy giáo trình làm gối ngủ, gấp giấy nháp thành máy bay và hễ gặp bài khó lại hẹn "để mai làm". Đám sách vở kéo ra **Cổng Parabol** đòi phá cổng, hủy luôn kỳ nghỉ lễ của cả trường.

Tính cách từng nhân vật:

- **Sinh Viên (người chơi)**: lúc 23:47 chỉ định đi bộ ra đầu ngõ mua Bún Bò ăn đêm rồi vô tình thành người gác cổng cuối cùng; bình tĩnh, thực tế, nói chuyện dí dỏm đời thường.
- **Sanbaka**: đội trưởng CLB Cơ Khí, hay trốn ra xưởng ngủ vì lỡ mê hàn robot mà quên bài; luôn cầm cờ lê, thích đặt tên kêu cho đồ tự chế (lắp xong Chiến Giáp Mecha vẫn dư hai con ốc gọi là "ốc dự phòng") và cực kỳ mê Bún Bò không hành.
- **Gấu Băng**: chú gấu trắng sống trong tủ đông kem ở căng tin; nói năng chậm rãi, lễ phép, đánh nhau chỉ vì tiếng súng ngoài sân làm mất giấc ngủ trưa.
- **Phù Thủy Đạn Vòng**: cô đạo diễn văn nghệ cầu toàn trong khu hội trường cũ; mê sắp xếp pháo hoa thẳng hàng đẹp mắt và rất bực khi người chơi chạy né lung tung làm rối đội hình.
- **Giáo Trình Giải Tích I**: quyển sách già khó tính, tức tối vì bị sinh viên dùng làm gối ngủ, vẽ bậy lên bìa và làm bài hay quên `+ C`.
- **Chúa Tể 23:59**: ông chủ giờ chót trên đỉnh Tháp Đồng Hồ, chuyên khóa kim đồng hồ ở 23:59 bằng những câu hẹn "để mai làm" để kỳ nghỉ lễ không bao giờ bắt đầu.

## 2. Chương I: Bảo Vệ Cổng Parabol · Năm 3636

Sinh Viên và Sanbaka giữ vững Cổng Parabol qua 14 đợt quái để chuông báo động kích hoạt lại đồng hồ trên cổng.

### 4 điểm lựa chọn ở Chương I

Mỗi lựa chọn ghi cờ qua `StorySession.recordChoice(beat, chosen)` và nhận vật phẩm qua `GamePanel.applyPendingStoryEffects()`:

1. **Mở đầu (`introScenes` cảnh 4)**:
   - `log_data` (*Ghi chép lại mọi thứ để viết báo tường*): `+150 điểm`, `+2 Giấy nháp`; mở thoại ghi chép ở Wave 3, 13, cảnh `08:00` bài báo tường giải Nhất và là điều kiện mở Tuyến Ẩn.
   - `ask_origin` (*Hỏi chuyện đồ chơi tự chế của CLB Cơ Khí*): `+1 Linh kiện điện tử`, `+1 Trái tim giải tích`; mở thoại chuyện CLB ở Wave 3, 5, 7, 13 và cảnh `08:05` mở tủ xưởng xem bản vẽ "Đồ Án Kỳ Nghỉ".
2. **Cutscene Wave 4 (`stages[3].cutscene`)**:
   - `overclock_core` (*Lôi máy sưởi công suất lớn ra bật luôn*): `HP cổng -15` (tối thiểu 20), `+200 điểm`, `+1 Linh kiện điện tử`, `+1 Lon nước tăng lực`; tạo thêm biến cố vui ở Wave 6 và gọi thêm 1 `Specialist.ROCKET` hộ vệ Gấu Băng ở Wave 8.
   - `steady_shield` (*Đắp thêm bê tông bọc kín Cổng Parabol*): `maxHp cổng +35`, `HP cổng +35`, `+2 Mảnh bê tông`; giữ tường cổng vững chắc qua Wave 6 và Wave 8.
3. **Thoại Wave 7 (`stages[6].dialogue`)**:
   - `face_debt` (*Hẹn xong đêm nay cùng làm nốt bài và đi ăn Bún Bò*): hồi đầy máu người chơi, `+1 Điểm A giải tích`; mở thoại hẹn sáng mai ở Wave 9, đối đáp riêng với Chúa Tể 23:59 ở Wave 11, cảnh `07:58` bàn học gọn gàng và là điều kiện mở Tuyến Ẩn.
   - `tempted_escape` (*Thừa nhận không phải nộp bài cũng sướng*): `+120 điểm`, `+2 Lon nước tăng lực`; khiến Phù Thủy Wave 10 bắn gắt hơn, Chúa Tể 23:59 nhắc lại lời này ở Wave 11 và mở cảnh `07:58` máy bay giấy nháp kẹp vở.
4. **Cutscene Wave 14 (`stages[13].cutscene`)**:
   - `close_rift` (*Đóng cửa cuốn ngay khi thắng*): `maxHp cổng +50`, `HP cổng +50`, `+2 Mảnh bê tông`; mở **Tuyến An Toàn**.
   - `hold_rift` (*Chêm thanh sắt giữ cửa mở kéo Sanbaka ra*): `HP cổng -20` (tối thiểu 25), hồi đầy máu, `+250 điểm`, `+2 Linh kiện điện tử`; xuất hiện thêm 1 `BulletHellBoss` phụ trùm cuối Wave 14 và mở **Tuyến Liều Mạng** hoặc **Tuyến Ẩn Chuông Báo**.

### Ma trận kết thúc Chương I (`epilogueScenes`, 14 beat)

| Beat | Điều kiện (`requiresFlag` / `hideIfFlag`) | Nội dung |
|---|---|---|
| E1 | Luôn hiện (`GATE_DUSK`) | `00:00`: cuốn Giải Tích I chịu thua, chuông báo nghỉ lễ reo vang. |
| E2 | `hideIfFlag: hold_rift` (`SANBAKA_FAREWELL`) | **Tuyến An Toàn**: cửa cuốn đóng sập, Sanbaka kẹt bên trong khu hội trường. |
| E3 | `hideIfFlag: hold_rift` (`SANBAKA_FAREWELL`) | Sanbaka dặn giữ phần tô Bún Bò không hành. |
| E4 | `requiresFlag: hold_rift` (`RIFT_OPEN`) | Hai người chạm tay trước cửa nhưng Chúa Tể 23:59 kéo ngược ba lô Sanbaka lại. |
| E5a | `requiresFlag: hold_rift`, `hideIfFlag: log_data` | **Tuyến Liều Mạng**: Sanbaka đẩy người chơi ra ngoài, hẹn mai đón ở hội trường. |
| E5b | `requiresFlag: hold_rift,log_data`, `hideIfFlag: face_debt` | **Tuyến Liều Mạng (vội vã)**: ném nhầm quyển sổ thay vì bộ đàm. |
| E5c | `requiresFlag: hold_rift,log_data,face_debt` | **Tuyến Ẩn Chuông Báo**: kịp móc chuông định vị tự chế lên quai ba lô Sanbaka. |
| E6 | `requiresFlag: face_debt` (`MORNING_YARD`) | `07:58`: sách vở tự về giá gọn gàng, kèm mẩu giấy hẹn ăn Bún Bò. |
| E7 | `requiresFlag: tempted_escape` (`MORNING_YARD`) | `07:58`: máy bay giấy bay vào cửa sổ nhắc dậy đi tìm Sanbaka. |
| E8a | `requiresFlag: log_data` (`MORNING_YARD`) | `08:00`: bài báo tường ghi "Cố vấn chế tạo siêu cấp: Sanbaka" đoạt giải Nhất. |
| E8b | `requiresFlag: ask_origin` (`MORNING_YARD`) | `08:05`: mở tủ xưởng thấy bản vẽ "Đồ Án Kỳ Nghỉ" ghi chú "Còn thiếu hai con ốc". |
| E9 | Luôn hiện (`CHRONOS_TEASER`) | Chúa Tể 23:59 thách thức người chơi vào khu hội trường đón người. |
| E10 | Luôn hiện (`FINAL_BOSS_TEASER`) | Cuộc gọi bộ đàm của Sanbaka từ Sân Khấu Đạn Vòng. |
| E11 | Luôn hiện (`GATE_DUSK`) | Tổng kết Chương I và lời nhắc thử lại các lựa chọn. |

## 3. Chương II: Sân Khấu Đạn Vòng · Khu Hội Trường

Sáng hôm sau, Sinh Viên cầm bộ đàm vào Khu Hội Trường Cũ đón Sanbaka về ăn sáng (10 đợt).

- **Kế thừa cờ từ Chương I**: `StoryCampaignProgress` giữ cờ `hold_rift` và `log_data` sang Chương II để mở thoại riêng ở `introScenes` và Wave 8.
- **Lựa chọn ở Chương II**:
  - Mở đầu (`introScenes`): `ch2_resonance_tune` (`+200 điểm`, `+2 Linh kiện điện tử`, `+1 Điểm A giải tích`) hoặc `ch2_heavy_gear` (`maxHp cổng +40`, `+2 Mảnh bê tông`, `+1 Bún bò`).
  - Wave 5 (`DEEP_WITCH_ARENA`): `ch2_listen_shadow` (hồi đầy máu, `+2 Lon nước tăng lực`, `+1 Trái tim giải tích`) hoặc `ch2_reject_comparison` (`+250 điểm`, `+2 Linh kiện điện tử`, `+1 Điểm A giải tích`).
  - Wave 10 (`DEEP_WITCH_ARENA`): `ch2_break_seal` (`HP cổng -15`, hồi đầy máu, `+300 điểm`, `+2 Trái tim giải tích`, thêm 1 `Specialist.PILOT` hộ vệ) hoặc `ch2_stabilize_anchor` (`maxHp cổng +50`, `+3 Mảnh bê tông`, `+1 Linh kiện điện tử`).
- **Trùm chính (`TouhouBoss`, Wave 10)**: Phù Thủy Đạn Vòng với 4 màn pháo hoa đổi màu liên tục.
- **Kết chuyển sang Chương III**: Sanbaka thoát ra khỏi cánh gà nhưng hai trụ đồng hồ giáng xuống chặn đường về cổng trường, mở lối lên Tháp Đồng Hồ cùng bản vẽ **Chiến Giáp Mecha**.

## 4. Chương III: Đỉnh Tháp Đồng Hồ 23:59

Trận chiến 10 đợt trên sân thượng Tháp Đồng Hồ với `CalculusBookBoss` (Wave 7), `TouhouBoss` (Wave 8) và **Chúa Tể 23:59** (`ChronosOverlordBoss`, Wave 10).

- **Mở đầu (`introScenes`)**: `ch3_rush_pylons` (`+250 điểm`, `+2 Linh kiện điện tử`, `+2 Lon nước tăng lực`) hoặc `ch3_fortify_gate` (`maxHp cổng +60`, `+3 Mảnh bê tông`, `+2 Giấy nháp`).
- **Đồ Án Kỳ Nghỉ (`MECHA_AWAKENING`, Wave 5)**: Sanbaka hoàn thiện **Chiến Giáp Mecha** (`BattleMecha`, vẫn dư hai con ốc gọi là "ốc dự phòng") với 2 chế độ:
  - `ch3_overload_mecha`: cấp `BATTLE_MECHA`, `+350 điểm`, `+2 Trái tim giải tích`, `HP cổng -20`, thêm hộ vệ `BulletHellBoss` ở Wave 10.
  - `ch3_sync_mecha`: cấp `BATTLE_MECHA`, hồi đầy máu, `maxHp cổng +40`, `+2 Điểm A giải tích`.
- **Kết thúc rẽ nhánh (`epilogueScenes`)**:
  - `ch3_ending_return`: cả hai ra thẳng quán Bún Bò trước khi hết quẩy nóng và bước vào kỳ mới.
  - `ch3_ending_guide`: Sanbaka lập "Biệt Đội Gác Cổng Parabol" nhắc các khóa sau làm bài sớm để khỏi lỡ kỳ nghỉ lễ.
  - **Tuyến Ẩn Giải Nhất CLB** (`hold_rift,log_data,face_debt`): Chiến Giáp Mecha thắng giải Nhất hội thi sáng tạo trường, dưới đế cúp khắc chữ `'S.'` và hình vẽ tô Bún Bò nhỏ xíu.
