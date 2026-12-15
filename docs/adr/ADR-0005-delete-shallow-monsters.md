# ADR-0005 — Xoá hai lớp con `Monster` chỉ để khai bảng rơi

- **Trạng thái:** đã thực hiện
- **Ngày:** 2026-12-12
- **Liên quan:** ứng viên 7 của báo cáo rà soát kiến trúc; `GLOSSARY.md` §2 (phép thử xoá)

## Bối cảnh

`StandardMonster` (27 dòng) và `DeadlineGhost` (20 dòng) không thêm hành vi nào ngoài một dòng
`dropLoot()`. Toàn bộ thông số của chúng (máu, tốc độ, sprite, thưởng xu) đã nằm trong `MonsterType`.
Áp **phép thử xoá**: bỏ hai lớp này thì độ phức tạp không biến mất, nó chỉ **chuyển chỗ** sang
`MonsterType` — dấu hiệu của module *shallow*, không phải module đang gánh việc.

## Quyết định

1. Thêm `MonsterType.lootTable()`: nhóm `Role.SIEGE` rơi bảng `POINT_F`, còn lại rơi `GHOST`.
2. `Monster.dropLoot()` mặc định dùng bảng của `type`, nên `Monster` trở thành lớp **cụ thể** dùng được
   trực tiếp (`new Monster(gp, MonsterType.GIAI_TICH_1, x, y)`).
3. Xoá `StandardMonster` và `DeadlineGhost`; constructor `Monster(GamePanel, MonsterType, int, int)`
   chuyển từ `protected` sang `public`.
4. Quái có hành vi thật vẫn là lớp con: `PointFMonster`, `Specialist`, `ChronoMinionNode`, và các boss.

## Hệ quả

- **Tốt:** thêm một loại quái thường = thêm một hằng `MonsterType`, không thêm file.
- **Tốt:** bảng rơi có một chỗ khai (`MonsterType`), không rải ở bốn `dropLoot()` một dòng.
- **Xấu:** `Monster` giờ vừa là lớp cơ sở vừa là lớp dùng được — ranh giới "trừu tượng" mờ hơn một
  chút. Đổi lại, đa hình vẫn còn ở nơi thật sự khác biệt (kỹ năng, khiên, bay), đúng chỗ cần.
- **Kiểm chứng:** `game.CombatCheck`, `game.MechaBossSuiteCheck`, `entity.monster.IceBearBossCheck`
  vẫn PASS sau khi xoá.

## Phương án đã cân nhắc và loại

- **Giữ hai lớp để "có nhiều ví dụ kế thừa" cho bài nộp OOP.** Loại: kế thừa rỗng không dạy được gì
  về đa hình; các lớp con có hành vi thật (`Boss`, `Specialist`, `PointFMonster`, 8 công trình) vẫn
  đủ để trình bày. Ghi lại ở đây để lần rà soát sau không đề xuất thêm lớp vỏ.