# Hệ thống Cốt truyện Data-Driven (`Echoes · 3 Chương`)

Hệ thống cốt truyện tách hoàn toàn **dữ liệu kịch bản** (JSON) khỏi **engine điều phối wave và UI** (`story.*`, `WaveManager`, `StoryIntroScreen`, `StoryDialogueOverlay`), hỗ trợ cutscene toàn màn hình giữa trận, hiệu ứng gameplay theo lựa chọn và rẽ nhánh đa tuyến.

> **Lưu ý & Credit:** Nhân vật **Sanbaka** và câu chuyện **Dị Điểm Parabol · 23:59** là tác phẩm hư cấu lấy cảm hứng từ đời sống sinh viên Bách Khoa; các khái niệm khoa học được đơn giản hóa cho vui và không liên hệ tổ chức, cá nhân hay sự kiện có thật ngoài đời.

## 1. Bối cảnh & 3 Chương cốt truyện (`chapter1.json` – `chapter3.json`)

- **Chương 1 (`chapter1.json` — Dị Điểm Parabol · 23:59, 14 Wave)**:
  - `introScenes`: 5 cảnh mở đầu (Lựa chọn #1 ở Cảnh 4: `log_data` hoặc `ask_origin`).
  - `cutscene`: Cutscene toàn màn hình giữa trận tại các đợt `4, 7, 11, 14` (gồm Lựa chọn #2 ở Wave 4 và Lựa chọn #4 ở Wave 14).
  - `dialogue`: Thoại overlay cho toàn bộ 14 wave (Wave 7 chứa Lựa chọn #3: `face_debt` hoặc `tempted_escape`).
  - `epilogueScenes`: 14 beat với 3 tuyến kết thúc, cảnh sáng hôm sau (`MORNING_YARD`) và teaser Chương II (`TouhouBoss`) & Chương III (`ChronosOverlordBoss`).
- **Chương 2 (`chapter2.json` — Bóng Mờ Sau Bình Minh, 10 Wave)**:
  - Kế thừa cờ từ Chương 1 (`hold_rift`, `log_data`), gồm cutscene tại Wave `3, 5, 7, 10` và 3 điểm lựa chọn (`ch2_resonance_tune`/`ch2_heavy_gear`, `ch2_listen_shadow`/`ch2_reject_comparison`, `ch2_break_seal`/`ch2_stabilize_anchor`).
  - Trùm cuối Chương 2: **Phù Thủy Tầng Sâu** (`hasTouhouBoss: true`, 4 phase ở Wave 10), kết mở `CHRONOS_AMBUSH` & `MECHA_AWAKENING`.
- **Chương 3 (`chapter3.json` — Chúa Tể 23:59, 10 Wave)**:
  - Kế thừa cờ từ Chương 1 & 2, gồm cutscene tại Wave `5, 7, 10`, lựa chọn mở đầu (`ch3_rush_pylons`/`ch3_fortify_gate`), cutscene Wave 5 kích hoạt **Chiến Giáp Mecha** (`ch3_overload_mecha`/`ch3_sync_mecha` cấp `BATTLE_MECHA`), trùm `CalculusBookBoss` (Wave 7), `TouhouBoss` (Wave 8) và trùm cuối **Chúa Tể 23:59** (`hasChronosBoss: true` ở Wave 10).
  - `epilogueScenes` hỗ trợ lựa chọn kết thúc ngay trong epilogue (`ch3_ending_return` vs `ch3_ending_guide`) cùng cảnh thưởng **Tuyến Ẩn Neo Lượng Tử** (`hold_rift,log_data,face_debt`) trên nền `TRUE_DAWN`.

## 2. Cấu trúc package & dữ liệu

| Thành phần | Vai trò |
|---|---|
| `Game/src/main/resources/story/chapter1.json` .. `chapter3.json` | Kịch bản trọn vẹn 3 chương (mở đầu, wave kèm thoại/cutscene rẽ nhánh, epilogue) |
| `story.StoryLoader` | Đọc và parse JSON qua Jackson streaming parser (`jackson-core`) thành `StoryChapter` |
| `story.StoryRegistry` & `story.StoryCampaign` | Danh mục 3 chương đã mở khóa (`chapter1`, `chapter2`, `chapter3`), `nextChapterId(...)` và cache chương |
| `story.StorySession` & `story.StoryCampaignProgress` | Lưu cờ lựa chọn (`recordChoice`), chống kích hoạt trùng (`appliedEffects`), và truyền cờ kế thừa giữa Chương 1 → 2 → 3 |
| `story.StoryBeat` | Một nhịp thoại: hỗ trợ `requiresFlag` (AND nhiều cờ cách nhau bởi `,`) và `hideIfFlag` (OR nhiều cờ cách nhau bởi `,`), cung cấp `isVisibleFor` và `filterVisible` |
| `story.StoryChoice` | Một phương án chọn (`label`, `flagKey`, `reaction`) chèn nhánh phản hồi ngay sau câu hỏi |
| `story.ChapterStage` | Cấu hình 1 wave (quái, đặc nhiệm, `hasIceBearBoss`, `hasBulletHellBoss`, `hasCalculusBoss`, `hasTouhouBoss`, `hasChronosBoss`, tỉ lệ HP, `dialogue` và `cutscene`) |
| `ui.TitleScreen` & `ui.GameMenu.chapterSelect` | Popup **Chọn chương cốt truyện** cho phép vào thẳng Chương 1, 2 hoặc 3 từ màn hình chính |

## 3. Luồng Cutscene, Hiệu ứng Gameplay & Các `SceneKey`

- **Luồng thực thi**: Khi chuyển sang wave mới, `WaveManager` chuẩn bị `pendingCutscene` (từ `stage.cutscene()`) và `pendingDialogue` (từ `stage.dialogue()`). Trong `GamePanel.update()`, `WaveManager.consumePendingCutscene()` gọi `GamePanel.playStoryCutscene(...)` (lưu `stateBeforeCutscene` là `PLAYING` hoặc `WORKSHOP`, lọc bằng `StoryBeat.filterVisible`, mở `StoryIntroScreen` ở `Mode.CUTSCENE`). Khi đóng cutscene (`finishStoryCutscene`) hoặc đóng overlay (`StoryDialogueOverlay.close`) hoặc vào Chương (`startStoryChapter`), `GamePanel.applyPendingStoryEffects()` kích hoạt hiệu ứng điểm/HP/vật phẩm cho các cờ mới một lần duy nhất.
- **Các `SceneKey` hỗ trợ trong `StoryIntroScreen`** (18 bối cảnh):
  - Chương I: `GATE_DUSK`, `MONSTER_INVASION`, `WORKSHOP_BLUEPRINT`, `CHAPTER1_ICE_BEAR`, `FINAL_BOSS_TEASER`, `IN_GAME_OVERLAY`, `LAB_ACCIDENT`, `RIFT_OPEN`, `CHRONOS_TEASER`, `SANBAKA_FAREWELL`, `MORNING_YARD`.
  - Chương II & III: `DANMAKU_REALM` (vũ trụ đạn vòng), `DEEP_WITCH_ARENA` (đấu trường Phù Thủy Tầng Sâu), `CHRONOS_AMBUSH` (trụ thời gian cắt đường về), `TIME_CITADEL` (thành trì thời gian `23:59`), `MECHA_AWAKENING` (kích hoạt đồ án tốt nghiệp Chiến Giáp Mecha), `CHRONOS_FINAL_BATTLE` (quyết chiến Chúa Tể 23:59), `TRUE_DAWN` (`00:01` bình minh học kỳ mới).

## 4. Cách mở rộng thêm chương mới

1. Tạo file `Game/src/main/resources/story/chapterN.json` theo đúng schema của `chapter1.json` – `chapter3.json`.
2. Mở [StoryRegistry.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java) để thêm `ChapterMeta` vào `CATALOG` và cập nhật `nextChapterId(...)`.
3. Chi tiết kịch bản, lựa chọn và tiến trình 3 chương xem thêm tại [COT-TRUYEN-DA-VU-TRU.md](file:///d:/Laptrinh_Workplace/ProjectOOP_/docs/COT-TRUYEN-DA-VU-TRU.md).
