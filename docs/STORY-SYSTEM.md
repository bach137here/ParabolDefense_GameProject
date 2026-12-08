# Hệ thống Cốt truyện Data-Driven (`23:59 · Đêm Không Ngày Mai`)

Hệ thống cốt truyện tách hoàn toàn **dữ liệu kịch bản** (JSON) khỏi **engine điều phối wave và UI** (`story.*`, `WaveManager`, `StoryIntroScreen`, `StoryDialogueOverlay`), không thêm cơ chế gameplay dư thừa.

> **Lưu ý & Credit:** Nhân vật **Sanbaka** và câu chuyện **23:59 · Đêm Không Ngày Mai** là tác phẩm hư cấu lấy cảm hứng từ đời sống sinh viên Bách Khoa, không liên hệ tổ chức, cá nhân hay sự kiện có thật ngoài đời.

## 1. Bối cảnh cốt truyện (`chapter1.json`)

- **Tương phản sáng – tối**: Đèn sân trường rực sáng, quầy Bún Bò vẫn nóng hổi, quái pixel ngộ nghĩnh — nhưng đồng hồ dừng mãi ở **23:59**, giấu đi nỗi buồn phía sau những vạch phấn mờ sau chân Cổng Parabol.
- **Sanbaka**: Tiền bối tính cách tinh nghịch hơi tsundere hay cà khịa ("tạch môn thì nín đi!"), dùng tiếng cười để che giấu nỗi cô đơn và dẫn đường cho người chơi vượt qua **14 đợt** tới bình minh `00:00`.
- **Nhịp kể chuyện trong 14 Wave**: 5 cảnh mở đầu (có chọn nhánh ở Cảnh 4), 5 hồi đối đáp đa nhân vật tại Wave `1, 4, 7, 11, 14` (có chọn nhánh ở Wave 7), và 3 cảnh kết chia tay đượm buồn hé lộ **Chương II: Bóng Mờ Sau Bình Minh** (`TouhouBoss`).

## 2. Cấu trúc package & dữ liệu

| Thành phần | Vai trò |
|---|---|
| `Game/src/main/resources/story/chapter1.json` | Kịch bản Chương 1 (5 cảnh mở đầu, 14 wave với 5 hồi thoại đa nhân vật, 3 cảnh kết) |
| `story.StoryLoader` | Đọc và parse JSON qua Jackson streaming parser (`jackson-core`) thành `StoryChapter` |
| `story.StoryRegistry` | Danh mục các chương (`ChapterMeta`: `chapter1`, `chapter2`, ...) và cache chương đã nạp |
| `story.StorySession` | Lưu trạng thái phiên chơi và các cờ lựa chọn (`flags`) từ câu trả lời của người chơi |
| `story.StoryBeat` | Một nhịp thoại: `speakerName`, `speakerRole`, `portraitAsset`, `speakerSide`, `sceneKey`, `lines`, `choices` |
| `story.StoryChoice` | Một phương án chọn (`label`, `flagKey`, `reaction`) chèn nhánh phản hồi ngay sau câu hỏi |
| `story.ChapterStage` | Cấu hình 1 wave (quái, đặc nhiệm, boss, tỉ lệ HP, danh sách `dialogue` nhiều thoại) |

## 3. Cách mở rộng thêm Chương II (ví dụ dùng `TouhouBoss`)

1. Tạo file `Game/src/main/resources/story/chapter2.json` theo đúng schema của `chapter1.json`.
2. Mở [StoryRegistry.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java) và đổi `unlocked = true` cho `chapter2` trong `CATALOG`.
3. Gọi `StoryRegistry.loadChapter("chapter2")` và truyền vào `gp.startStoryChapter(...)` — không cần sửa `StoryLoader`, `WaveManager`, `StoryIntroScreen` hay `StoryDialogueOverlay`.
