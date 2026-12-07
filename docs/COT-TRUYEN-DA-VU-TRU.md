# Cốt Truyện Đa Vũ Trụ Bách Khoa (`Dị Điểm Parabol · 23:59`)

Tài liệu thiết kế nội dung cho Chương I (đã cài đặt trong `chapter1.json`) và dàn ý mở rộng cho Chương II – Chương III.

---

## 1. Tóm tắt Chương I & Chất liệu khoa học

### Tiền đề câu chuyện
Lúc **23:47** đêm cuối hạn đăng ký học lại, nhân vật chính (đang nợ 3 môn: Giải Tích I, Đại Số, Vật Lý Đại Cương) ngồi canh máy gia tốc mini cho Bài Tập Lớn tại phòng Lab. Khi kích hoạt chùm năng lượng nhắm vào tiêu điểm **Cổng Parabol**, hệ thống báo **"PHÁT HIỆN 2.359 VŨ TRỤ SONG SONG"**.

Từ khe nứt rơi ra **Sanbaka** — một cô gái tự nhận là "đi lạc chuyên nghiệp giữa các vũ trụ", mang theo lời cảnh báo: những con quái vật (Hồn Ma Deadline, Điểm F, Bài Tập Lớn...) chính là khối nợ học phần của hàng nghìn phiên bản người chơi ở các vũ trụ khác bị hút về tiêu điểm.

### Các khái niệm khoa học được lồng ghép

| Khái niệm | Cách dùng trong cốt truyện | Xuất hiện ở |
|---|---|---|
| **Gương Parabol & Tiêu điểm** | Mọi tia song song chiếu vào parabol đều hội tụ về một điểm; tai nạn BTL biến Cổng Parabol thành tiêu điểm hội tụ các vũ trụ song song. | Intro Cảnh 2 |
| **Giãn nở thời gian (Thuyết tương đối)** | Gần dị điểm 23:59, thời gian bị kéo giãn — một khoảnh khắc ngoài đời thực trở thành cả đêm chiến đấu trước hạn 00:00. | Intro Cảnh 4 |
| **Định luật bảo toàn (nhại hài hước)** | "Định luật bảo toàn deadline": deadline không tự sinh ra, không tự mất đi, chỉ chuyển từ vũ trụ này sang vũ trụ khác. | Intro Cảnh 3, Wave 2 |
| **Không độ tuyệt đối (−273,15°C)** | Vũ trụ của Gấu Băng nơi mọi chuyển động phân tử và ý chí học hành đều đóng băng; đối lập với lời khuyên "đừng bao giờ đứng yên". | Wave 4 Cutscene, Wave 12 |
| **Ép xung từ trường & Xung tụ điện** | Hạ Giải Tích I làm sụp mỏ neo khe nứt, còn tụ điện máy gia tốc giữ 1 xung cuối để khóa chặt tiêu điểm hoặc đảo pha ghìm khe nứt mở thêm vài giây. | Wave 4 & Wave 14 Cutscene |
| **Giao thoa khe Young** | Đạn của Phù thủy Đạn Vòng tạo vân sáng/vân tối: đi vào vân tối để né đạn. | Wave 5 |
| **Con mèo của Schrödinger & Sụp hàm sóng** | Sanbaka nợ 5 môn ở vũ trụ cũ, tồn tại ở trạng thái chồng chập ("vừa là sinh viên, vừa đã bị buộc thôi học") và mờ dần khi không còn ai quan sát. | Wave 7 Cutscene, Epilogue E2 |
| **Định luật II Nhiệt động lực học (Entropy)** | Entropy của phòng ký túc, bàn học và lịch thi luôn tăng nếu không bỏ công dọn dẹp/ôn tập. | Wave 9 |
| **Cộng hưởng & Dao động cưỡng bức** | Phù thủy Đạn Vòng đợt 10 bắt nhịp với tần số khe nứt (hoặc với dao động tâm lý của người chơi ở nhánh `tempted_escape`). | Wave 10 |
| **Chân trời sự kiện** | Ranh giới mà sau đó thời gian bị bẻ cong — nơi **Chúa Tể 23:59** (`ChronosOverlordBoss`) lộ diện. | Wave 11 Cutscene, Epilogue E9 |
| **Giới hạn một phía** | Giáo trình Giải Tích I khẳng định giới hạn khi $t \to 00:00$ không tồn tại; Sanbaka đáp trả bằng giới hạn một phía: chỉ cần tiến về phía trước. | Wave 14 Dialogue |

---

## 2. Hệ thống 4 điểm lựa chọn & Ảnh hưởng trực tiếp trong game

Mỗi lựa chọn sử dụng `StorySession.recordChoice(beat, chosen)` (gỡ cờ cũ nếu bấm `◀ Cảnh trước` chọn lại) và kích hoạt hiệu ứng một lần qua `GamePanel.applyPendingStoryEffects()` cùng rẽ nhánh thoại/trận đánh:

1. **Mở đầu — Cảnh 4 (`introScenes`)**:
   - `log_data` (*Ghi số liệu BTL*): `+150 điểm`, `+2 Giấy nháp`; mở nhánh thoại thực nghiệm ở Wave 3, 5, 13; điều kiện cần để mở **Tuyến Ẩn Neo Lượng Tử** và cảnh `08:00` sáng hôm sau.
   - `ask_origin` (*Hỏi nguồn gốc Sanbaka*): `+1 Linh kiện điện tử`, `+1 Trái tim giải tích`; mở nhánh thoại ký ức ở Wave 3, 5, 7 (Sanbaka giữ lời kể), Wave 13 và cảnh `08:05` tra hồ sơ phòng Lab.
2. **Giữa trận — Cutscene Wave 4 (`stages[3].cutscene`)**:
   - `overclock_core` (*Ép xung máy gia tốc*): `HP cổng -15` (tối thiểu 20), `+200 điểm`, `+1 Linh kiện điện tử`, `+1 Lon nước tăng lực`; làm dư chấn nhiệt ở Wave 6 và gọi thêm 1 `Specialist.ROCKET` hộ vệ Gấu Băng ở Wave 8.
   - `steady_shield` (*Ổn định từ trường cổng*): `maxHp cổng +35`, `HP cổng +35`, `+2 Mảnh bê tông`; thoại phòng tuyến vững vàng ở Wave 6 và Wave 8 tiêu chuẩn.
3. **Giữa trận — Thoại Wave 7 (`stages[6].dialogue`)**:
   - `face_debt` (*Thề đăng ký học lại cả phần của Sanbaka*): hồi đầy máu người chơi (`player.hp = player.maxHp`), `+1 Điểm A giải tích`; mở thoại đồng đội Wave 9, đối đáp riêng với Chúa Tể 23:59 ở Wave 11, cảnh `07:58` lớp học lại 61 người và là mảnh ghép cuối mở **Tuyến Ẩn Neo Lượng Tử**.
   - `tempted_escape` (*Thừa nhận 23:59 rất hấp dẫn*): `+120 điểm`, `+2 Lon nước tăng lực`; làm Phù thủy Wave 10 cộng hưởng tâm lý, Chúa Tể 23:59 nhắc lại lời thú nhận ở Wave 11 và cảnh `07:58` tờ giấy nháp kẹp vở.
4. **Trước trùm cuối — Cutscene Wave 14 (`stages[13].cutscene`)**:
   - `close_rift` (*Xả tụ khóa chặt tiêu điểm*): `maxHp cổng +50`, `HP cổng +50`, `+2 Mảnh bê tông`; bước vào **Tuyến Lý Trí**.
   - `hold_rift` (*Đảo pha ghìm khe nứt mở*): `HP cổng -20` (tối thiểu 25), hồi đầy máu người chơi, `+250 điểm`, `+2 Linh kiện điện tử`; rò thêm 1 `BulletHellBoss` **Dư Ảnh Khe Nứt** (140 HP) hộ tống trùm cuối Wave 14 và bước vào **Tuyến Liều Mạng** hoặc **Tuyến Ẩn Neo Lượng Tử**.

### Hỗ trợ biểu thức nhiều cờ
`StoryBeat.isVisibleFor` hỗ trợ danh sách cờ phân tách bởi dấu phẩy `,`:
- `requiresFlag`: phép **AND** (phải có đủ mọi cờ trong danh sách).
- `hideIfFlag`: phép **OR** (chỉ cần có ít nhất một cờ trong danh sách sẽ bị ẩn).

### Ma trận 3 Tuyến Kết thúc (`epilogueScenes`, 14 beat trong JSON)

| Beat | Điều kiện (`requiresFlag` / `hideIfFlag`) | Tuyến / Nội dung |
|---|---|---|
| **E1** | Luôn hiện (`GATE_DUSK`) | `00:00` — Giải Tích I vỡ vụn, đồng hồ chạy lại. |
| **E2** | `hideIfFlag: hold_rift` (`SANBAKA_FAREWELL`) | **Tuyến Lý Trí**: Khe nứt khép lại, hàm sóng của Sanbaka sụp dần về vũ trụ cũ. |
| **E3** | `hideIfFlag: hold_rift` (`SANBAKA_FAREWELL`) | Nhắc người chơi đăng ký học lại trước 8 giờ sáng; lời cảm ơn đượm buồn. |
| **E4** | `requiresFlag: hold_rift` (`RIFT_OPEN`) | Bàn tay chạm tới nhau nhưng Chúa Tể 23:59 níu chân Sanbaka lại. |
| **E5a** | `requiresFlag: hold_rift`, `hideIfFlag: log_data` | **Tuyến Liều Mạng (chuẩn)**: Sanbaka đẩy người chơi ra ngoài trước khi cổng sập, hẹn lần sau đến đón. |
| **E5b** | `requiresFlag: hold_rift,log_data`, `hideIfFlag: face_debt` | **Tuyến Liều Mạng (dở dang)**: Ném đầu dò theo nhưng chưa kịp đồng bộ tần số. |
| **E5c** | `requiresFlag: hold_rift,log_data,face_debt` | **Tuyến Ẩn · Neo Lượng Tử**: Kịp cài đầu dò Neo Lượng Tử khóa chặt tọa độ lên cổ tay Sanbaka trước khi cô bị kéo đi. |
| **E6** | `requiresFlag: face_debt` (`MORNING_YARD`) | `07:58` — Lớp học lại 61 người, dòng cuối ghi tên "Sanbaka" không mã số. |
| **E7** | `requiresFlag: tempted_escape` (`MORNING_YARD`) | `07:58` — Tờ giấy nháp kẹp trong vở nhắc không được trốn ở 23:59 nữa. |
| **E8a** | `requiresFlag: log_data` (`MORNING_YARD`) | `08:00` — Thầy khoanh đỏ dòng "Trợ giảng: Sanbaka, không lương" trong báo cáo BTL. |
| **E8b** | `requiresFlag: ask_origin` (`MORNING_YARD`) | `08:05` — Dây chuyền vẫn ấm; tủ lưu trữ Lab có biên bản BTL cũ ghi chữ "S." và "23:59". |
| **E9** | Luôn hiện (`CHRONOS_TEASER`) | Chúa Tể 23:59 cảnh báo hắn sống nhờ mọi lời hứa "để mai". |
| **E10** | Luôn hiện (`FINAL_BOSS_TEASER`) | Tín hiệu yếu của Sanbaka vọng về từ Vũ trụ Đạn Vòng (Chương II). |
| **E11** | Luôn hiện (`GATE_DUSK`) | Hồ sơ tuyến truyện Beta & dòng Credit hư cấu tách riêng. |

---

## 3. Chương II: `Bóng Mờ Sau Bình Minh` (Vũ trụ Đạn Vòng — Đã triển khai trong `chapter2.json`)

- **Bối cảnh & Tiền đề**: Sau khi đăng ký học lại xong, nhân vật chính hiệu chỉnh lại máy gia tốc trong phòng Lab để dò theo tín hiệu của Sanbaka ở cuối Chương I, chủ động mở cổng dịch chuyển sang **Vũ trụ Đạn Vòng**.
- **Kế thừa cờ từ Chương I**: `StoryCampaignProgress` mang cờ `hold_rift` / `log_data` sang `StorySession` của Chương II để mở các nhánh thoại đặc thù ở `introScenes` và Wave 8.
- **Các lựa chọn chiến thuật mới**:
  - Mở đầu (`introScenes`): `ch2_resonance_tune` (`+200 điểm`, `+2 Linh kiện điện tử`, `+1 Điểm A giải tích`) vs `ch2_heavy_gear` (`maxHp cổng +40`, `+2 Mảnh bê tông`, `+1 Bún bò`).
  - Wave 5 (`DEEP_WITCH_ARENA` cutscene): `ch2_listen_shadow` (hồi đầy máu, `+2 Lon nước tăng lực`, `+1 Trái tim giải tích`) vs `ch2_reject_comparison` (`+250 điểm`, `+2 Linh kiện điện tử`, `+1 Điểm A giải tích`).
  - Wave 10 (`DEEP_WITCH_ARENA` cutscene): `ch2_break_seal` (`HP cổng -15`, hồi đầy máu, `+300 điểm`, `+2 Trái tim giải tích`, kèm 1 `Specialist.PILOT` hộ vệ) vs `ch2_stabilize_anchor` (`maxHp cổng +50`, `+3 Mảnh bê tông`, `+1 Linh kiện điện tử`).
- **Trùm chính (`TouhouBoss` — 4 Phase ở Wave 10)**: **Phù Thủy Tầng Sâu**, bản thể Sanbaka từ vũ trụ khác đã khuất phục trước áp lực so sánh ("con nhà người ta").
- **Kết mở (`CHRONOS_AMBUSH` -> `MECHA_AWAKENING`)**: Thu hồi được Neo Lượng Tử, nhưng các trụ `chronos_pylon` và `chronos_anchor` giáng xuống cắt đứt đường về — mở thẳng sang Chương III.

---

## 4. Chương III: `Chúa Tể 23:59` (Vũ trụ Thời Gian — Đã triển khai trong `chapter3.json`)

- **Bối cảnh & Tiền đề**: Vũ trụ lõi nơi mọi chiếc đồng hồ bị bẻ cong quanh tiêu điểm `23:59`. Đây là trận quyết chiến với **Chúa Tể 23:59** (`ChronosOverlordBoss` ở Wave 10) cùng `CalculusBookBoss` (Wave 7) và `TouhouBoss` (Wave 8).
- **Điểm nhấn công nghệ Bách Khoa**: **Chiến Giáp Mecha** (`BattleMecha`) được hoàn thiện trong cutscene `MECHA_AWAKENING` ở Wave 5 như **đồ án tốt nghiệp** hợp nhất từ vật liệu 2 chương trước, với 2 cấu hình `ch3_overload_mecha` (cấp `BATTLE_MECHA`, `+350 điểm`, `+2 Trái tim giải tích`, `HP cổng -20`, thêm hộ vệ `BulletHellBoss` ở Wave 10) và `ch3_sync_mecha` (cấp `BATTLE_MECHA`, hồi đầy máu, `maxHp cổng +40`, `+2 Điểm A giải tích`).
- **Các lựa chọn chiến thuật & Kết thúc rẽ nhánh (`TRUE_DAWN`)**:
  - Mở đầu (`introScenes`): `ch3_rush_pylons` (`+250 điểm`, `+2 Linh kiện điện tử`, `+2 Lon nước tăng lực`) vs `ch3_fortify_gate` (`maxHp cổng +60`, `+3 Mảnh bê tông`, `+2 Giấy nháp`).
  - Kết thúc ngay trong `epilogueScenes`: `ch3_ending_return` (Sanbaka quay về HUST học tiếp kỳ mới cùng nhân vật chính) vs `ch3_ending_guide` (Sanbaka giữ vai trò Người Dẫn Đường Đa Vũ Trụ); cộng thêm cảnh thưởng **Tuyến Ẩn Neo Lượng Tử** nếu tích đủ `hold_rift,log_data,face_debt` từ Chương I.
