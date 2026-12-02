package story;

/** Một lựa chọn tương tác trong đoạn thoại, gắn cờ cốt truyện và phản hồi tiếp theo. */
public record StoryChoice(
        String label,
        String flagKey,
        StoryBeat reaction
) {
}
