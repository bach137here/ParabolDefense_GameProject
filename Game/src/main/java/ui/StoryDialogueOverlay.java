package ui;


import view.Viewport;
import entity.monster.IceBearBoss;
import game.AssetManager;
import game.GamePanel;
import game.SoundEffect;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import story.StoryBeat;
import story.StoryChoice;
import story.StorySession;
import static ui.MenuPanel.*;

/**
 * Lớp phủ hội thoại đa nhân vật trong trận (hỗ trợ chuỗi nhiều thoại và lựa chọn tương tác):
 * giữ nguyên cảnh sân trường hoặc xưởng phía sau trong khi Sanbaka, Sinh viên hoặc Boss đối đáp.
 */
public final class StoryDialogueOverlay {

    static final Color HUST_CRIMSON = new Color(184, 41, 47);
    static final Color HUST_CRIMSON_DARK = new Color(118, 25, 31);

    static final int DIALOGUE_X = 14;
    static final int DIALOGUE_W = 996;
    static final int DIALOGUE_BOTTOM = 556;
    private static final int MIN_DIALOGUE_H = 148;
    private static final int MAX_DIALOGUE_H = 264;
    private static final int TEXT_PAD_X = 20;
    private static final int BODY_FONT_SIZE = 15;
    private static final int LINE_HEIGHT = 22;
    private static final int PARAGRAPH_GAP = 4;
    private static final Rectangle CONTINUE_BUTTON = new Rectangle(
            DIALOGUE_X + DIALOGUE_W - 14 - 162, DIALOGUE_BOTTOM - 42, 162, 30);
    private static final int CHARS_PER_TICK = 2;
    private static final int TRANSITION_FRAMES = 10;

    private static final BufferedImage MEASURE_CANVAS = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    private static final FontMetrics BODY_METRICS = createMetrics(Font.PLAIN, BODY_FONT_SIZE);
    private static final FontMetrics CHOICE_METRICS = createMetrics(Font.BOLD, 13);

    private static StoryBeat lastBoundsBeat;
    private static int lastBoundsX;
    private static int lastBoundsW;
    private static int lastBoundsBottom;
    private static Rectangle lastBoundsResult;
    private static BufferedImage iceBearPortraitCache;
    private static int iceBearCacheW;
    private static int iceBearCacheH;

    private static FontMetrics createMetrics(int style, int size) {
        Graphics2D mg = MEASURE_CANVAS.createGraphics();
        UIFont.enableTextAntialiasing(mg);
        FontMetrics fm = mg.getFontMetrics(UIFont.of(style, size));
        mg.dispose();
        return fm;
    }

    private static FontMetrics measureMetrics(int style, int size) {
        if (style == Font.PLAIN && size == BODY_FONT_SIZE) {
            return BODY_METRICS;
        }
        if (style == Font.BOLD && size == 13) {
            return CHOICE_METRICS;
        }
        return createMetrics(style, size);
    }

    static Rectangle computeDialogueBounds(StoryBeat beat, int boxX, int boxW, int bottomY) {
        if (beat == null || beat.lines().isEmpty()) {
            return new Rectangle(boxX, bottomY - MIN_DIALOGUE_H, boxW, MIN_DIALOGUE_H);
        }
        if (beat == lastBoundsBeat && boxX == lastBoundsX && boxW == lastBoundsW
                && bottomY == lastBoundsBottom && lastBoundsResult != null) {
            return new Rectangle(lastBoundsResult);
        }
        FontMetrics fm = measureMetrics(Font.PLAIN, BODY_FONT_SIZE);
        int maxTextWidth = boxW - TEXT_PAD_X * 2;
        int totalLines = 0;
        for (String paragraph : beat.lines()) {
            List<String> wrapped = wrapText(paragraph, fm, maxTextWidth);
            totalLines += Math.max(1, wrapped.size());
        }
        int paragraphs = beat.lines().size();
        int neededH = 86 + Math.max(0, totalLines - 1) * LINE_HEIGHT + Math.max(0, paragraphs - 1) * PARAGRAPH_GAP;
        int boxH = Math.clamp(neededH, MIN_DIALOGUE_H, MAX_DIALOGUE_H);
        Rectangle result = new Rectangle(boxX, bottomY - boxH, boxW, boxH);
        lastBoundsBeat = beat;
        lastBoundsX = boxX;
        lastBoundsW = boxW;
        lastBoundsBottom = bottomY;
        lastBoundsResult = result;
        return new Rectangle(result);
    }

    private static BufferedImage getIceBearPortrait(GamePanel gp, int clipW, int clipH, int offsetX, int offsetY) {
        if (iceBearPortraitCache != null && iceBearCacheW == clipW && iceBearCacheH == clipH) {
            return iceBearPortraitCache;
        }
        BufferedImage img = new BufferedImage(clipW, clipH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bearG = img.createGraphics();
        bearG.translate(offsetX, offsetY);
        new IceBearBoss(gp, 0, 0).draw(bearG);
        bearG.dispose();
        iceBearPortraitCache = AssetManager.toCompatibleImage(img);
        iceBearCacheW = clipW;
        iceBearCacheH = clipH;
        return iceBearPortraitCache;
    }

    private final GamePanel gp;
    private final List<StoryBeat> queue = new ArrayList<>();
    private StorySession session;
    private int beatIndex;
    private int selectedChoice;
    private int tick;
    private int transitionTicks;
    private int revealedChars;
    private int prevMouseX = -1;
    private int prevMouseY = -1;

    public StoryDialogueOverlay(GamePanel gp) {
        this.gp = gp;
    }

    public void show(StoryBeat beat) {
        show(beat == null ? List.of() : List.of(beat), null);
    }

    public void show(List<StoryBeat> beats, StorySession session) {
        queue.clear();
        List<StoryBeat> visible = StoryBeat.filterVisible(beats, session);
        if (visible.isEmpty()) {
            this.session = null;
            beatIndex = 0;
            return;
        }
        queue.addAll(visible);
        this.session = session;
        this.beatIndex = 0;
        this.selectedChoice = 0;
        this.tick = 0;
        this.transitionTicks = 0;
        this.revealedChars = 0;
    }

    public void close() {
        StorySession closedSession = this.session;
        queue.clear();
        session = null;
        beatIndex = 0;
        selectedChoice = 0;
        tick = 0;
        transitionTicks = 0;
        revealedChars = 0;
        if (closedSession != null && closedSession == gp.getStorySession()) {
            gp.applyPendingStoryEffects();
        }
    }

    public boolean isActive() {
        return !queue.isEmpty() && beatIndex < queue.size();
    }

    public StoryBeat getActiveBeat() {
        return isActive() ? queue.get(beatIndex) : null;
    }

    public int getBeatIndex() {
        return beatIndex;
    }

    public int getBeatCount() {
        return queue.size();
    }

    public boolean isTextFullyRevealed() {
        StoryBeat beat = getActiveBeat();
        return beat == null || revealedChars >= totalChars(beat);
    }

    public boolean hasActiveChoices() {
        StoryBeat beat = getActiveBeat();
        return beat != null && beat.hasChoices() && isTextFullyRevealed();
    }

    public int getSelectedChoice() {
        return selectedChoice;
    }

    public Rectangle getChoiceBounds(int index) {
        StoryBeat beat = getActiveBeat();
        if (beat == null || index < 0 || index >= beat.choices().size()) {
            return new Rectangle();
        }
        Rectangle box = computeDialogueBounds(beat, DIALOGUE_X, DIALOGUE_W, DIALOGUE_BOTTOM);
        return getChoiceRect(beat, index, box.y);
    }

    private void advanceToNextBeat() {
        if (beatIndex < queue.size() - 1) {
            beatIndex++;
            selectedChoice = 0;
            transitionTicks = 0;
            revealedChars = 0;
            SoundEffect.play("ui_click");
        } else {
            SoundEffect.play("wave_start");
            close();
        }
    }

    private void confirmChoice(int choiceIdx) {
        StoryBeat beat = getActiveBeat();
        if (beat == null || choiceIdx < 0 || choiceIdx >= beat.choices().size()) {
            return;
        }
        StoryChoice chosen = beat.choices().get(choiceIdx);
        if (session != null) {
            session.recordChoice(beat, chosen);
        }
        if (chosen.reaction() != null) {
            insertOrReplaceReaction(queue, beatIndex, beat, chosen.reaction());
        }
        advanceToNextBeat();
    }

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

    public void update() {
        StoryBeat beat = getActiveBeat();
        if (beat == null) {
            return;
        }
        tick++;
        if (transitionTicks < TRANSITION_FRAMES) {
            transitionTicks++;
        }
        int total = totalChars(beat);
        if (revealedChars < total) {
            revealedChars = Math.min(total, revealedChars + CHARS_PER_TICK);
        }

        if (gp.keyH.escapePressed) {
            ensureDefaultChoices(queue, beatIndex, session);
            SoundEffect.play("ui_click");
            close();
            return;
        }

        int mx = (int) Math.round(gp.mouseH.mouseX);
        int my = (int) Math.round(gp.mouseH.mouseY);
        boolean movedMouse = prevMouseX >= 0 && (mx != prevMouseX || my != prevMouseY);
        prevMouseX = mx;
        prevMouseY = my;
        boolean clicked = gp.mouseH.leftClicked;

        if (hasActiveChoices()) {
            int count = beat.choices().size();
            if (gp.keyH.navUpPressed) {
                selectedChoice = Math.floorMod(selectedChoice - 1, count);
                SoundEffect.play("ui_click");
            } else if (gp.keyH.navDownPressed) {
                selectedChoice = Math.floorMod(selectedChoice + 1, count);
                SoundEffect.play("ui_click");
            }

            if (gp.keyH.slotPressed >= 0 && gp.keyH.slotPressed < count) {
                confirmChoice(gp.keyH.slotPressed);
                return;
            }

            Rectangle box = computeDialogueBounds(beat, DIALOGUE_X, DIALOGUE_W, DIALOGUE_BOTTOM);
            for (int i = 0; i < count; i++) {
                if (getChoiceRect(beat, i, box.y).contains(mx, my)) {
                    if (clicked) {
                        selectedChoice = i;
                        confirmChoice(i);
                        return;
                    }
                    if (movedMouse) {
                        selectedChoice = i;
                    }
                }
            }

            if (gp.keyH.restartPressed || gp.keyH.attackTapped || gp.keyH.interactPressed) {
                confirmChoice(selectedChoice);
            }
            return;
        }

        boolean wantAdvance = gp.keyH.restartPressed
                || gp.keyH.attackTapped
                || gp.keyH.interactPressed
                || gp.keyH.navRightPressed
                || clicked;

        if (wantAdvance) {
            if (!isTextFullyRevealed()) {
                revealedChars = total;
                SoundEffect.play("ui_click");
            } else {
                advanceToNextBeat();
            }
        }
    }

    public void draw(Graphics2D source) {
        StoryBeat beat = getActiveBeat();
        if (beat == null) {
            return;
        }
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        fill(g, 0, 0, Viewport.WIDTH, Viewport.HEIGHT, new Color(10, 14, 18, 125));

        Rectangle box = computeDialogueBounds(beat, DIALOGUE_X, DIALOGUE_W, DIALOGUE_BOTTOM);

        drawSpeakerVisuals(g, gp, beat, 690, 114, 292, 324, box.y - 178, tick, transitionTicks, TRANSITION_FRAMES);

        if (hasActiveChoices()) {
            drawChoices(g, beat, selectedChoice, box.y);
        }

        drawDialogueCard(g, beat, box.x, box.y, box.width, box.height, revealedChars);

        String stageTag = beat.badge() + " · " + beat.title() + " (" + (beatIndex + 1) + "/" + queue.size() + ")";
        int tagW = UIFont.stringWidth(g, stageTag, Font.BOLD, 12) + 30;
        int tagX = box.x + box.width - tagW - 16;
        int tagY = box.y - 22;
        smallFrame(g, tagX, tagY, tagW, 28, EDGE, PANEL);
        fill(g, tagX + 7, tagY + 7, 3, 14, GOLD);
        text(g, stageTag, tagX + 16, tagY + 19, 12, true, GOLD);

        boolean ready = isTextFullyRevealed();
        boolean lastBeat = beatIndex == queue.size() - 1 && !hasActiveChoices();
        String btnLabel = hasActiveChoices()
                ? "Lựa chọn ▲"
                : (!ready ? "Hiện hết ▶" : (lastBeat ? "Bắt đầu màn ▶" : "Tiếp tục ▶"));

        boolean continueHovered = CONTINUE_BUTTON.contains(gp.mouseH.mouseX, gp.mouseH.mouseY);
        smallButton(g, CONTINUE_BUTTON.x, CONTINUE_BUTTON.y, CONTINUE_BUTTON.width, CONTINUE_BUTTON.height,
                btnLabel, 13, (ready && !hasActiveChoices()) || continueHovered, true);

        g.dispose();
    }

    static int totalChars(StoryBeat beat) {
        int total = 0;
        for (String line : beat.lines()) {
            total += line.length();
        }
        return total;
    }

    static void ensureDefaultChoices(List<StoryBeat> beats, int fromIndex, StorySession session) {
        if (beats == null || session == null) return;
        for (int i = Math.max(0, fromIndex); i < beats.size(); i++) {
            StoryBeat b = beats.get(i);
            if (b == null || !b.hasChoices() || !b.isVisibleFor(session)) continue;
            if (!hasChosenFlag(b, session)) {
                session.recordChoice(b, defaultChoiceFor(b));
            }
        }
    }

    static boolean hasChosenFlag(StoryBeat beat, StorySession session) {
        if (beat == null || session == null) return false;
        for (StoryChoice choice : beat.choices()) {
            if (choice.flagKey() != null && !choice.flagKey().isBlank() && session.hasFlag(choice.flagKey())) {
                return true;
            }
        }
        return false;
    }

    private static StoryChoice defaultChoiceFor(StoryBeat beat) {
        StoryChoice first = beat.choices().getFirst();
        String key = first.flagKey() == null ? "" : first.flagKey().strip();
        if (beat.choices().size() > 1
                && ("overclock_core".equals(key) || "ch2_break_seal".equals(key) || "ch3_overload_mecha".equals(key))) {
            return beat.choices().get(1);
        }
        return first;
    }

    static Rectangle getChoiceRect(StoryBeat beat, int index, int dialogueTopY) {
        boolean hasLeftCard = beat != null && beat.speakerSide() != StoryBeat.SpeakerSide.RIGHT_HEROINE;
        return getChoiceRect(beat == null ? List.of() : beat.choices(), index, dialogueTopY, hasLeftCard);
    }

    static Rectangle getChoiceRect(List<StoryChoice> choices, int index, int dialogueTopY) {
        return getChoiceRect(choices, index, dialogueTopY, false);
    }

    private static Rectangle getChoiceRect(List<StoryChoice> choices, int index, int dialogueTopY, boolean avoidLeftCard) {
        int count = choices == null ? 0 : choices.size();
        FontMetrics fm = measureMetrics(Font.BOLD, 13);
        int maxLabelW = 0;
        if (choices != null) {
            for (StoryChoice c : choices) {
                maxLabelW = Math.max(maxLabelW, fm.stringWidth(c.label()));
            }
        }
        int startX = avoidLeftCard ? 194 : 34;
        int maxAllowedW = avoidLeftCard ? 798 : 944;
        int minAllowedW = avoidLeftCard ? 540 : 620;
        int w = Math.clamp(maxLabelW + 84, minAllowedW, maxAllowedW);
        int h = 34;
        int gap = 8;
        int bottomY = dialogueTopY - 34;
        int y = bottomY - (count - 1 - index) * (h + gap) - h;
        return new Rectangle(startX, y, w, h);
    }

    static void drawChoices(Graphics2D g, StoryBeat beat, int selectedIndex, int dialogueTopY) {
        boolean avoidLeftCard = beat != null && beat.speakerSide() != StoryBeat.SpeakerSide.RIGHT_HEROINE;
        drawChoices(g, beat == null ? List.of() : beat.choices(), selectedIndex, dialogueTopY, avoidLeftCard);
    }

    static void drawChoices(Graphics2D g, List<StoryChoice> choices, int selectedIndex, int dialogueTopY) {
        drawChoices(g, choices, selectedIndex, dialogueTopY, false);
    }

    private static void drawChoices(Graphics2D g, List<StoryChoice> choices, int selectedIndex, int dialogueTopY, boolean avoidLeftCard) {
        int count = choices.size();
        for (int i = 0; i < count; i++) {
            Rectangle r = getChoiceRect(choices, i, dialogueTopY, avoidLeftCard);
            boolean selected = i == selectedIndex;
            cutSmall(g, r.x, r.y + 3, r.width, r.height, INK);
            cutSmall(g, r.x, r.y, r.width, r.height, INK);
            cutSmall(g, r.x + 2, r.y + 2, r.width - 4, r.height - 4, selected ? LIGHT : EDGE);
            cutSmall(g, r.x + 3, r.y + 3, r.width - 6, r.height - 6, selected ? GOLD : PANEL);
            fill(g, r.x + 6, r.y + r.height - 6, r.width - 12, 3, selected ? BEVEL : INK);

            String num = String.valueOf(i + 1);
            if (selected) {
                cutSmall(g, r.x + 11, r.y + 6, 22, 20, INK);
                int nw = UIFont.stringWidth(g, num, Font.BOLD, 12);
                text(g, num, r.x + 11 + (22 - nw) / 2, r.y + 20, 12, true, GOLD);
            } else {
                keycap(g, r.x + 11, r.y + 6, 22, 20, num);
            }
            String label = choices.get(i).label();
            int fontSize = 13;
            int maxTextW = r.width - 74;
            while (fontSize > 10 && UIFont.stringWidth(g, label, selected ? Font.BOLD : Font.PLAIN, fontSize) > maxTextW) {
                fontSize--;
            }
            text(g, label, r.x + 42, r.y + 21, fontSize, selected, selected ? INK : TEXT);
            if (selected) {
                text(g, "▶", r.x + r.width - 24, r.y + 21, 13, true, INK);
            }
        }
    }

    static void drawSpeakerVisuals(
            Graphics2D source,
            GamePanel gp,
            StoryBeat beat,
            int rightX,
            int rightY,
            int rightW,
            int rightH,
            int leftCardY,
            int tick,
            int transitionTicks,
            int transitionFrames
    ) {
        if (beat.speakerSide() == StoryBeat.SpeakerSide.RIGHT_HEROINE) {
            drawPortrait(source, gp, beat.portraitAsset(),
                    rightX, rightY, rightW, rightH, tick, transitionTicks, transitionFrames, 1.0f);
            return;
        }

        // Giữ Sanbaka mờ nhẹ ở bên phải khi nhân vật phía trái đang lên tiếng (trừ cảnh bình minh)
        if (beat.sceneKey() != StoryBeat.SceneKey.MORNING_YARD
                && beat.sceneKey() != StoryBeat.SceneKey.TRUE_DAWN) {
            drawPortrait(source, gp, "story/sanbaka_confident",
                    rightX + 12, rightY + 6, rightW, rightH, tick, transitionFrames, transitionFrames, 0.36f);
        }

        boolean isEnemy = beat.speakerSide() == StoryBeat.SpeakerSide.LEFT_ENEMY;
        drawLeftPortraitCard(source, gp, beat, 34, leftCardY, 144, 152, isEnemy, tick);
    }

    private static void drawLeftPortraitCard(
            Graphics2D source,
            GamePanel gp,
            StoryBeat beat,
            int x,
            int y,
            int w,
            int h,
            boolean enemy,
            int tick
    ) {
        Graphics2D g = (Graphics2D) source.create();
        int bob = (int) Math.round(Math.sin(tick * 0.08) * 2.5);
        int drawY = y + bob;

        cut(g, x, drawY + 4, w, h, 0, INK);
        cut(g, x, drawY, w, h, 0, INK);
        cut(g, x, drawY, w, h, 3, enemy ? SHORT : EDGE);
        cut(g, x, drawY, w, h, 5, enemy ? new Color(34, 20, 26) : BG);
        fill(g, x + 9, drawY + 28, w - 18, 1, enemy ? new Color(96, 46, 56) : DIVIDER);
        String portrait = beat.portraitAsset() == null ? "" : beat.portraitAsset();
        String speaker = beat.speakerName() == null ? "" : beat.speakerName().strip();
        String cardLabel;
        if (enemy) {
            if ("CẢNH BÁO HỆ THỐNG".equals(speaker)) {
                cardLabel = "CẢNH BÁO DỊ ĐIỂM";
            } else if ("TIẾNG VỌNG KHE NỨT".equals(speaker)) {
                cardLabel = "TIẾNG VỌNG 23:59";
            } else if ("GẤU BĂNG".equals(speaker)) {
                cardLabel = "GẤU BĂNG";
            } else if ("GIÁO TRÌNH GIẢI TÍCH I".equals(speaker)) {
                cardLabel = "GIẢI TÍCH I";
            } else if (portrait.startsWith("monster/touhou_boss")) {
                cardLabel = "PHÙ THỦY TẦNG SÂU";
            } else if (portrait.startsWith("monster/chronos_boss")) {
                cardLabel = "CHÚA TỂ 23:59";
            } else {
                cardLabel = "DƯ ẢNH 23:59";
            }
        } else if (beat.sceneKey() == StoryBeat.SceneKey.MORNING_YARD) {
            cardLabel = "SÁNG HÔM SAU";
        } else if (beat.sceneKey() == StoryBeat.SceneKey.TRUE_DAWN) {
            cardLabel = "BÌNH MINH MỚI";
        } else if (portrait.startsWith("defense/mecha")) {
            cardLabel = "CHIẾN GIÁP MECHA";
        } else {
            cardLabel = "SINH VIÊN BÁCH KHOA";
        }
        int labelW = UIFont.stringWidth(g, cardLabel, Font.BOLD, 11);
        text(g, cardLabel,
                x + (w - labelW) / 2, drawY + 20, 11, true, enemy ? SHORT : LIGHT);

        int matX = x + 12;
        int matY = drawY + 34;
        int matW = w - 24;
        int matH = h - 46;
        cutSmall(g, matX, matY, matW, matH, INK);
        cutSmall(g, matX + 1, matY + 1, matW - 2, matH - 2, enemy ? new Color(46, 26, 34) : PANEL);

        if ("story/ice_bear".equals(beat.portraitAsset())) {
            int clipX = matX + 2;
            int clipY = matY + 2;
            int clipW = matW - 4;
            int clipH = matH - 4;
            BufferedImage bearPortrait = getIceBearPortrait(
                    gp, clipW, clipH, (x + w / 2 - 24) - clipX, (drawY + h / 2 - 14) - clipY);
            g.drawImage(bearPortrait, clipX, clipY, null);
            g.dispose();
            return;
        }

        BufferedImage img = gp.assets.getImage(beat.portraitAsset());
        int maxW = matW - 12;
        int maxH = matH - 12;
        double scale = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
        int sw = Math.max(1, (int) Math.round(img.getWidth() * scale));
        int sh = Math.max(1, (int) Math.round(img.getHeight() * scale));
        int sx = matX + (matW - sw) / 2;
        int sy = matY + (matH - sh) / 2;

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                img.getWidth() <= 96 ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                        : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, sx, sy, sw, sh, null);
        g.dispose();
    }

    static void drawPortrait(
            Graphics2D source,
            GamePanel gp,
            String asset,
            int baseX,
            int baseY,
            int drawW,
            int drawH,
            int tick,
            int transitionTicks,
            int transitionFrames,
            float targetAlpha
    ) {
        Graphics2D g = (Graphics2D) source.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double progress = Math.min(1.0, transitionTicks / (double) transitionFrames);
        double ease = 1.0 - progress;
        int slideOffset = (int) Math.round(36 * ease * ease);
        int breathBob = (int) Math.round(Math.sin(tick * 0.06) * 2.5);

        int drawX = baseX + slideOffset;
        int drawY = baseY + breathBob;

        if (targetAlpha >= 0.9f) {
            float cx = drawX + drawW / 2f;
            float cy = drawY + drawH / 2f - 8f;
            RadialGradientPaint halo = new RadialGradientPaint(
                    new Point2D.Float(cx, cy),
                    drawW * 0.58f,
                    new float[]{0.0f, 0.55f, 1.0f},
                    new Color[]{new Color(249, 201, 118, 80), new Color(184, 41, 47, 55), new Color(184, 41, 47, 0)}
            );
            g.setPaint(halo);
            int r = Math.round(drawW * 0.58f);
            g.fillOval((int) (cx - r), (int) (cy - r), r * 2, r * 2);
        }

        Composite oldComp = g.getComposite();
        float alpha = (float) (targetAlpha * (progress < 1.0 ? Math.max(0.25, progress) : 1.0));
        if (alpha < 0.99f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }

        BufferedImage portrait = gp.assets.getImage(asset);
        g.drawImage(portrait, drawX, drawY, drawW, drawH, null);
        g.setComposite(oldComp);
        g.dispose();
    }

    static void drawDialogueCard(
            Graphics2D g,
            StoryBeat beat,
            int boxX,
            int boxY,
            int boxW,
            int boxH,
            int revealedChars
    ) {
        cut(g, boxX, boxY + 4, boxW, boxH, 0, INK);
        popupFrame(g, boxX, boxY, boxW, boxH);
        fill(g, boxX + 12, boxY + boxH - 8, boxW - 24, 2, INK);

        boolean enemySpeaker = beat.speakerSide() == StoryBeat.SpeakerSide.LEFT_ENEMY;
        int badgeX = boxX + 18;
        int badgeY = boxY - 22;
        String roleText = beat.speakerRole().isBlank() ? "" : "  ·  " + beat.speakerRole();
        int nameW = UIFont.stringWidth(g, beat.speakerName(), Font.BOLD, 14);
        int roleW = UIFont.stringWidth(g, roleText, Font.PLAIN, 12);
        int badgeW = Math.max(280, nameW + roleW + 40);
        int badgeH = 32;
        Color badgeBorder = enemySpeaker ? SHORT : GOLD;
        Color badgeFill = enemySpeaker ? new Color(46, 24, 32) : PANEL;
        cutSmall(g, badgeX, badgeY + 2, badgeW, badgeH, INK);
        cutSmall(g, badgeX, badgeY, badgeW, badgeH, INK);
        cutSmall(g, badgeX + 2, badgeY + 2, badgeW - 4, badgeH - 4, badgeBorder);
        cutSmall(g, badgeX + 3, badgeY + 3, badgeW - 6, badgeH - 6, badgeFill);
        fill(g, badgeX + 5, badgeY + badgeH - 5, badgeW - 10, 2, INK);
        fill(g, badgeX + 9, badgeY + 8, 3, badgeH - 16, badgeBorder);
        text(g, beat.speakerName(), badgeX + 19, badgeY + 21, 14, true,
                enemySpeaker ? SHORT : LIGHT);
        if (!roleText.isEmpty()) {
            text(g, roleText, badgeX + 19 + nameW, badgeY + 20, 12, false, MUTED);
        }

        int textX = boxX + TEXT_PAD_X;
        int textY = boxY + 32;
        int maxTextWidth = boxW - TEXT_PAD_X * 2;
        int maxBottomY = boxY + boxH - 46;

        int fontSize = BODY_FONT_SIZE;
        int lineHeight = LINE_HEIGHT;
        int paraGap = PARAGRAPH_GAP;
        FontMetrics fm = g.getFontMetrics(UIFont.plain(fontSize));
        while (fontSize > 12) {
            int fullLines = 0;
            for (String p : beat.lines()) {
                fullLines += Math.max(1, wrapText(p, fm, maxTextWidth).size());
            }
            int lastBaseline = textY + Math.max(0, fullLines - 1) * lineHeight
                    + Math.max(0, beat.lines().size() - 1) * paraGap;
            if (lastBaseline <= maxBottomY) {
                break;
            }
            fontSize--;
            lineHeight = Math.max(17, lineHeight - 2);
            paraGap = Math.max(2, paraGap - 1);
            fm = g.getFontMetrics(UIFont.plain(fontSize));
        }
        g.setFont(UIFont.plain(fontSize));

        int remaining = revealedChars;
        int cursorY = textY;
        for (int pIdx = 0; pIdx < beat.lines().size(); pIdx++) {
            String paragraph = beat.lines().get(pIdx);
            if (remaining <= 0) {
                break;
            }
            String visibleParagraph = remaining >= paragraph.length()
                    ? paragraph
                    : paragraph.substring(0, remaining);
            remaining -= paragraph.length();

            for (String wrapped : wrapText(visibleParagraph, fm, maxTextWidth)) {
                if (cursorY > boxY + boxH - 12) {
                    break;
                }
                g.setColor(TEXT);
                g.drawString(wrapped, textX, cursorY);
                cursorY += lineHeight;
            }
            if (pIdx < beat.lines().size() - 1) {
                cursorY += paraGap;
            }
        }
    }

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
}
