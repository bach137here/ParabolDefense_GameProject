package harness;

import java.util.ArrayList;
import java.util.List;

/**
 * Runner cho các bài kiểm tra kiểu {@code assert}: chạy hết, gom lỗi, rồi báo cáo một lần.
 *
 * <p>Không dùng JUnit vì dự án không khai báo dependency nào (xem docs/adr/ADR-0004), nhưng phần
 * "chạy một bài, ghi lỗi, đi tiếp" thì không nên nằm rải trong từng file {@code *Check}.
 */
public final class TestRun {

    private final List<String> failures = new ArrayList<>();

    /** Một bài kiểm tra; ném ra bất cứ thứ gì khi hỏng. */
    public interface Body {
        void run() throws Exception;
    }

    /** Chạy một bài, ghi lỗi kèm vị trí dòng trong file gọi rồi đi tiếp. */
    public void check(String name, Body body) {
        try {
            body.run();
        } catch (Throwable failure) {
            failures.add(name + where(failure) + " — " + failure);
        }
    }

    /** Ném AssertionError liệt kê mọi bài hỏng; im lặng nếu tất cả đều qua. */
    public void requireAllPassed() {
        if (!failures.isEmpty()) {
            throw new AssertionError(failures.size() + " bài kiểm tra thất bại:\n"
                    + String.join("\n", failures));
        }
    }

    /** Dòng đầu tiên thuộc về code của dự án, để biết ngay assert nào hỏng. */
    private static String where(Throwable failure) {
        for (StackTraceElement frame : failure.getStackTrace()) {
            String type = frame.getClassName();
            if (type.startsWith("java.") || type.startsWith("jdk.") || type.startsWith("harness.")) continue;
            return ":" + frame.getLineNumber();
        }
        return "";
    }
}