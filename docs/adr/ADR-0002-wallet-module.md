# ADR-0002 — Ví tiền và điểm số thuộc module `world.Wallet`, không thuộc `WaveManager`

- **Trạng thái:** đã chấp nhận

> **Tình trạng thực hiện (2026-12-12):** đã xong. `WaveManager` không còn giữ tiền; luật giữ tiền mua Kiếm ở lại `WaveManager.purchase()` vì nó phụ thuộc quái có khiên trên sân.

- **Ngày:** 2026-12-12
- **Liên quan:** ứng viên 3 của báo cáo rà soát kiến trúc

## Bối cảnh

`wave.WaveManager` (777 dòng) đang giữ **13 mối quan tâm**, trong đó ba nhóm không liên quan gì tới
việc sinh quái:

- **Kinh tế:** `coins` (`WaveManager.java:57`), `addCoins` (`:739`), `spendCoins` (`:756`),
  `spendAtArmory` (`:730-737`), `ensureMinimumCoins` (`:750`), và `addBonusScore` (`:746`) — thực chất
  chỉ là alias của `addCoins`.
- **Điểm/tiến độ:** `getTotalCoinsEarned` (`:766`), `getMonstersDefeated` (`:770`), `addBonusScore`.
- **Cờ cốt truyện:** đọc `hasFlag("hold_rift")` (`:322`), `hasFlag("ch2_break_seal")` (`:328`),
  `hasFlag("ch3_overload_mecha")` (`:332`) và so sánh chuỗi `"chapter1"/"chapter2"/"chapter3"`
  (`:308-336`).

Hệ quả là một vòng phụ thuộc ngược: `item.Equipment.java:344` gọi `game.waveManager.spendAtArmory`,
tức gói `item` phụ thuộc vào lịch sinh quái chỉ để trừ tiền. `ui.HUD` đọc số dư qua
`gp.waveManager.getCoins()`.

## Quyết định

Tách một module **`world.Wallet`** giữ mọi con số kinh tế và điểm số:

- Số dư, tổng xu kiếm được, số quái đã hạ.
- Các phép cộng/trừ và kiểm tra đủ tiền.
- Ghi nhận chi tiêu ở Xưởng (chuyển từ `spendAtArmory`).

`WaveManager` chỉ còn: lịch đợt, độ khó, chỗ đặt boss, và việc báo "đã hạ một quái" cho `Wallet`
(báo, không tự giữ số).

## Hệ quả

- **Tốt:** luật kinh tế có một chỗ để sửa; `Wallet` test được **không cần** `GamePanel` (trước đây mọi
  thứ kinh tế đều phải qua panel).
- **Tốt:** cắt vòng phụ thuộc `item → wave`.
- **Tốt:** `HUD` đọc số dư qua interface của `Wallet` (7 tham số truy vấn thay vì một `Manager` 777 dòng).
- **Xấu:** một lần đổi chữ ký ở mọi chỗ gọi `gp.waveManager.getCoins()/addCoins()/spendCoins()`.

## Phương án đã cân nhắc và loại

- **Để kinh tế trong `WaveManager` và chỉ thêm javadoc.** Loại: không sửa được vòng phụ thuộc
  `item → wave`, và mọi bài kiểm tra kinh tế vẫn phải dựng `WaveManager`.
- **Đưa kinh tế vào `Player.equipment`.** Loại: `Equipment` là cấu trúc ô nhanh + cấp vũ khí; nhét số
  dư vào đó làm hỏng hình dạng của nó và buộc `Wallet` phụ thuộc `Player`.
