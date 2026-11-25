# Ice Bear

Điểm khởi đầu là 99999. Mỗi quái xuất hiện cùng một Ice Bear từ wave 1. Wave 5 và 10 có thêm một Ice Bear sau lượt sinh quái cuối.
Nhân vật được vẽ trực tiếp bằng Java2D, không cần tải thêm ảnh hoặc thư viện.

- 90 HP; ưu tiên người chơi trong sân khi ở gần, nếu không sẽ tiến về cổng.
- Rìu: lấy đà 30 tick rồi vung, gây 3 sát thương ở tick thứ 8 của cú vung. Có thể né bằng cách ra khỏi tầm đánh.
- Cầu tuyết: cuộn người 36 tick, hiện đường báo hướng rồi lao tối đa 60 tick với tốc độ 5. Khóa hướng khi lấy đà, dừng khi gặp tường hoặc cổng.
- Mỗi lần lăn chỉ đánh người chơi một lần (2 sát thương); va vào cổng gây 4 sát thương.
- Chớp mắt, nhịp thở, chân bước so le, lấy đà, vệt rìu, cuộn tuyết xoay và bụi tuyết đều chạy theo tick của game. Pause dừng animation cùng gameplay.
- Khi bị hạ, rơi vật phẩm theo bảng loot boss hiện có.

Ice Bear chọn phép theo khoảng cách và giơ rìu báo trước 42 tick. Vị trí đã đánh dấu giữ nguyên khi người chơi di chuyển.

- **Chấn băng** ở cự ly dưới 85 pixel. Vành băng lan từ chân gấu ra ngoài, gây 3 sát thương khi chạm. Di chuyển ra ngoài vòng báo trước khi sóng tới.
- **Nứt băng** ở cự ly 85 đến dưới 200 pixel. Sáu gai trồi lần lượt dọc đường ngắm. Bước ngang ra khỏi dãy vòng để né 3 sát thương.
- **Mưa băng** ở cự ly 200 đến 320 pixel. Ba khối băng rơi lần lượt tại dấu giữa và hai bên, gây 4 sát thương. Chạy ra khỏi các dấu trên sân.

Mỗi lần thi triển chỉ gây sát thương một lần cho người chơi. Khi còn tối đa nửa máu, thời gian hồi phép sau đòn giảm từ 180 xuống 110 tick.

## Chạy game

Trong thư mục `Game`:

```powershell
mvn compile exec:java
```

## Kiểm tra tự động trên desktop

Không dùng thiết bị Android hay ARTEMIS vì đây là game Java Swing desktop.
Chạy các lệnh sau trong thư mục `Game` (Java 21+, Maven):

```powershell
mvn -q test-compile
java -ea '-Djava.awt.headless=true' -cp 'target/classes;target/test-classes' entity.monster.IceBearBossCheck
```

Đây là chương trình kiểm tra bằng Java assertions, cần chạy lệnh `java` trên sau khi biên dịch; `mvn test` không tự chạy chương trình này.
Kiểm tra đòn rìu, chiêu lăn, ba phép băng và khả năng né, an toàn trong xưởng, va chạm, loot, số Ice Bear ở cả 10 wave và cập nhật/vẽ đồng thời.

Ảnh các tư thế được tạo từ các frame cập nhật thực ở `Game/target/ice-bear-preview.png`.
