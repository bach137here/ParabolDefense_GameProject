# ADR-0001 — Rút trạng thái thế giới ra khỏi `GamePanel` thành module `world.World`

- **Trạng thái:** đã chấp nhận

> **Tình trạng thực hiện (2026-12-12):** phần 2 (`view.Viewport`) và phần 1 (`world.World` giữ công trình/bom/đạn + vòng cập nhật + thứ tự vẽ) đã xong. Phần `player`/`assets` vẫn nằm ở `GamePanel` — xem `docs/ARCHITECTURE.md` §4.

- **Ngày:** 2026-12-12
- **Liên quan:** GLOSSARY.md §2 (`module`, `seam`, `depth`), ứng viên 1 và 3 của báo cáo rà soát kiến trúc

## Bối cảnh

`game.GamePanel` (1.975 dòng) giữ 23 field `public`, gồm cả ba danh sách thực thể (`defenses`,
`bombs`, `projectiles`) và mọi subsystem. Thống kê trên commit `d6191a6`: **1.376 lượt truy cập trực
tiếp** vào **56 thành viên** public của `GamePanel` từ **59/99 file**; `GamePanel` là file bị sửa
nhiều nhất repo (64 lần) và chứa `update()` dài 295 dòng. Toàn repo chỉ có **một** `interface`
(`entity.Damageable`), nên không có seam nào để test một luật riêng lẻ: muốn kiểm tra va chạm phải
dựng cả `GamePanel` với 20 collaborator cụ thể.

Phép thử xoá: nếu bỏ một class như `CollisionChecker` thì độ phức tạp *mọc lại* ở mọi caller
(`Entity.java:183-244`, `Monster.java:158-162`) → giữ. Vấn đề không phải "quá nhiều class", mà là
*không class nào có interface riêng* — ai cũng đi qua hub.

## Quyết định

1. Thêm package `world/` với module `world.World`: giữ danh sách thực thể sống (quái, công trình,
   bom, đạn), hàng chờ sinh/huỷ, và các **truy vấn trên thực thể** (quái trong bán kính, công trình
   gần nhất, kiểm tra va chạm).
2. Thêm module `view.Viewport` giữ hình học màn hình (kích thước logic, cỡ ô, chuyển đổi
   toạ độ click ↔ toạ độ logic) — trước đây nằm rải trong `GamePanel` và bị chép lại ở
   `MouseHandler.updateLogicalPosition`.
3. `GamePanel` từ nay là **adapter mỏng**: vòng lặp, định tuyến input, chuyển trạng thái màn hình.
   Các field public thuộc về thế giới được **xoá**, không giữ lại dưới dạng alias.
4. Thực hiện theo từng bước nhỏ, mỗi bước phải compile và chạy hết bộ kiểm tra hiện có.

## Hệ quả

- **Tốt:** luật va chạm và truy vấn thực thể có một chỗ để sửa (locality) và một interface để test;
  đổi cách lưu thực thể không kéo theo hàng trăm call site.
- **Tốt:** `MouseHandler` không còn phải chép công thức biến đổi của `paintComponent`.
- **Xấu:** trong giai đoạn chuyển tiếp, code có thể vừa đọc qua `World` vừa đọc field cũ; phải chọn
  dứt điểm từng nhóm call site, không để lửng lơ.
- **Rủi ro:** đây là thay đổi chạm nhiều file nhất trong bốn ADR; mọi bước phải có kiểm chứng
  (compile + `game.CombatCheck` + `game.MechaBossSuiteCheck`).

## Phương án đã cân nhắc và loại

- **Giữ `GamePanel` nhưng thêm getter/setter cho từng field.** Loại: đó là module *shallow* — interface
  phình ra bằng đúng số field, không che được gì, phép thử xoá thất bại.
- **Tách `GamePanel` thành nhiều class theo màn hình ngay lập tức.** Loại: không kiểm chứng được trong
  một bước, và trộn hai thay đổi (dời trạng thái + tách màn hình) làm lỗi khó quy trách nhiệm.
- **Đưa `player`, `assets` vào `World` luôn.** Hoãn: hai field này bị đọc nhiều nhất (203 và 167 lượt)
  nhưng phần lớn là đọc-chỉ để vẽ; chúng có seam riêng hợp lý hơn (`Viewport` cho hình học, `Player`
  cho trạng thái người chơi). Xem ADR-0004 về phần còn lại.
