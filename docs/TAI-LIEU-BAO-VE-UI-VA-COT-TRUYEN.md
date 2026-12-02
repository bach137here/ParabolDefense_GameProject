# Tài Liệu Báo Cáo & Bảo Vệ OOP: Hệ Thống UI Chính & Cốt Truyện

Tài liệu này tổng hợp toàn bộ kiến trúc, vị trí mã nguồn chính xác, trích đoạn code `.java` thực tế và tác dụng của từng khối lệnh cho **hai mảng trọng tâm**:
1. **Phần code UI chính của game** (`GameState`, `MenuPanel`, `TitleScreen`, `HUD`, điều phối UI trong `GamePanel`).
2. **Phần code hệ thống Cốt truyện Data-Driven** (`package story`, `chapter1.json`, `WaveManager`, `StoryIntroScreen`, `StoryDialogueOverlay`, các điểm nối trong `GamePanel`).

> [!NOTE]
> Mọi đường dẫn và số dòng (`#Lxx-Lyy`) dưới đây đều khớp trực tiếp với mã nguồn hiện tại của chiến dịch **"23:59 · Đêm Không Ngày Mai"** (14 wave, 5 hồi thoại giữa trận tại Wave `1, 4, 7, 11, 14`, 2 lựa chọn tương tác, 3 cảnh kết Epilogue). Bạn có thể bấm trực tiếp vào link `file:///...` để mở đúng đoạn code trong IDE khi ôn tập hoặc trình chiếu bảo vệ.

---

## Mục lục nhanh & Bản đồ file mã nguồn

| Nhóm | Tệp mã nguồn | Số dòng | Vai trò cốt lõi |
| :--- | :--- | :---: | :--- |
| **UI Chính** | [GameState.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GameState.java) | 6 | Enum 6 trạng thái vòng đời game để phân luồng `update()` và `paintComponent()`. |
| **UI Chính** | [MenuPanel.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/MenuPanel.java) | 76 | Thư viện helper dùng chung (DRY): bảng màu HUST, khung modal, hiệu ứng phát sáng, ô slot và phím tắt. |
| **UI Chính** | [TitleScreen.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/TitleScreen.java) | 330 | Màn hình chính vào game (4 lựa chọn: Cốt truyện 14 Wave, Tự do 10 Wave, Hướng dẫn, Thoát) + Modal Hướng dẫn. |
| **UI Chính** | [HUD.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/HUD.java) | 116 | Giao diện trong trận: thanh máu Cổng Parabol, bộ đếm Wave/Điểm 2 chế độ, đồng hồ đếm ngược, hotbar vũ khí 3 ô. |
| **Cốt truyện (Model)** | [StoryBeat.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryBeat.java) | 44 | `record` bất biến đại diện cho 1 phân cảnh / lượt thoại (người nói, chân dung, bối cảnh, lời thoại, danh sách lựa chọn). |
| **Cốt truyện (Model)** | [StoryChoice.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryChoice.java) | 9 | `record` mô tả 1 phương án lựa chọn (nhãn, cờ `flagKey`, phân cảnh phản hồi `reaction`). |
| **Cốt truyện (Model)** | [ChapterStage.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/ChapterStage.java) | 31 | `record` cấu hình 1 wave trong chiến dịch (số quái, nhịp spawn, boss, hệ số máu, danh sách `dialogue`). |
| **Cốt truyện (Model)** | [StoryChapter.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryChapter.java) | 21 | `record` gói trọn 1 chương truyện (`introScenes`, `stages`, `epilogueScenes`). |
| **Cốt truyện (Dữ liệu)** | [StorySession.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StorySession.java) | 35 | Lưu trạng thái phiên chơi cốt truyện (`Set<String> flags` ghi nhận lựa chọn). |
| **Cốt truyện (Dữ liệu)** | [StoryLoader.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryLoader.java) | 226 | Nạp JSON bằng Jackson Streaming (`JsonFactory` / `JsonParser`), biến dữ liệu tĩnh thành cây object `StoryChapter`. |
| **Cốt truyện (Dữ liệu)** | [StoryRegistry.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java) | 48 | Danh mục chương (`CATALOG`) và cache `ConcurrentHashMap` để mở rộng nhiều chương dễ dàng. |
| **Cốt truyện (Dữ liệu)** | [StoryCampaign.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryCampaign.java) | 12 | Facade truy cập nhanh chương 1 qua `StoryRegistry.loadChapter("chapter1")`. |
| **Cốt truyện (JSON)** | [chapter1.json](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/resources/story/chapter1.json) | 549 | Kịch bản Chương 1 *"23:59 · Đêm Không Ngày Mai"* tách biệt hoàn toàn khỏi logic Java. |
| **Cốt truyện (UI)** | [StoryIntroScreen.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java) | 614 | Màn hình dẫn chuyện toàn màn hình (Visual Novel), chạy cả Mở đầu (`OPENING`) và Kết thúc (`EPILOGUE`). |
| **Cốt truyện (UI)** | [StoryDialogueOverlay.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java) | 546 | Lớp phủ hội thoại ngay trên sân trận/xưởng khi tới Wave có cốt truyện + cung cấp hàm `static` vẽ nhân vật/lựa chọn dùng chung. |
| **Điều phối** | [WaveManager.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/wave/WaveManager.java) | 352 | Quản lý sinh quái/boss theo cả 2 chế độ (Tự do 10 wave & Cốt truyện 14 wave) và phát hàng đợi thoại `pendingDialogue`. |
| **Điều phối** | [GamePanel.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java) | 1105 | Trung tâm điều phối vòng lặp game (`update()`, `paintComponent()`), chuyển trạng thái UI và vẽ Pause / Game Over. |

---

## Phần 1: Kiến trúc tổng quan & Sơ đồ Mermaid

### 1.1. Sơ đồ lớp (Class Diagram) — Mối quan hệ UI, Điều phối & Cốt truyện

```mermaid
classDiagram
    class GamePanel {
        +GameState gameState
        -TitleScreen titleScreen
        -StoryIntroScreen storyIntro
        -StoryDialogueOverlay storyOverlay
        +HUD hud
        +WaveManager waveManager
        -StoryChapter activeStoryChapter
        -StorySession activeStorySession
        +openTitleScreen()
        +startStoryIntro()
        +startStoryChapter(StoryChapter)
        +finishStoryEpilogue()
        +startGameplay()
        +update()
        +paintComponent(Graphics)
    }

    class GameState {
        <<enumeration>>
        TITLE
        INTRO
        PLAYING
        WORKSHOP
        PAUSED
        GAME_OVER
    }

    class MenuPanel {
        <<utility>>
        +Color PANEL
        +Color GOLD
        +open(Graphics2D, GamePanel, int, int, String)
        +slot(Graphics2D, int, int, int, int, boolean)
        +glow(Graphics2D, int, int, int, int)
        +key(Graphics2D, int, int, String, String)
    }

    class TitleScreen {
        -List~MenuItem~ ITEMS
        -int selectedIndex
        -boolean guideOpen
        +update()
        +draw(Graphics2D)
    }

    class HUD {
        +draw(Graphics2D)
    }

    class StoryIntroScreen {
        -Mode mode
        -List~StoryBeat~ scenes
        -StorySession session
        +openOpening(StoryChapter, StorySession)
        +openEpilogue(StoryChapter, StorySession)
        +update()
        +draw(Graphics2D)
    }

    class StoryDialogueOverlay {
        -List~StoryBeat~ queue
        -StorySession session
        +show(List~StoryBeat~, StorySession)
        +isActive() boolean
        +update()
        +draw(Graphics2D)
        +drawSpeakerVisuals(...)
        +drawChoices(...)
        +drawDialogueCard(...)
    }

    class WaveManager {
        -StoryChapter storyChapter
        -List~StoryBeat~ pendingDialogue
        +isStoryMode() boolean
        +getCurrentStage() ChapterStage
        +consumePendingDialogue() List~StoryBeat~
        +update()
    }

    class StoryRegistry {
        <<utility>>
        -List~ChapterMeta~ CATALOG
        -Map~String, StoryChapter~ CACHE
        +loadChapter(String) StoryChapter
    }

    class StoryLoader {
        <<utility>>
        +load(String) StoryChapter
    }

    class StorySession {
        -StoryChapter chapter
        -Set~String~ flags
        +recordFlag(String)
        +hasFlag(String) boolean
    }

    class StoryChapter {
        <<record>>
        +String id
        +List~StoryBeat~ introScenes
        +List~ChapterStage~ stages
        +List~StoryBeat~ epilogueScenes
    }

    class ChapterStage {
        <<record>>
        +int stageNumber
        +String title
        +List~StoryBeat~ dialogue
    }

    class StoryBeat {
        <<record>>
        +String speakerName
        +SpeakerSide speakerSide
        +SceneKey sceneKey
        +List~String~ lines
        +List~StoryChoice~ choices
    }

    class StoryChoice {
        <<record>>
        +String label
        +String flagKey
        +StoryBeat reaction
    }

    GamePanel *-- GameState
    GamePanel *-- TitleScreen
    GamePanel *-- HUD
    GamePanel *-- StoryIntroScreen
    GamePanel *-- StoryDialogueOverlay
    GamePanel *-- WaveManager
    GamePanel o-- StoryChapter
    GamePanel o-- StorySession

    TitleScreen ..> MenuPanel : "uses static helpers"
    StoryIntroScreen ..> MenuPanel : "uses static helpers"
    StoryIntroScreen ..> StoryDialogueOverlay : "reuses static draw helpers"
    StoryDialogueOverlay ..> MenuPanel : "uses static helpers"

    WaveManager o-- StoryChapter
    GamePanel ..> StoryRegistry : "via StoryCampaign"
    StoryRegistry ..> StoryLoader : "parses JSON"
    StoryLoader ..> StoryChapter : "builds"
    StoryChapter *-- ChapterStage
    StoryChapter *-- StoryBeat
    ChapterStage *-- StoryBeat
    StoryBeat *-- StoryChoice
    StoryChoice *-- StoryBeat : "reaction"
    StorySession o-- StoryChapter
```

### 1.2. Sơ đồ trạng thái & Luồng trải nghiệm (State Diagram)

```mermaid
stateDiagram-v2
    [*] --> TITLE : "GamePanel() gọi openTitleScreen()"

    TITLE --> INTRO : "Chọn 'Cốt truyện (14 Wave)' -> startStoryIntro()"
    TITLE --> PLAYING : "Chọn 'Vào trận tự do' -> startGameplay()"

    state INTRO {
        OPENING : "Mode.OPENING (5 cảnh mở đầu + Lựa chọn #1)"
        EPILOGUE : "Mode.EPILOGUE (3 cảnh kết sau Wave 14)"
    }

    INTRO --> PLAYING : "Hết OPENING hoặc nhấn ESC -> startStoryChapter()"
    PLAYING --> WORKSHOP : "Đi qua khe cổng trái (courtyard -> workshop)"
    WORKSHOP --> PLAYING : "Đi ra cổng phải (workshop -> courtyard)"

    state PLAYING {
        [*] --> CombatOrBreak
        CombatOrBreak --> StoryOverlay : "Wave 1,4,7,11,14 trả về pendingDialogue"
        StoryOverlay --> CombatOrBreak : "Đọc hết thoại / Chọn đáp án / ESC -> close()"
    }

    PLAYING --> PAUSED : "Nhấn ESC khi thế giới đang chạy"
    WORKSHOP --> PAUSED : "Nhấn ESC khi đang ở Xưởng"
    PAUSED --> PLAYING : "ESC hoặc chọn 'Tiếp tục'"
    PAUSED --> TITLE : "Chọn 'Về màn hình chính'"

    PLAYING --> INTRO : "Thắng Wave 14 -> openEpilogue()"
    PLAYING --> GAME_OVER : "Cổng sập / Hết máu / Thắng Tự do Wave 10"
    INTRO --> GAME_OVER : "Hết EPILOGUE hoặc ESC -> finishStoryEpilogue()"

    GAME_OVER --> PLAYING : "ENTER -> restartGame()"
    GAME_OVER --> TITLE : "ESC -> openTitleScreen()"
```

---

## Phần 2: Phân tích chi tiết phần Code UI chính của Game

### 2.1. `GameState.java` — Bộ định tuyến trạng thái UI

**Vị trí:** [GameState.java#L1-L6](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GameState.java#L1-L6)

```java
package game;

/** Trạng thái của game. Xem sơ đồ ở docs/KE-HOACH.md mục 1. */
public enum GameState {
    TITLE, INTRO, PLAYING, WORKSHOP, PAUSED, GAME_OVER
}
```

**Tác dụng trong hệ thống:**
- Định nghĩa tập hữu hạn 6 trạng thái thay vì dùng các biến `boolean` rời rạc (`isPaused`, `inMenu`, `isTitle`...) dễ gây xung đột.
- Mọi quyết định nhận phím/chuột trong `GamePanel.update()` và chọn màn hình vẽ trong `GamePanel.paintComponent()` đều rẽ nhánh trực tiếp dựa trên `gameState`.

---

### 2.2. `MenuPanel.java` — Tiện ích vẽ UI dùng chung (Shared UI Primitives)

Thay vì để `TitleScreen`, `StoryIntroScreen`, `StoryDialogueOverlay`, `CraftingUI`, `InventoryUI` lặp lại code vẽ khung nền, nút bấm, viền vàng hay phím tắt, toàn bộ thành phần chung được gom vào lớp `final` package-private `MenuPanel`.

#### (1) Bảng màu chuẩn HUST Dark-Slate
**Vị trí:** [MenuPanel.java#L7-L16](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/MenuPanel.java#L7-L16)

```java
final class MenuPanel {
    static final Color PANEL = new Color(29, 41, 43);
    static final Color SURFACE = new Color(43, 57, 58);
    static final Color LINE = new Color(77, 93, 90);
    static final Color TEXT = new Color(247, 241, 221);
    static final Color MUTED = new Color(183, 198, 189);
    static final Color GOLD = new Color(249, 201, 118);
    static final Color SHORT = new Color(255, 158, 139);

    private MenuPanel() { }
```

- **Tác dụng:** Quy chuẩn thống nhất toàn bộ màu nền (`PANEL`, `SURFACE`), viền (`LINE`), chữ (`TEXT`, `MUTED`) và điểm nhấn (`GOLD`, `SHORT`). Constructor `private` ngăn việc tạo đối tượng vô nghĩa vì lớp này chỉ cung cấp hằng số và hàm `static`.

#### (2) Các hàm dựng hình tái sử dụng (`open`, `glow`, `slot`, `key`)
**Vị trí:** [MenuPanel.java#L18-L75](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/MenuPanel.java#L18-L75)

```java
    static Graphics2D open(Graphics2D source, GamePanel game, int width, int height, String title) {
        Graphics2D g = (Graphics2D) source.create();
        fill(g, 0, 0, game.screenWidth, game.screenHeight, new Color(10, 16, 18, 170));
        g.translate((game.screenWidth - width) / 2, (game.screenHeight - height) / 2);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        fill(g, 5, 6, width, height, new Color(0, 0, 0, 115));
        fill(g, 0, 0, width, height, LINE);
        fill(g, 1, 1, width - 2, height - 2, PANEL);
        fill(g, 21, 21, 5, 23, GOLD);
        text(g, title, 37, 42, 25, true, TEXT);
        fill(g, 20, 59, width - 40, 1, LINE);
        fill(g, 1, height - 49, width - 2, 48, new Color(22, 32, 34));
        return g;
    }
```

```java
    static void glow(Graphics2D source, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) source.create();
        g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 95));
        g.setStroke(new BasicStroke(8f));
        g.drawRoundRect(x - 2, y - 2, w + 4, h + 4, 12, 12);
        g.setColor(new Color(255, 230, 156, 230));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(x - 1, y - 1, w + 2, h + 2, 10, 10);
        g.dispose();
    }

    static void slot(Graphics2D g, int x, int y, int w, int h, boolean selected) {
        fill(g, x, y, w, h, selected ? GOLD : LINE);
        int edge = selected ? 2 : 1;
        fill(g, x + edge, y + edge, w - 2 * edge, h - 2 * edge,
                selected ? new Color(68, 70, 54) : SURFACE);
        if (selected) fill(g, x + 2, y + h - 5, w - 4, 3, GOLD);
    }

    static int key(Graphics2D g, int x, int baseline, String key, String action) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        int width = g.getFontMetrics().stringWidth(key) + 14;
        fill(g, x, baseline - 17, width, 23, new Color(206, 215, 198));
        text(g, key, x + 7, baseline, 13, true, PANEL);
        text(g, action, x + width + 7, baseline, 14, false, TEXT);
        return x + width + 7 + g.getFontMetrics().stringWidth(action) + 19;
    }
```

- **Tác dụng từng hàm:**
  - `open(...)`: Vẽ nền tối mờ phía sau, tịnh tiến gốc tọa độ (`g.translate(...)`) vào giữa màn hình theo kích thước modal (`width × height`) để bên gọi chỉ cần vẽ theo tọa độ cục bộ `(0..width, 0..height)`. Đồng thời tạo `Graphics2D` bản sao bằng `source.create()` để bên gọi tự `g.dispose()` mà không làm hỏng transform của màn hình chính.
  - `glow(...)` & `slot(...)`: Vẽ hào quang vàng và ô menu có trạng thái đang chọn (`selected`).
  - `key(...)`: Vẽ huy hiệu phím tắt (ví dụ `[ENTER / Click] Xác nhận`) và **trả về tọa độ X tiếp theo** để xếp hàng ngang tự động theo đúng chiều rộng chữ mà không bao giờ bị đè lên nhau.

---

### 2.3. `TitleScreen.java` — Màn hình chính & Modal Hướng dẫn

#### (1) Mô hình dữ liệu menu (`MenuItem`) & Danh sách 4 mục
**Vị trí:** [TitleScreen.java#L23-L30](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/TitleScreen.java#L23-L30)

```java
    private record MenuItem(String label, String subtitle, String icon) { }

    private static final List<MenuItem> ITEMS = List.of(
            new MenuItem("Cốt truyện (14 Wave)", "Chiến dịch cùng Sanbaka · 5 hồi cốt truyện", "ui/play_btn"),
            new MenuItem("Vào trận tự do", "Chơi ngay chế độ phòng thủ chuẩn 10 đợt", "ui/arrow_right"),
            new MenuItem("Hướng dẫn chơi", "Phím điều khiển, Xưởng Bách Khoa & mẹo sinh tồn", "items/magic_notebook"),
            new MenuItem("Thoát game", "Đóng trò chơi", "ui/key_esc")
    );
```

- **Tác dụng:** Dùng Java `record` nội bộ để đóng gói dữ liệu từng dòng menu (`label`, `subtitle`, `icon`). Kết hợp với `getButtonBounds(int index)` ([TitleScreen.java#L68-L73](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/TitleScreen.java#L68-L73)) tính toán hitbox chung cho cả phần xử lý chuột (`update()`) lẫn phần vẽ (`drawMenuCard()`), tránh lệch tọa độ giữa hiển thị và click.

#### (2) Xử lý nhập liệu bàn phím/chuột & Kích hoạt chế độ chơi
**Vị trí:** [TitleScreen.java#L75-L128](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/TitleScreen.java#L75-L128)

```java
    public void update() {
        tick++;
        int mx = (int) Math.round(gp.mouseH.mouseX);
        int my = (int) Math.round(gp.mouseH.mouseY);
        boolean clicked = gp.mouseH.leftClicked;

        if (guideOpen) {
            if (gp.keyH.escapePressed || gp.keyH.restartPressed || gp.keyH.attackTapped
                    || gp.keyH.interactPressed || clicked) {
                guideOpen = false;
                SoundEffect.play("ui_click");
            }
            return;
        }

        if (gp.keyH.navUpPressed) {
            selectedIndex = Math.floorMod(selectedIndex - 1, ITEMS.size());
            SoundEffect.play("ui_click");
        } else if (gp.keyH.navDownPressed) {
            selectedIndex = Math.floorMod(selectedIndex + 1, ITEMS.size());
            SoundEffect.play("ui_click");
        }

        int lastMx = mx;
        for (int i = 0; i < ITEMS.size(); i++) {
            if (getButtonBounds(i).contains(mx, my)) {
                if (clicked) {
                    selectedIndex = i;
                    activateSelected();
                    return;
                }
                if (hasMovedMouse(mx, my)) {
                    selectedIndex = i;
                }
            }
        }
        prevMouseX = mx;
        prevMouseY = my;

        if (gp.keyH.restartPressed || gp.keyH.attackTapped || gp.keyH.interactPressed) {
            activateSelected();
        }
    }

    private void activateSelected() {
        SoundEffect.play("ui_click");
        switch (selectedIndex) {
            case 0 -> gp.startStoryIntro();
            case 1 -> gp.startGameplay();
            case 2 -> guideOpen = true;
            case 3 -> gp.exitGame();
            default -> { }
        }
    }
```

- **Điểm kỹ thuật đáng chú ý khi bảo vệ:**
  - `if (guideOpen) { ... return; }`: Chặn toàn bộ tương tác với menu chính khi hộp thoại Hướng dẫn đang mở.
  - `Math.floorMod(selectedIndex - 1, ITEMS.size())`: Quay vòng chỉ số an toàn (từ `0` lùi về `3`, không bị âm như toán tử `%` thông thường).
  - `hasMovedMouse(mx, my)`: Chỉ đổi mục đang chọn khi chuột thực sự di chuyển, ngăn việc con trỏ chuột đứng yên ghi đè lên thao tác bấm phím `↑ / ↓` của người chơi.
  - `activateSelected()`: Nối `case 0` sang chế độ **Cốt truyện (`gp.startStoryIntro()`)** và `case 1` sang chế độ **Tự do (`gp.startGameplay()`)**.

#### (3) Nền động sân trường, Vòm Parabol & Modal Hướng dẫn + Credit
**Vị trí:** [TitleScreen.java#L146-L227](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/TitleScreen.java#L146-L227) và [TitleScreen.java#L276-L329](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/TitleScreen.java#L276-L329)

```java
        // Vòm Parabol trang trí phía sau tiêu đề
        g.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 145));
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Float(centerX - 188, 128, centerX, 44, centerX + 188, 128));
```

```java
        String subtitle = "Bảo vệ cổng trường qua 14 đợt — Đừng để kẹt lại lúc 23:59!";
```

```java
    private void drawGuideModal(Graphics2D source) {
        Graphics2D g = MenuPanel.open(source, gp, 780, 440, "Hướng dẫn chơi");
        ...
        text(g, "Credit: Nhân vật Sanbaka — Cốt truyện hoàn toàn hư cấu, không liên hệ tổ chức hay cá nhân có thật.",
                24, 386, 11, false, MUTED);
```

- **Tác dụng:**
  - `drawAnimatedBackdrop(g)` dùng biến `tick` + `Math.sin(...)` để tạo hoạt ảnh động trực tiếp từ sprite game (người chơi đứng gác, ụ súng quay, quái bay lơ lửng, 24 hạt sáng trôi).
  - `drawHeroHeader(g)` dùng `QuadCurve2D.Float` vẽ 2 nét cong mô phỏng hình tượng **Cổng Parabol** phía sau tiêu đề.
  - `drawGuideModal(g)` gọi `MenuPanel.open(..., 780, 440, ...)` để hiển thị bảng phím tắt, mẹo sinh tồn và dòng **Credit nhân vật Sanbaka / tuyên bố miễn trừ hư cấu** ở dòng `L319`.

---

### 2.4. `HUD.java` — Giao diện trạng thái trong trận

**Vị trí:** [HUD.java#L14-L100](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/HUD.java#L14-L100)

```java
    public void draw(Graphics2D g) {
        int width = gp.screenWidth * 2 / 5;
        int left = (gp.screenWidth - width) / 2;
        double hp = Math.clamp((double) gp.gate.hp / gp.gate.maxHp, 0, 1);
        g.setColor(new Color(18, 24, 33, 235));
        g.fillRect(left - 3, 9, width + 6, 35);
        g.setColor(new Color(65, 46, 48));
        g.fillRect(left, 12, width, 29);
        g.setColor(hp > .5 ? new Color(36, 132, 86) :
                hp > .25 ? new Color(176, 110, 36) : new Color(170, 52, 58));
        g.fillRect(left, 12, (int) (width * hp), 29);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        String gate = "CỔNG PARABOL   " + gp.gate.hp + " / " + gp.gate.maxHp;
```

```java
        boolean storyMode = gp.waveManager.isStoryMode();
        var chapter = gp.waveManager.getStoryChapter();
        var stage = gp.waveManager.getCurrentStage();
        int countdown = gp.waveManager.getNextWaveCountdownSeconds();
        if (countdown > 0) {
            String timer = storyMode && chapter != null
                    ? "Wave " + (gp.waveManager.getWaveNumber() + 1) + "/" + gp.waveManager.getTotalWaves()
                            + " bắt đầu sau: " + countdown + " giây"
                    : "Thời gian đến wave tiếp theo: " + countdown + " giây";
            ...
        }
        String score = storyMode && chapter != null
                ? "CỐT TRUYỆN · Wave " + gp.waveManager.getWaveNumber()
                        + "/" + gp.waveManager.getTotalWaves() + "   •   Điểm " + gp.waveManager.getScore()
                : "Đợt " + gp.waveManager.getWaveNumber() + "   •   Điểm " + gp.waveManager.getScore();
        ...
        if (storyMode && stage != null) {
            g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
            String stageTitle = stage.title();
            int stw = g.getFontMetrics().stringWidth(stageTitle);
            g.setColor(new Color(22, 28, 36, 210));
            g.fillRect(12, 44, stw + 18, 22);
            g.setColor(new Color(249, 201, 118));
            g.drawString(stageTitle, 21, 59);
            g.setFont(g.getFont().deriveFont(14f));
        }

        if (!gp.items.isInventoryOpen() && !gp.crafting.isOpen() && !gp.isPlacingDefense()
                && !gp.stations.isOpen() && !gp.getStoryOverlay().isActive()) {
            ...
```

- **Tác dụng từng phần trong `HUD.java`:**
  1. **Thanh máu Cổng Parabol (`L15-L31`):** Chiếm `40%` chiều rộng màn hình (`screenWidth * 2 / 5`), tự đổi 3 ngưỡng màu: xanh (`> 50%`), cam (`> 25%`), đỏ (`<= 25%`).
  2. **HUD thích ứng 2 chế độ (`L33-L67`):** Hỏi `gp.waveManager.isStoryMode()` để ở chế độ Cốt truyện thì hiện `CỐT TRUYỆN · Wave X/14 · Điểm` kèm ribbon vàng tên màn (`stage.title()`), còn Tự do chỉ hiện `Đợt X · Điểm`.
  3. **Chống đè giao diện (`L69-L70`):** Chỉ vẽ cụm phím hướng dẫn và hotbar vũ khí 3 ô ở cạnh dưới khi không mở túi đồ, không chế tạo, không mua hàng và **đặc biệt là `!gp.getStoryOverlay().isActive()`** — tránh việc hotbar lọt xuống dưới đè hoặc lộ bên cạnh hộp thoại cốt truyện.

---

### 2.5. `GamePanel.java` — Điều phối vòng lặp UI, Scale khung hình & Pause / Game Over

#### (1) Thứ tự ưu tiên xử lý nhập liệu trong `update()`
**Vị trí:** [GamePanel.java#L355-L373](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L355-L373)

```java
    public synchronized void update() {
        if (gameState == GameState.TITLE) {
            titleScreen.update();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (gameState == GameState.INTRO) {
            storyIntro.update();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
        if (isWorldRunning() && storyOverlay.isActive()) {
            storyOverlay.update();
            keyH.resetOneShotKeys();
            mouseH.resetOneShotClicks();
            return;
        }
```

- **Tác dụng:** Đây là mô hình **Early-Return Input Guard**:
  - Khi đang ở `TITLE`, `INTRO`, hoặc có `storyOverlay.isActive()`, hàm `update()` chỉ cập nhật đúng màn hình UI tương ứng, xóa các cờ bấm 1 lần (`resetOneShotKeys()` / `resetOneShotClicks()`), rồi `return` ngay.
  - Nhờ `return` sớm này, toàn bộ logic di chuyển nhân vật, spawn quái và bắn súng phía dưới (`L432+`) được **đóng băng tự nhiên** khi người chơi đang đọc cốt truyện mà không cần biến `isPaused` phụ.

#### (2) Scale màn hình Responsive, Thứ tự lớp vẽ (Z-Order) & 2.5D Y-Sorting
**Vị trí:** [GamePanel.java#L1000-L1103](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L1000-L1103)

```java
    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        double scale = Math.min(getWidth() / (double) screenWidth, getHeight() / (double) screenHeight);
        double offsetX = (getWidth() - screenWidth * scale) / 2;
        double offsetY = (getHeight() - screenHeight * scale) / 2;
        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);

        if (gameState == GameState.TITLE) {
            titleScreen.draw(g2);
            g2.dispose();
            return;
        }
        if (gameState == GameState.INTRO) {
            storyIntro.draw(g2);
            g2.dispose();
            return;
        }
```

```java
        // Vẽ giao diện HUD và lớp phủ túi đồ
        hud.draw(g2);
        items.drawOverlay(g2);
        crafting.drawOverlay(g2);

        if (gameState == GameState.WORKSHOP) stations.drawShop(g2);
        if (isWorldRunning() && storyOverlay.isActive()) {
            storyOverlay.draw(g2);
        }
        if (debugMode) {
            drawDebug(g2);
        }

        if (gameState == GameState.PAUSED) {
            drawPauseScreen(g2);
        } else if (gameState == GameState.GAME_OVER) {
            drawGameOverScreen(g2);
        }

        g2.dispose();
    }
```

- **Tác dụng:**
  - **Letterbox Scaling (`L1005-L1009`):** Luôn giữ đúng tỉ lệ thiết kế `1024 × 572` dù người chơi phóng to hay bật toàn màn hình (`F11`) bằng `scale = Math.min(...)` và căn giữa (`offsetX`, `offsetY`).
  - **Thứ tự lớp vẽ (Painter's Algorithm):** Bản đồ (`activeMap()`) -> Đồ rơi (`items.drawDrops`) -> Thực thể sắp xếp theo trục Y (`renderables.sort` tạo chiều sâu 2.5D) -> Đạn -> `hud.draw(g2)` -> Túi đồ / Chế tạo / Shop -> `storyOverlay.draw(g2)` -> `PAUSED` / `GAME_OVER`.

#### (3) Màn hình Pause & Game Over phân biệt Cốt truyện / Tự do
**Vị trí:** [GamePanel.java#L774-L857](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L774-L857)

```java
        boolean victory = waveManager.isCompleted() && gate.alive && player.alive;
        Color accent = victory ? new Color(96, 220, 132) : new Color(224, 78, 78);
        ...
        if (activeStoryChapter != null) {
            text = victory
                    ? "HOÀN THÀNH CỐT TRUYỆN!"
                    : "THẤT BẠI · CỐT TRUYỆN";
            scoreText = "ĐIỂM: " + waveManager.getScore() + "  ·  WAVE "
                    + waveManager.getWaveNumber() + "/" + waveManager.getTotalWaves();
            restartText = "ENTER: Chơi lại cốt truyện     ESC: Về màn hình chính";
        } else {
            text = victory ? "CHIẾN THẮNG!" : "THẤT BẠI!";
            scoreText = "ĐIỂM CUỐI TRẬN: " + waveManager.getScore() + "  ·  ĐỢT " + waveManager.getWaveNumber();
            restartText = "ENTER: Chơi lại     ESC: Về màn hình chính";
        }
```

- **Tác dụng:** Kiểm tra `activeStoryChapter != null` để hiển thị chính xác thông điệp thắng/thua theo ngữ cảnh chiến dịch 14 wave hay trận tự do 10 wave.

---

## Phần 3: Phân tích chi tiết phần Code Cốt Truyện (4 Tầng Kiến Trúc)

Hệ thống cốt truyện được thiết kế theo mô hình **Data-Driven Architecture** (tách kịch bản thành dữ liệu JSON, code Java chỉ làm nhiệm vụ nạp, lưu trạng thái và hiển thị). Toàn bộ pipeline gồm 4 tầng:

### Tầng 1 — Data Model bất biến (`package story`)

Toàn bộ các lớp dữ liệu dùng `Java Record` để đảm bảo **bất biến (immutability)** và ngắn gọn, không thể bị UI vô tình sửa sai dữ liệu kịch bản gốc.

#### (1) `StoryBeat.java` — Đơn vị phân cảnh & thoại cơ bản
**Vị trí:** [StoryBeat.java#L6-L44](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryBeat.java#L6-L44)

```java
public record StoryBeat(
        String badge,
        String title,
        String speakerName,
        String speakerRole,
        String portraitAsset,
        SpeakerSide speakerSide,
        SceneKey sceneKey,
        List<String> lines,
        List<StoryChoice> choices
) {
    /** Vị trí và vai trò hiển thị chân dung người nói trên khung thoại. */
    public enum SpeakerSide {
        RIGHT_HEROINE,
        LEFT_PLAYER,
        LEFT_ENEMY
    }

    /** Bối cảnh minh họa đi kèm phân cảnh. */
    public enum SceneKey {
        GATE_DUSK,
        MONSTER_INVASION,
        WORKSHOP_BLUEPRINT,
        CHAPTER1_ICE_BEAR,
        FINAL_BOSS_TEASER,
        IN_GAME_OVERLAY
    }

    public StoryBeat {
        lines = lines == null ? List.of() : List.copyOf(lines);
        choices = choices == null ? List.of() : List.copyOf(choices);
        speakerSide = speakerSide == null ? SpeakerSide.RIGHT_HEROINE : speakerSide;
        sceneKey = sceneKey == null ? SceneKey.IN_GAME_OVERLAY : sceneKey;
    }

    public boolean hasChoices() {
        return !choices.isEmpty();
    }
}
```

- **Tác dụng:**
  - Dùng chung cho cả **Intro**, **Epilogue** và **Thoại giữa trận** (chỉ khác `sceneKey`).
  - `SpeakerSide` cho phép UI đặt Sanbaka ở bên phải (`RIGHT_HEROINE`), còn Sinh viên hoặc Boss đặt vào thẻ bên trái (`LEFT_PLAYER`, `LEFT_ENEMY`).
  - **Compact Constructor (`L34-L39`):** Phòng thủ dữ liệu `null` từ JSON và dùng `List.copyOf(...)` để khóa danh sách ở chế độ chỉ đọc.

#### (2) `StoryChoice.java`, `ChapterStage.java`, `StoryChapter.java`
**Vị trí:**
- [StoryChoice.java#L4-L9](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryChoice.java#L4-L9)
- [ChapterStage.java#L8-L31](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/ChapterStage.java#L8-L31)
- [StoryChapter.java#L6-L21](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryChapter.java#L6-L21)

```java
public record StoryChoice(
        String label,
        String flagKey,
        StoryBeat reaction
) {
}
```

```java
public record ChapterStage(
        int stageNumber,
        String title,
        int monsterCount,
        int spawnInterval,
        List<MonsterType> monsterPool,
        List<Specialist.Role> specialistRoles,
        boolean hasIceBearBoss,
        boolean hasBulletHellBoss,
        boolean hasCalculusBoss,
        double hpScale,
        int breakSeconds,
        List<StoryBeat> dialogue
) { ... }
```

```java
public record StoryChapter(
        String id,
        int number,
        String title,
        String subtitle,
        String summary,
        List<StoryBeat> introScenes,
        List<ChapterStage> stages,
        List<StoryBeat> epilogueScenes
) { ... }
```

- **Tác dụng:**
  - `StoryChoice`: Cấu trúc đệ quy nhẹ — mỗi phương án chứa sẵn 1 `StoryBeat reaction` để khi người chơi chọn, UI chèn ngay câu đáp lại của Sanbaka vào sau câu hỏi.
  - `ChapterStage`: Hợp nhất cấu hình cân bằng gameplay (`monsterCount`, `hpScale`, boss flags) và chuỗi thoại `List<StoryBeat> dialogue` cho từng wave trong 14 wave.
  - `StoryChapter`: Gom toàn bộ 1 chương truyện thành một đối tượng gốc duy nhất.

---

### Tầng 2 — Trạng thái phiên, Nạp JSON & Cache (`StorySession`, `StoryLoader`, `StoryRegistry`, `chapter1.json`)

#### (1) `StorySession.java` — Bộ nhớ lựa chọn người chơi
**Vị trí:** [StorySession.java#L9-L35](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StorySession.java#L9-L35)

```java
public final class StorySession {

    private final StoryChapter chapter;
    private final Set<String> flags = new LinkedHashSet<>();

    public StorySession(StoryChapter chapter) {
        this.chapter = Objects.requireNonNull(chapter, "chapter must not be null");
    }
    ...
    public void recordFlag(String flag) {
        if (flag != null && !flag.isBlank()) {
            flags.add(flag.strip());
        }
    }

    public boolean hasFlag(String flag) {
        return flag != null && flags.contains(flag.strip());
    }

    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }
}
```

- **Tác dụng:** Ghi lại `flagKey` từ các lựa chọn của người chơi (như `play_along`, `sense_sadness`, `protect_sanbaka`, `refuse_sleep`) xuyên suốt từ Intro -> Wave 1..14 -> Epilogue, sẵn sàng cho các nhánh rẽ mở rộng ở Chương II.

#### (2) `StoryLoader.java` — Bộ phân tích JSON bằng Jackson Streaming Parser
**Vị trí:** [StoryLoader.java#L24-L69](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryLoader.java#L24-L69) và [StoryLoader.java#L85-L143](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryLoader.java#L85-L143)

```java
    public static StoryChapter load(String resourcePath) {
        try (InputStream input = StoryLoader.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalStateException("Không tìm thấy tệp cốt truyện: " + resourcePath);
            }
            try (JsonParser p = FACTORY.createParser(input)) {
                if (p.nextToken() != JsonToken.START_OBJECT) {
                    throw new IOException("Tệp cốt truyện phải là JSON object: " + resourcePath);
                }
                return parseChapter(p, resourcePath);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Lỗi đọc cốt truyện " + resourcePath + ": " + e.getMessage(), e);
        }
    }
```

```java
        while (p.nextToken() != JsonToken.END_OBJECT) {
            String field = p.getCurrentName();
            p.nextToken();
            switch (field) {
                case "badge" -> badge = p.getValueAsString("");
                case "title" -> title = p.getValueAsString("");
                case "speakerName" -> speakerName = p.getValueAsString("SANBAKA");
                case "speakerRole" -> speakerRole = p.getValueAsString("");
                case "portraitAsset" -> portraitAsset = p.getValueAsString("story/sanbaka_confident");
                case "speakerSide" -> speakerSide = StoryBeat.SpeakerSide.valueOf(p.getValueAsString());
                case "sceneKey" -> sceneKey = StoryBeat.SceneKey.valueOf(p.getValueAsString());
                case "lines" -> lines = parseStringList(p, src);
                case "choices" -> choices = parseChoiceList(p, src);
                default -> p.skipChildren();
            }
        }
```

- **Lý do thiết kế đáng chú ý khi bảo vệ:**
  - Dự án Maven chỉ có `jackson-core` (không cần kéo thêm thư viện nặng `jackson-databind` hay reflection), vì vậy `StoryLoader` dùng trực tiếp `JsonFactory` và `JsonParser` dạng streaming để đọc từng token.
  - Gọi `p.skipChildren()` ở nhánh `default` giúp bỏ qua an toàn các trường lạ nếu file JSON sau này bổ sung metadata mới (tương thích ngược).
  - Hàm `parseChoiceList(...)` ([L115-L143](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryLoader.java#L115-L143)) gọi đệ quy lại `parseBeat(p, src)` cho trường `"reaction"`.

#### (3) `StoryRegistry.java` & `StoryCampaign.java` — Danh mục mở rộng & Cache
**Vị trí:** [StoryRegistry.java#L19-L48](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java#L19-L48) và [StoryCampaign.java#L4-L12](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryCampaign.java#L4-L12)

```java
    private static final List<ChapterMeta> CATALOG = List.of(
            new ChapterMeta(
                    "chapter1",
                    1,
                    "23:59 · Đêm Không Ngày Mai",
                    "14 đợt trước bình minh · Câu chuyện cùng Sanbaka",
                    true
            ),
            new ChapterMeta(
                    "chapter2",
                    2,
                    "Bóng Mờ Sau Bình Minh",
                    "Sắp mở khóa · Quay lại cứu Sanbaka",
                    false
            )
    );

    private static final Map<String, StoryChapter> CACHE = new ConcurrentHashMap<>();

    public static StoryChapter loadChapter(String id) {
        return CACHE.computeIfAbsent(id, key -> StoryLoader.load("/story/" + key + ".json"));
    }
```

- **Tác dụng:** Đọc đĩa JSON **duy nhất 1 lần** nhờ `CACHE.computeIfAbsent(...)`, các lần chơi lại lấy thẳng từ RAM. Đồng thời `CATALOG` đã chuẩn bị sẵn chỗ cho `chapter2` mà không cần sửa cấu trúc engine.

#### (4) Ví dụ dữ liệu trong `chapter1.json`
**Vị trí:** [chapter1.json#L1-L21](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/resources/story/chapter1.json#L1-L21) và [chapter1.json#L50-L95](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/resources/story/chapter1.json#L50-L95)

```json
{
  "id": "chapter1",
  "number": 1,
  "title": "23:59 · Đêm Không Ngày Mai",
  "subtitle": "14 đợt trước bình minh · Câu chuyện cùng Sanbaka",
  "summary": "Đêm nay đồng hồ sân trường dừng mãi ở 23:59. Giữa khung cảnh pixel rực rỡ, quầy Bún Bò không bao giờ nguội và những con quái vật trông thật ngộ nghĩnh, Sanbaka dùng nụ cười cà khịa để che giấu nỗi cô đơn của ba vòng lặp cũ và dẫn dắt cậu vượt qua 14 đợt để tìm lại bình minh thật sự.",
```

```json
    {
      "badge": "VẠCH PHẤN",
      "title": "Những Vạch Phấn Sau Chân Cổng",
      "speakerName": "SANBAKA",
      "speakerRole": "Hơi mất tự nhiên",
      "portraitAsset": "story/sanbaka_thinking",
      "speakerSide": "RIGHT_HEROINE",
      "sceneKey": "GATE_DUSK",
      "lines": [
        "Này, ai cho cậu ngó ra sau chân Cổng Parabol thế hả?! Chỉ là mấy vạch phấn vớ vẩn tôi gạch lúc rảnh thôi mà, soi kỹ thế làm gì!",
        "Đêm nay dài lắm đấy tân binh. Trước khi đợt đầu tiên tràn vào sân, cậu định coi cái đêm kỳ quặc này là gì đây?"
      ],
      "choices": [
        {
          "label": "Coi như ván game thủ cổng cho vui! Tiền bối cổ vũ, tôi cân hết!",
          "flagKey": "play_along",
          "reaction": { ... }
        },
        {
          "label": "Sân trường sáng đèn mà sao cô đơn quá... Tiền bối ở đây lâu rồi à?",
          "flagKey": "sense_sadness",
          "reaction": { ... }
        }
      ]
    }
```

- **Tác dụng:** Tách biệt hoàn toàn lời thoại, tên wave, lựa chọn, chân dung biểu cảm khỏi Java. Khi sửa chữ hoặc viết thêm Chương 2, không cần sửa bất kỳ class UI hay Wave nào.

---

### Tầng 3 — Tích hợp `WaveManager` & `GamePanel`

#### (1) `WaveManager.java` — Nạp chồng Constructor cho 2 chế độ & phát thoại theo Wave
**Vị trí:** [WaveManager.java#L59-L98](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/wave/WaveManager.java#L59-L98) và [WaveManager.java#L126-L192](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/wave/WaveManager.java#L126-L192)

```java
    public WaveManager(GamePanel gp) {
        this(gp, null);
    }

    public WaveManager(GamePanel gp, StoryChapter storyChapter) {
        this.gp = gp;
        this.storyChapter = storyChapter;
        if (storyChapter != null && !storyChapter.stages().isEmpty()) {
            this.pendingDialogue = storyChapter.stages().getFirst().dialogue();
        }
    }
```

```java
    public ChapterStage getCurrentStage() {
        if (storyChapter == null) {
            return null;
        }
        int idx = currentWave.getWaveNumber() - 1;
        if (idx < 0 || idx >= storyChapter.stages().size()) {
            return null;
        }
        return storyChapter.stages().get(idx);
    }

    public int getTotalWaves() {
        return storyChapter != null ? storyChapter.stages().size() : MAX_WAVES;
    }

    public List<StoryBeat> consumePendingDialogue() {
        List<StoryBeat> dialogueList = pendingDialogue;
        pendingDialogue = List.of();
        return dialogueList;
    }
```

```java
        ChapterStage stage = getCurrentStage();
        int interval = stage != null ? stage.spawnInterval() : currentWave.getSpawnInterval();
        int targetCount = stage != null ? stage.monsterCount() : currentWave.getMonsterCount();
        ...
        boolean needIceBear = stage != null
                ? stage.hasIceBearBoss()
                : (currentWave.getWaveNumber() == 4 || currentWave.getWaveNumber() == 8);
        ...
        boolean needBulletHell = stage != null
                ? (stage.hasBulletHellBoss() || stage.hasCalculusBoss())
                : currentWave.hasBoss();
```

Và khi chuyển sang wave mới ở [WaveManager.java#L292-L303](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/wave/WaveManager.java#L292-L303):
```java
    private void nextWave() {
        currentWave = new Wave(currentWave.getWaveNumber() + 1);
        spawnedCount = 0;
        iceBearSpawned = false;
        spawnTimer = 0;
        waveDelay = 0;
        bulletHellBossSpawned = false;
        ChapterStage stage = getCurrentStage();
        if (stage != null && stage.hasDialogue()) {
            pendingDialogue = stage.dialogue();
        }
    }
```

- **Tác dụng:**
  - **Constructor Overloading:** `new WaveManager(gp)` chạy chế độ Tự do 10 wave; `new WaveManager(gp, chapter)` chạy chế độ Cốt truyện 14 wave và đặt sẵn thoại của Wave 1 vào `pendingDialogue`.
  - **Producer-Consumer an toàn (Consume Once):** `WaveManager` chỉ sinh ra danh sách `pendingDialogue` khi bắt đầu wave mới có thoại (Wave 1, 4, 7, 11, 14) mà không phụ thuộc vào UI; `GamePanel` tiêu thụ (`consumePendingDialogue()`) một lần rồi xóa rỗng để tránh lặp thoại vô tận mỗi khung hình.

#### (2) `GamePanel.java` — Các điểm nối chuyển cảnh Cốt truyện
**Vị trí:** [GamePanel.java#L251-L287](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L251-L287) và [GamePanel.java#L456-L489](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L456-L489)

```java
    /** Bắt đầu phần dẫn chuyện cốt truyện trước khi vào Chương 1. */
    public void startStoryIntro() {
        resetWorldState();
        StoryChapter chapter = StoryCampaign.chapter1();
        activeStoryChapter = chapter;
        activeStorySession = new StorySession(chapter);
        storyIntro.openOpening(chapter, activeStorySession);
        gameState = GameState.INTRO;
    }

    /** Khởi động chiến dịch cho một chương cốt truyện cụ thể. */
    public void startStoryChapter(StoryChapter chapter) {
        resetWorldState();
        activeStoryChapter = chapter;
        if (activeStorySession == null || activeStorySession.getChapter() != chapter) {
            activeStorySession = new StorySession(chapter);
        }
        waveManager = new WaveManager(this, chapter);
        List<StoryBeat> initialDialogue = waveManager.consumePendingDialogue();
        if (!initialDialogue.isEmpty()) {
            storyOverlay.show(initialDialogue, activeStorySession);
        }
        gameState = GameState.PLAYING;
    }

    /** Chuyển từ phần kết cốt truyện sang màn hình tổng kết chương. */
    public void finishStoryEpilogue() {
        clearTransientInputState();
        gameState = GameState.GAME_OVER;
    }
```

```java
            waveManager.update();
            List<StoryBeat> pendingDialogue = waveManager.consumePendingDialogue();
            if (!pendingDialogue.isEmpty()) {
                clearTransientInputState();
                player.cancelAttackCharge();
                storyOverlay.show(pendingDialogue, activeStorySession);
            }
```

```java
            // Kiểm tra điều kiện kết thúc
            if (!gate.alive || !player.alive || waveManager.isCompleted()) {
                cancelDefensePlacement();
                if (activeStoryChapter != null && waveManager.isCompleted()
                        && gate.alive && player.alive && !storyEpilogueShown) {
                    storyEpilogueShown = true;
                    clearTransientInputState();
                    storyIntro.openEpilogue(activeStoryChapter, activeStorySession);
                    gameState = GameState.INTRO;
                } else {
                    gameState = GameState.GAME_OVER;
                }
            }
```

- **Tác dụng:**
  - `startStoryChapter()` vừa đổi `waveManager` sang bản 14 wave vừa giữ lại `activeStorySession` đã tạo từ lúc `INTRO` để không mất các lựa chọn người chơi đã chọn.
  - Khi `pendingDialogue` bật lên giữa trận (`L457-L462`), `GamePanel` gọi `clearTransientInputState()` và `player.cancelAttackCharge()` để nhân vật không bị kẹt phím di chuyển hay đọng lực tụ chiêu trong lúc thoại đang mở.
  - Khi thắng trọn Wave 14 (`L480-L486`), cờ `storyEpilogueShown` bảo đảm mở đúng 1 lần `storyIntro.openEpilogue(...)` trước khi sang màn hình `GAME_OVER`.

---

### Tầng 4 — Giao diện Cốt truyện (`StoryIntroScreen` & `StoryDialogueOverlay`)

Hai màn hình cốt truyện dùng lại triệt để các hàm vẽ `static` của nhau để tránh nhân đôi code (DRY): `StoryDialogueOverlay` giữ phần vẽ nhân vật (`drawSpeakerVisuals`), hộp lựa chọn (`drawChoices`), hộp thoại (`drawDialogueCard`) và ngắt dòng tiếng Việt (`wrapText`); còn `StoryIntroScreen` tái sử dụng trực tiếp các hàm đó trên nền sân khấu pixel-art toàn màn hình.

#### (1) `StoryIntroScreen.java` — Màn hình Mở đầu (`OPENING`) & Kết thúc (`EPILOGUE`)
**Vị trí:** [StoryIntroScreen.java#L29-L32](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java#L29-L32), [StoryIntroScreen.java#L76-L104](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java#L76-L104), [StoryIntroScreen.java#L171-L215](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java#L171-L215), [StoryIntroScreen.java#L295-L330](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java#L295-L330)

```java
    public enum Mode {
        OPENING,
        EPILOGUE
    }
```

```java
    public void openOpening(StoryChapter storyChapter, StorySession storySession) {
        this.chapter = storyChapter;
        this.session = storySession != null ? storySession : new StorySession(storyChapter);
        this.scenes.clear();
        this.scenes.addAll(storyChapter.introScenes());
        this.mode = Mode.OPENING;
        this.sceneIndex = 0;
        this.selectedChoice = 0;
        this.tick = 0;
        this.transitionTicks = 0;
        this.revealedChars = 0;
    }

    public void openEpilogue(StoryChapter storyChapter, StorySession storySession) {
        ...
        this.scenes.addAll(storyChapter.epilogueScenes());
        this.mode = Mode.EPILOGUE;
        ...
    }
```

```java
    private void confirmChoice(int choiceIdx) {
        StoryBeat beat = currentScene();
        if (choiceIdx < 0 || choiceIdx >= beat.choices().size()) {
            return;
        }
        StoryChoice chosen = beat.choices().get(choiceIdx);
        if (session != null) {
            session.recordFlag(chosen.flagKey());
        }
        if (chosen.reaction() != null) {
            StoryDialogueOverlay.insertOrReplaceReaction(scenes, sceneIndex, beat, chosen.reaction());
        }
        if (sceneIndex < scenes.size() - 1) {
            jumpToScene(sceneIndex + 1);
        } else {
            finishCurrentMode();
        }
    }
```

```java
        switch (beat.sceneKey()) {
            case GATE_DUSK -> drawGateDuskScene(g);
            case MONSTER_INVASION -> drawMonsterInvasionScene(g);
            case WORKSHOP_BLUEPRINT -> drawWorkshopScene(g);
            case CHAPTER1_ICE_BEAR -> drawChapter1IceBearScene(g);
            case FINAL_BOSS_TEASER, IN_GAME_OVERLAY -> drawFinalBossTeaserScene(g);
        }
```

- **Tác dụng:**
  - `Mode.OPENING` vs `Mode.EPILOGUE`: Dùng **cùng một class UI** cho cả lúc mở đầu và lúc kết thúc game — kết thúc `OPENING` gọi `gp.startStoryChapter(chapter)` vào Wave 1; kết thúc `EPILOGUE` gọi `gp.finishStoryEpilogue()` ra màn tổng kết.
  - `CHARS_PER_TICK = 2` ([L45](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java#L45), [L205-L208](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java#L205-L208)): Hiệu ứng đánh máy (typewriter) hiện 2 ký tự mỗi frame; nếu nhấn Space/Enter giữa chừng khi chữ chưa chạy xong thì hiện hết ngay (`revealedChars = total`), nhấn thêm lần nữa mới sang cảnh tiếp.
  - **Sân khấu minh họa động (`L318-L324`):** Tự vẽ các cảnh sống động từ asset game mà không cần lưu ảnh chụp màn hình tĩnh (hạt sáng, đoàn quái hành quân, xưởng Bún Bò, Gấu Băng tuyết rơi, vòng tròn ma thuật xoay quanh boss Đạn Vòng).

#### (2) `StoryDialogueOverlay.java` — Thoại nhiều lượt giữa trận & Bộ vẽ dùng chung
**Vị trí:** [StoryDialogueOverlay.java#L60-L88](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L60-L88), [StoryDialogueOverlay.java#L137-L163](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L137-L163), [StoryDialogueOverlay.java#L333-L407](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L333-L407), [StoryDialogueOverlay.java#L524-L545](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L524-L545)

```java
    public void show(List<StoryBeat> beats, StorySession session) {
        queue.clear();
        if (beats == null || beats.isEmpty()) {
            this.session = null;
            beatIndex = 0;
            return;
        }
        queue.addAll(beats);
        this.session = session;
        this.beatIndex = 0;
        this.selectedChoice = 0;
        this.tick = 0;
        this.transitionTicks = 0;
        this.revealedChars = 0;
    }

    public boolean isActive() {
        return !queue.isEmpty() && beatIndex < queue.size();
    }
```

```java
    static void insertOrReplaceReaction(List<StoryBeat> list, int currentIdx, StoryBeat current, StoryBeat reaction) {
        if (currentIdx + 1 < list.size()) {
            StoryBeat next = list.get(currentIdx + 1);
            for (StoryChoice choice : current.choices()) {
                if (choice.reaction() != null && choice.reaction().equals(next)) {
                    list.set(currentIdx + 1, reaction);
                    return;
                }
            }
        }
        list.add(currentIdx + 1, reaction);
    }
```

```java
    static void drawSpeakerVisuals(...) {
        if (beat.speakerSide() == StoryBeat.SpeakerSide.RIGHT_HEROINE) {
            drawPortrait(source, gp, beat.portraitAsset(),
                    rightX, rightY, rightW, rightH, tick, transitionTicks, transitionFrames, 1.0f);
            return;
        }

        // Giữ Sanbaka mờ nhẹ ở bên phải khi nhân vật phía trái đang lên tiếng
        drawPortrait(source, gp, "story/sanbaka_confident",
                rightX + 12, rightY + 6, rightW, rightH, tick, transitionFrames, transitionFrames, 0.36f);

        boolean isEnemy = beat.speakerSide() == StoryBeat.SpeakerSide.LEFT_ENEMY;
        drawLeftPortraitCard(source, gp, beat, 34, leftCardY, 144, 152, isEnemy, tick);
    }
```

```java
        if ("story/ice_bear".equals(beat.portraitAsset())) {
            Graphics2D bearG = (Graphics2D) g.create();
            bearG.setClip(x + 2, drawY + 26, w - 4, h - 28);
            bearG.translate(x + w / 2 - 24, drawY + h / 2 - 14);
            new IceBearBoss(gp, 0, 0).draw(bearG);
            bearG.dispose();
            g.dispose();
            return;
        }
```

```java
    static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (fm.stringWidth(candidate) <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                }
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }
```

- **Tác dụng từng khối lệnh:**
  1. `insertOrReplaceReaction(...)`: Cho phép người chơi bấm nút **"◀ Cảnh trước"** quay lại chọn lại đáp án khác mà danh sách thoại không bị chèn trùng câu phản hồi cũ (ghi đè sạch vào vị trí `currentIdx + 1`).
  2. `drawSpeakerVisuals(...)`: Khi `LEFT_PLAYER` hoặc `LEFT_ENEMY` nói (ví dụ Sinh viên hoặc Boss ở Wave 1, 4, 7, 11, 14), Sanbaka tự động hạ độ mờ xuống `0.36f` bên phải còn người nói hiện nổi bật trong khung thẻ bên trái — chuẩn bố cục Visual Novel.
  3. **Vẽ Gấu Băng thủ công (`L383-L391`):** Vì `IceBearBoss` trong game được vẽ bằng hình học `Graphics2D` (không dùng file PNG riêng), khi `portraitAsset` là `"story/ice_bear"`, hàm tạo `Graphics2D` con có `setClip(...)` để gọi thẳng `new IceBearBoss(gp, 0, 0).draw(bearG)` vào gọn trong khung chân dung.
  4. `drawPortrait(...)` ([L409-L458](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L409-L458)): Tạo hiệu ứng trượt mượt bậc hai (`36 * ease * ease`), nhịp thở `Math.sin(tick * 0.06)`, và hào quang `RadialGradientPaint` sau lưng Sanbaka khi đang nói.
  5. `wrapText(...)`: Tự động tách chữ tiếng Việt theo đúng chiều rộng pixel của `FontMetrics`, bảo đảm không bao giờ tràn khỏi hộp thoại.

---

## Phần 4: Tổng hợp các nguyên lý OOP & Design Patterns đã áp dụng

| Nguyên lý / Pattern | Nơi áp dụng cụ thể | Cách trả lời khi giảng viên hỏi |
| :--- | :--- | :--- |
| **Encapsulation & Immutability (Đóng gói & Bất biến)** | [StoryBeat.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryBeat.java), [ChapterStage.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/ChapterStage.java), [StoryChapter.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryChapter.java), [StorySession.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StorySession.java) | Dùng Java `record` kết hợp `List.copyOf(...)` trong compact constructor để dữ liệu kịch bản chỉ đọc sau khi nạp JSON; `StorySession` ẩn `Set<String> flags` và chỉ trả `Collections.unmodifiableSet(...)`. |
| **Composition (Hợp thành — Has-a)** | [GamePanel.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java), [StoryChapter.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryChapter.java) | `GamePanel` giữ các thành phần UI chuyên biệt (`TitleScreen`, `HUD`, `StoryIntroScreen`, `StoryDialogueOverlay`, `WaveManager`) thay vì nhồi tất cả logic vẽ và state vào 1 lớp khổng lồ. |
| **Method/Constructor Overloading (Đa hình tĩnh)** | [WaveManager.java#L59-L69](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/wave/WaveManager.java#L59-L69), [StoryDialogueOverlay.java#L56-L60](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L56-L60) | `WaveManager(gp)` cho Tự do 10 wave và `WaveManager(gp, StoryChapter)` cho Cốt truyện 14 wave dùng chung hoàn toàn engine spawn quái/boss. |
| **Single Responsibility Principle (SRP)** | Tách `story/*` (Model & Loader), `wave/WaveManager` (Logic đợt quái), `ui/*` (Hiển thị) | Thay đổi kịch bản không đụng `WaveManager`, đổi giao diện hộp thoại không đụng `StoryLoader`. |
| **Open/Closed Principle (OCP — Data-Driven)** | [StoryRegistry.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java), [StoryLoader.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryLoader.java), [chapter1.json](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/resources/story/chapter1.json) | Muốn thêm Chương 2, 3 chỉ cần tạo file `chapter2.json` và mở khóa trong `StoryRegistry.CATALOG`, không phải sửa code xử lý luồng cốt truyện. |
| **DRY (Don't Repeat Yourself)** | [MenuPanel.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/MenuPanel.java), [StoryDialogueOverlay.java#L308-L545](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L308-L545) | Gom màu và khung nút vào `MenuPanel`; `StoryIntroScreen` tái sử dụng `drawSpeakerVisuals`, `drawChoices`, `drawDialogueCard`, `getChoiceRect` của `StoryDialogueOverlay`. |
| **Enum & State Machine** | [GameState.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GameState.java), [StoryBeat.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryBeat.java), [StoryIntroScreen.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryIntroScreen.java) | Dùng `GameState`, `SpeakerSide`, `SceneKey`, `StoryIntroScreen.Mode` kết hợp `switch` biểu thức Java 21 để compiler kiểm tra đủ nhánh. |
| **Caching / Lazy Load** | [StoryRegistry.java#L36-L47](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryRegistry.java#L36-L47) | `ConcurrentHashMap.computeIfAbsent(...)` chỉ parse file JSON 1 lần duy nhất mỗi chương. |

---

## Phần 5: Bộ câu hỏi bảo vệ thường gặp & Lộ trình ôn 15 phút

### 5.1. 8 câu hỏi giảng viên hay hỏi & Đáp án chuẩn

1. **Hỏi: Tại sao lại lưu cốt truyện ở file `.json` mà không viết thẳng chuỗi `String` vào class Java?**
   - *Đáp:* Tách **dữ liệu (data)** khỏi **mã thực thi (logic)** theo hướng Data-Driven: dễ chỉnh lời thoại, dễ mở rộng Chương 2 (`chapter2.json`) qua `StoryRegistry` mà không sửa `StoryIntroScreen` hay `WaveManager` (đảm bảo nguyên lý Open/Closed).

2. **Hỏi: Dự án không dùng `jackson-databind` hay `Gson`, làm sao đọc được file `chapter1.json`?**
   - *Đáp:* Dùng bộ phân tích luồng (**Streaming API**) có sẵn của `jackson-core` (`JsonFactory` + `JsonParser`) trong [StoryLoader.java](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/story/StoryLoader.java#L19-L69), vừa nhẹ, không thêm dependency mới, vừa kiểm soát tường minh giá trị mặc định và enum.

3. **Hỏi: Làm sao game không bị trôi hay quái đánh chết người chơi trong lúc đang đọc thoại giữa trận?**
   - *Đáp:* Trong [GamePanel.java#L368-L373](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L368-L373), ngay đầu `update()` có nhánh `if (isWorldRunning() && storyOverlay.isActive()) { storyOverlay.update(); ... return; }`. Nhờ `return` sớm nên thế giới đứng yên khi hộp thoại đang mở.

4. **Hỏi: Nếu một wave có tới 4–5 câu thoại qua lại giữa Sanbaka, Sinh viên và Boss, hệ thống xử lý thế nào?**
   - *Đáp:* Mỗi `ChapterStage` chứa `List<StoryBeat> dialogue` (không chỉ 1 câu đơn lẻ). `StoryDialogueOverlay` nhận toàn bộ danh sách đó vào `queue` và duyệt tuần tự bằng `beatIndex`, đồng thời dựa vào `SpeakerSide` để đổi vị trí hiển thị nhân vật trái/phải.

5. **Hỏi: Khi người chơi chọn một đáp án ở câu hỏi tương tác, chuyện gì xảy ra trong code?**
   - *Đáp:* `confirmChoice()` ([StoryDialogueOverlay.java#L137-L150](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/StoryDialogueOverlay.java#L137-L150)) làm 2 việc: (1) gọi `session.recordFlag(chosen.flagKey())` để lưu lựa chọn vào `StorySession`, (2) gọi `insertOrReplaceReaction(...)` chèn `reaction` của Sanbaka ngay sau cảnh hiện tại rồi chuyển tiếp. Nếu bấm quay lại chọn đáp án khác, phản hồi cũ được thay thế sạch.

6. **Hỏi: Sự khác nhau giữa chế độ "Cốt truyện (14 Wave)" và "Vào trận tự do" nằm ở đâu?**
   - *Đáp:* Chỉ khác ở cách khởi tạo `WaveManager` trong `GamePanel`: Tự do gọi `new WaveManager(this)` (10 wave mặc định), còn Cốt truyện gọi `new WaveManager(this, chapter)` (14 `ChapterStage` từ JSON + `pendingDialogue` ở Wave 1, 4, 7, 11, 14). Toàn bộ cơ chế di chuyển, bắn, xưởng chế tạo dùng chung 100%.

7. **Hỏi: Tại sao mở thoại giữa trận hoặc bật túi đồ mà thanh phím tắt ở đáy `HUD` không bị lộ ra?**
   - *Đáp:* Ở [HUD.java#L69-L70](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/ui/HUD.java#L69-L70), phần vẽ hotbar và phím tắt được bọc điều kiện `!gp.getStoryOverlay().isActive()` cùng với các cờ menu khác.

8. **Hỏi: Vì sao thu phóng cửa sổ game hoặc bật F11 toàn màn hình mà UI không bị méo tỉ lệ?**
   - *Đáp:* Đầu `GamePanel.paintComponent()` ([L1005-L1009](file:///d:/Laptrinh_Workplace/ProjectOOP_/Game/src/main/java/game/GamePanel.java#L1005-L1009)) tính hệ số `scale = Math.min(getWidth() / (double) screenWidth, getHeight() / (double) screenHeight)` và dùng `g2.translate(offsetX, offsetY); g2.scale(scale, scale);` để giữ cố định không gian tọa độ logic `1024 × 572`.

---

### 5.2. Lộ trình đọc lại 15 phút trước giờ bảo vệ

- **Phút 0–3:** Nhìn lại **2 sơ đồ Mermaid ở Phần 1** để nhớ toàn cảnh đường đi từ `TITLE -> INTRO -> PLAYING (Wave 1..14 + Overlay) -> EPILOGUE -> GAME_OVER`.
- **Phút 3–7:** Mở nhanh **3 hàm xương sống trong `GamePanel.java`**:
  1. `startStoryIntro()` / `startStoryChapter()` / `finishStoryEpilogue()` (`L252-L280`)
  2. `update()` (`L355-L373` và `L456-L489`)
  3. `paintComponent()` (`L1001-L1103`)
- **Phút 7–11:** Đọc lại **cấu trúc Model + `StoryLoader` + `WaveManager`**: nhớ tên 4 `record` (`StoryChapter`, `ChapterStage`, `StoryBeat`, `StoryChoice`) và cách `WaveManager.consumePendingDialogue()` giao tiếp với `GamePanel`.
- **Phút 11–15:** Đọc nhanh **`TitleScreen`, `HUD`, `StoryIntroScreen`, `StoryDialogueOverlay`** để nắm cơ chế typewriter (`CHARS_PER_TICK`), `drawSpeakerVisuals()`, và lý do tách `MenuPanel`.
