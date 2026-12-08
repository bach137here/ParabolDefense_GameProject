package ui;

import entity.monster.IceBearBoss;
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

    private static final int DIALOGUE_X = 24;
    private static final int DIALOGUE_Y = 392;
    private static final int DIALOGUE_W = 976;
    private static final int DIALOGUE_H = 152;
    private static final Rectangle CONTINUE_BUTTON = new Rectangle(822, 502, 162, 30);
    private static final int CHARS_PER_TICK = 2;
    private static final int TRANSITION_FRAMES = 10;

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
        return getChoiceRect(index, beat.choices().size(), DIALOGUE_Y);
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

            for (int i = 0; i < count; i++) {
                if (getChoiceRect(i, count, DIALOGUE_Y).contains(mx, my)) {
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

        fill(g, 0, 0, gp.screenWidth, gp.screenHeight, new Color(10, 14, 18, 125));

        drawSpeakerVisuals(g, gp, beat, 690, 114, 292, 324, DIALOGUE_Y - 178, tick, transitionTicks, TRANSITION_FRAMES);

        if (hasActiveChoices()) {
            drawChoices(g, beat.choices(), selectedChoice, DIALOGUE_Y);
        }

        drawDialogueCard(g, beat, DIALOGUE_X, DIALOGUE_Y, DIALOGUE_W, DIALOGUE_H, revealedChars);

        String stageTag = beat.badge() + " · " + beat.title() + " (" + (beatIndex + 1) + "/" + queue.size() + ")";
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        int tagW = g.getFontMetrics().stringWidth(stageTag) + 24;
        int tagX = DIALOGUE_X + DIALOGUE_W - tagW - 14;
        int tagY = DIALOGUE_Y - 22;
        fill(g, tagX, tagY, tagW, 28, new Color(22, 31, 34, 235));
        g.setColor(HUST_CRIMSON);
        g.drawRect(tagX, tagY, tagW, 28);
        text(g, stageTag, tagX + 12, tagY + 19, 12, true, GOLD);

        String hint = hasActiveChoices()
                ? "↑/↓ hoặc 1-2: Chọn đáp án   ·   ENTER / Click: Xác nhận"
                : "ENTER / SPACE / Click: Tiếp tục   ·   ESC: Vào trận ngay";
        text(g, hint, DIALOGUE_X + 20, DIALOGUE_Y + DIALOGUE_H - 16, 12, false, MUTED);

        boolean ready = isTextFullyRevealed();
        boolean lastBeat = beatIndex == queue.size() - 1 && !hasActiveChoices();
        String btnLabel = hasActiveChoices()
                ? "Chọn đáp án ▲"
                : (!ready ? "Hiện hết ▶" : (lastBeat ? "Bắt đầu màn ▶" : "Tiếp tục ▶"));

        fill(g, CONTINUE_BUTTON.x, CONTINUE_BUTTON.y, CONTINUE_BUTTON.width, CONTINUE_BUTTON.height,
                ready && !hasActiveChoices() ? HUST_CRIMSON : SURFACE);
        g.setColor(ready ? GOLD : LINE);
        g.drawRect(CONTINUE_BUTTON.x, CONTINUE_BUTTON.y, CONTINUE_BUTTON.width, CONTINUE_BUTTON.height);
        text(g, btnLabel, CONTINUE_BUTTON.x + 22, CONTINUE_BUTTON.y + 20, 13, true, ready ? GOLD : TEXT);

        g.dispose();
    }

    static int totalChars(StoryBeat beat) {
        int total = 0;
        for (String line : beat.lines()) {
            total += line.length();
        }
        return total;
    }

    static Rectangle getChoiceRect(int index, int count, int dialogueTopY) {
        int w = 606;
        int h = 34;
        int gap = 8;
        int bottomY = dialogueTopY - 34;
        int y = bottomY - (count - 1 - index) * (h + gap) - h;
        return new Rectangle(42, y, w, h);
    }

    static void drawChoices(Graphics2D g, List<StoryChoice> choices, int selectedIndex, int dialogueTopY) {
        int count = choices.size();
        for (int i = 0; i < count; i++) {
            Rectangle r = getChoiceRect(i, count, dialogueTopY);
            boolean selected = i == selectedIndex;
            if (selected) {
                glow(g, r.x, r.y, r.width, r.height);
            }
            fill(g, r.x, r.y, r.width, r.height,
                    selected ? new Color(56, 32, 36, 244) : new Color(24, 34, 38, 236));
            g.setColor(selected ? GOLD : LINE);
            g.drawRect(r.x, r.y, r.width, r.height);
            if (selected) {
                fill(g, r.x + 1, r.y + 1, 4, r.height - 2, HUST_CRIMSON);
            }

            fill(g, r.x + 12, r.y + 7, 22, 20, selected ? GOLD : SURFACE);
            text(g, String.valueOf(i + 1), r.x + 19, r.y + 22, 12, true, selected ? PANEL : TEXT);
            text(g, choices.get(i).label(), r.x + 44, r.y + 22, 13, selected, selected ? GOLD : TEXT);
            if (selected) {
                text(g, "▶", r.x + r.width - 24, r.y + 22, 13, true, GOLD);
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

        fill(g, x + 4, drawY + 4, w, h, new Color(0, 0, 0, 140));
        fill(g, x, drawY, w, h, enemy ? new Color(34, 18, 26, 240) : new Color(24, 34, 38, 240));
        g.setColor(enemy ? HUST_CRIMSON : GOLD);
        g.drawRect(x, drawY, w, h);
        fill(g, x + 1, drawY + 1, w - 2, 24, enemy ? HUST_CRIMSON_DARK : new Color(44, 58, 60));
        String portrait = beat.portraitAsset() == null ? "" : beat.portraitAsset();
        String cardLabel;
        if (enemy) {
            if (portrait.startsWith("monster/touhou")) {
                cardLabel = "PHÙ THỦY TẦNG SÂU";
            } else if (portrait.startsWith("monster/chronos")) {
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
        text(g, cardLabel,
                x + 12, drawY + 17, 11, true, enemy ? GOLD : TEXT);

        if ("story/ice_bear".equals(beat.portraitAsset())) {
            Graphics2D bearG = (Graphics2D) g.create();
            bearG.setClip(x + 2, drawY + 26, w - 4, h - 28);
            bearG.translate(x + w / 2 - 24, drawY + h / 2 - 14);
            new IceBearBoss(gp, 0, 0).draw(bearG);
            bearG.dispose();
            g.dispose();
            return;
        }

        BufferedImage img = gp.assets.getImage(beat.portraitAsset());
        int maxW = w - 24;
        int maxH = h - 38;
        double scale = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
        int sw = Math.max(1, (int) Math.round(img.getWidth() * scale));
        int sh = Math.max(1, (int) Math.round(img.getHeight() * scale));
        int sx = x + (w - sw) / 2;
        int sy = drawY + 28 + (maxH - sh) / 2;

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
        fill(g, boxX + 4, boxY + 5, boxW, boxH, new Color(0, 0, 0, 145));
        fill(g, boxX, boxY, boxW, boxH, LINE);
        fill(g, boxX + 1, boxY + 1, boxW - 2, boxH - 2, new Color(22, 31, 34, 244));
        fill(g, boxX + 1, boxY + 1, boxW - 2, 4, HUST_CRIMSON);

        boolean enemySpeaker = beat.speakerSide() == StoryBeat.SpeakerSide.LEFT_ENEMY;
        int badgeX = boxX + 18;
        int badgeY = boxY - 22;
        String roleText = beat.speakerRole().isBlank() ? "" : "  ·  " + beat.speakerRole();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        int nameW = g.getFontMetrics().stringWidth(beat.speakerName());
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        int roleW = g.getFontMetrics().stringWidth(roleText);
        int badgeW = Math.max(300, nameW + roleW + 32);
        int badgeH = 32;
        fill(g, badgeX, badgeY, badgeW, badgeH, enemySpeaker ? new Color(72, 20, 38) : HUST_CRIMSON_DARK);
        g.setColor(enemySpeaker ? new Color(220, 120, 235) : GOLD);
        g.drawRect(badgeX, badgeY, badgeW, badgeH);
        text(g, beat.speakerName(), badgeX + 14, badgeY + 21, 14, true,
                enemySpeaker ? new Color(255, 196, 230) : GOLD);
        if (!roleText.isEmpty()) {
            text(g, roleText, badgeX + 14 + nameW, badgeY + 20, 12, false, TEXT);
        }

        Font bodyFont = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
        g.setFont(bodyFont);
        FontMetrics fm = g.getFontMetrics();

        int textX = boxX + 20;
        int textY = boxY + 32;
        int maxTextWidth = boxW - 44;
        int lineHeight = 22;

        int remaining = revealedChars;
        int cursorY = textY;
        for (String paragraph : beat.lines()) {
            if (remaining <= 0) {
                break;
            }
            String visibleParagraph = remaining >= paragraph.length()
                    ? paragraph
                    : paragraph.substring(0, remaining);
            remaining -= paragraph.length();

            for (String wrapped : wrapText(visibleParagraph, fm, maxTextWidth)) {
                if (cursorY > boxY + boxH - 46) {
                    break;
                }
                g.setColor(TEXT);
                g.drawString(wrapped, textX, cursorY);
                cursorY += lineHeight;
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
