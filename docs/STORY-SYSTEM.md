# Hệ thống Cốt truyện Data-Driven (`Dị Điểm Parabol · 23:59`)

Hệ thống cốt truyện tách hoàn toàn **dữ liệu kịch bản** (JSON) khỏi **engine điều phối wave và UI** (`story.*`, `WaveManager`, `StoryIntroScreen`, `StoryDialogueOverlay`), hỗ trợ cutscene toàn màn hình giữa trận, hiệu ứng gameplay theo lựa chọn và rẽ nhánh đa tuyến.

> **Lưu ý & Credit:** Nhân vật **Sanbaka** và câu chuyện **Dị Điểm Parabol · 23:59** là tác phẩm hư cấu lấy cảm hứng từ đời sống sinh viên Bách Khoa; các khái niệm khoa học được đơn giản hóa cho vui và không liên hệ tổ chức, cá nhân hay sự kiện có thật ngoài đời.

## 1. Bối cảnh cốt truyện (`chapter1.json`)

- **Chủ đề Đa vũ trụ & Nợ môn**: 23:59 đêm cuối hạn đăng ký học lại, thí nghiệm Bài Tập Lớn bị lỗi khiến Cổng Parabol trở thành tiêu điểm hội tụ của **2.359 vũ trụ song song**. Lũ quái vật là những món nợ môn của các phiên bản người chơi ở vũ trụ khác tràn qua khe nứt.
- **Sanbaka**: Cô gái đi lạc giữa các vũ trụ, mang tính cách cà khịa hơi tsundere nhưng ẩn giấu mặc cảm của một sinh viên nợ 5 môn đang ở trạng thái "chồng chập" sau khi vũ trụ cũ sụp đổ.
- **Nhịp kể chuyện & Rẽ nhánh trong 14 Wave**:
  - `introScenes`: 5 cảnh mở đầu (Lựa chọn #1 ở Cảnh 4: `log_data` hoặc `ask_origin`).
  - `cutscene`: Cutscene toàn màn hình giữa trận tại các đợt `4, 7, 11, 14`:
    - Wave 4 có Lựa chọn #2 (`overclock_core` hoặc `steady_shield`), ảnh hưởng trực tiếp tới HP/HP tối đa của `ParabolGate`, điểm/vật phẩm và biến cố lính Tên Lửa hộ vệ Gấu Băng ở Wave 8.
    - Wave 7 & Wave 11 thay đổi lời thoại theo các lựa chọn trước đó (`ask_origin`, `tempted_escape`).
    - Wave 14 có Lựa chọn #4 (`close_rift` hoặc `hold_rift`), quyết định sinh thêm Dư Ảnh Khe Nứt (`BulletHellBoss`) hộ tống trùm cuối hay gia cố cổng.
  - `dialogue`: Thoại overlay cho toàn bộ 14 wave, trong đó Wave `3, 5, 6, 7, 8, 9, 10, 13, 14` rẽ nhánh lời thoại theo cờ đã chọn (Wave 7 chứa Lựa chọn #3: `face_debt` hoặc `tempted_escape`).
  - `epilogueScenes`: 14 beat trong JSON, lọc theo biểu thức cờ (`requiresFlag` / `hideIfFlag` hỗ trợ nhiều cờ phân tách bằng dấu phẩy `,`) để tạo **3 tuyến kết thúc** (Lý Trí / Liều Mạng / Tuyến Ẩn Neo Lượng Tử), các cảnh sáng hôm sau (`MORNING_YARD`), teaser Chương II (`TouhouBoss`) & Chương III (`ChronosOverlordBoss`) và cảnh Credit riêng.

## 2. Cấu trúc package & dữ liệu

| Thành phần | Vai trò |
|---|---|
| `Game/src/main/resources/story/chapter1.json` | Kịch bản Chương 1 (mở đầu, 14 wave kèm thoại/cutscene rẽ nhánh, 14 beat epilogue) |
| `story.StoryLoader` | Đọc và parse JSON qua Jackson streaming parser (`jackson-core`) thành `StoryChapter` |
| `story.StoryRegistry` | Danh mục các chương (`ChapterMeta`: `chapter1`, `chapter2`, ...) và cache chương đã nạp |
| `story.StorySession` | Lưu cờ lựa chọn (`recordChoice` tự gỡ cờ anh em nếu chọn lại), kiểm tra `hasFlag` và `tryMarkEffectApplied` cho hiệu ứng gameplay |
| `story.StoryBeat` | Một nhịp thoại: hỗ trợ `requiresFlag` (AND nhiều cờ cách nhau bởi `,`) và `hideIfFlag` (OR nhiều cờ cách nhau bởi `,`), cung cấp `isVisibleFor` và `filterVisible` |
| `story.StoryChoice` | Một phương án chọn (`label`, `flagKey`, `reaction`) chèn nhánh phản hồi ngay sau câu hỏi |
| `story.ChapterStage` | Cấu hình 1 wave (quái, đặc nhiệm, boss, tỉ lệ HP, `dialogue` và `cutscene`) |

## 3. Luồng Cutscene, Hiệu ứng Gameplay & Các `SceneKey`

- **Luồng thực thi**: Khi chuyển sang wave mới, `WaveManager` chuẩn bị `pendingCutscene` (từ `stage.cutscene()`) và `pendingDialogue` (từ `stage.dialogue()`). Trong `GamePanel.update()`, `WaveManager.consumePendingCutscene()` gọi `GamePanel.playStoryCutscene(...)` (lưu `stateBeforeCutscene` là `PLAYING` hoặc `WORKSHOP`, lọc bằng `StoryBeat.filterVisible`, mở `StoryIntroScreen` ở `Mode.CUTSCENE`). Khi đóng cutscene (`finishStoryCutscene`) hoặc đóng overlay (`StoryDialogueOverlay.close`) hoặc vào Chương (`startStoryChapter`), `GamePanel.applyPendingStoryEffects()` kích hoạt hiệu ứng điểm/HP/vật phẩm cho các cờ mới một lần duy nhất.
- **Các `SceneKey` hỗ trợ trong `StoryIntroScreen`**:
  - `GATE_DUSK`, `MONSTER_INVASION`, `WORKSHOP_BLUEPRINT`, `CHAPTER1_ICE_BEAR`, `FINAL_BOSS_TEASER`, `IN_GAME_OVERLAY`.
  - `LAB_ACCIDENT` (phòng lab với khe nứt và đồng hồ 23:59), `RIFT_OPEN` (cổng dị điểm đa vũ trụ hút quái), `CHRONOS_TEASER` (bóng dáng Chúa Tể 23:59 và hai trụ pylon), `SANBAKA_FAREWELL` (hoàng hôn/bình minh `00:00` khi tiêu điểm khép lại), `MORNING_YARD` (nắng sớm `07:58` – `08:05` sau cổng, không còn bóng mờ Sanbaka bên phải).

## 4. Cách mở rộng thêm Chương II, III

1. Tạo file `Game/src/main/resources/story/chapter2.json` theo đúng schema của `chapter1.json` (có thể dùng `cutscene`, `requiresFlag`, `hideIfFlag`, `MORNING_YARD`).
2. Mở [StoryRegistry.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java) và đổi `unlocked = true` cho `chapter2` trong `CATALOG` (hoặc thêm `chapter3`).
3. Xem dàn ý chi tiết Chương II và III trong [COT-TRUYEN-DA-VU-TRU.md](file:///d:/Laptrinh_Workplace/ProjectOOP_/docs/COT-TRUYEN-DA-VU-TRU.md).
