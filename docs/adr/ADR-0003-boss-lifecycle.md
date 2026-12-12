# ADR-0003 — Một lớp cơ sở `entity.monster.Boss` giữ vòng đời trận boss

- **Trạng thái:** đã chấp nhận

> **Tình trạng thực hiện (2026-12-12):** mục 1, 3, 4 đã xong (`Boss` có `isBoss()`, `canDamageGate()`, `attack()`, `drawBossHud()`; `WaveManager`/`GamePanel` hỏi seam thay vì liệt kê class). Mục 2 (gộp buff cycle / laser sweep / chùm đạn) chưa làm — xem §4 tài liệu kiến trúc.

- **Ngày:** 2026-12-12
- **Liên quan:** ứng viên 2 của báo cáo rà soát kiến trúc

## Bối cảnh

Bốn boss (`TouhouBoss` 1.524 dòng, `ChronosOverlordBoss` 1.603, `IceBearBoss` 602, `BulletHellBoss`
+ `CalculusBookBoss`) đều kế thừa thẳng `Monster` và **không có lớp cơ sở chung**. Sáu cơ chế bị
chép lại:

| Cơ chế | Bản sao |
| --- | --- |
| Vòng buff tự thân | `TouhouBoss.java:385-413` · `ChronosOverlordBoss.java:501-548` |
| Quét tia laser có telegraph | `TouhouBoss.java:851-919` · `ChronosOverlordBoss.java:854-903` |
| HUD boss (~90 dòng/bản) | `TouhouBoss.java:1347-1438` · `ChronosOverlordBoss.java:1521-1602` |
| Chùm đạn tròn | `BulletHellBoss.java:142-173` · `TouhouBoss.java:465-494` · `ChronosOverlordBoss.java:576-607` · `ChronoSkillEffect.java:142-153` |
| `canDamageGate()` giống hệt | `BulletHellBoss.java:57-59` · `TouhouBoss.java:249-251` · `ChronosOverlordBoss.java:308-310` · `ChronoMinionNode.java:88-91` |
| `dropLoot(){dropBossLoot();}` | `BulletHellBoss.java:72-75` · `TouhouBoss.java:264-267` · `ChronosOverlordBoss.java:329-332` · `IceBearBoss.java:59-62` |
| `attack()` giống hệt | `BulletHellBoss.java:62-70` · `TouhouBoss.java:254-262` · `ChronosOverlordBoss.java:313-321` |

Thêm nữa, "thêm một boss mới" kéo theo sửa ở những file không liên quan, qua thang `instanceof`:
`WaveManager.java:637-665`, `GameMusic.java:75-78`, `GamePanel.java:1934,1938`.

## Quyết định

1. Thêm **`entity.monster.Boss`** (abstract, kế thừa `Monster`) giữ *vòng đời* dùng chung:
   trạng thái pha, vòng buff tự thân, khai báo telegraph cho tia laser, HUD boss, trail chuyển động,
   `canDamageGate()`, `attack()` mặc định, và `dropLoot(){dropBossLoot();}`.
2. Boss cụ thể chỉ khai **kỹ năng** và **bảng màu/sprite** của mình, không dựng lại cơ chế.
3. Thay các thang `instanceof` phân loại boss bằng một thuộc tính trên `Boss`
   (ví dụ mức độ nguy hiểm / cờ "boss cuối"), để `WaveManager`, `GameMusic`, `GamePanel` hỏi
   `boss.isBoss()` / mức nguy hiểm chứ không liệt kê class.
4. `ChronoSkillEffect` và `FieldAttack` dùng chung một lớp cơ sở hiệu ứng trường (cùng có vòng đời
   `age` → kích nổ → tắt dần) thay vì chép mô hình cho nhau.

## Hệ quả

- **Tốt:** sửa HUD boss một lần cho mọi boss; xoá được ~90 dòng trùng mỗi cặp.
- **Tốt:** thêm boss = thêm một subtype, không phải sửa `WaveManager`/`GameMusic`/`GamePanel`.
- **Tốt:** vòng đời pha (đổi pha, kích buff, chọn kỹ năng) test được **không cần** cửa sổ, vì
  `Boss` không phụ thuộc Swing.
- **Xấu:** một lần di chuyển code lớn trong ba file boss; phải chạy `game.MechaBossSuiteCheck` và
  `entity.monster.IceBearBossCheck` sau mỗi lần.
- **Rủi ro:** đa hình bị "gom lên trên" có thể làm mất một số khác biệt tinh tế (bảng `[4][2]` vs
  `[5][2]` của trail) — phải tham số hoá chứ không hardcode lại.

## Phương án đã cân nhắc và loại

- **Giữ nguyên, chỉ gom hằng số vào một `BossConst`.** Loại: đó là module *shallow* — interface bằng
  đúng số hằng, không che hành vi, phép thử xoá thất bại.
- **Dùng composition (một `BossRuntime` được các boss uỷ nhiệm).** Cân nhắc nghiêm túc; loại vì mỗi
  boss vẫn phải tự gọi đúng thứ tự các bước, tức interface không nhỏ đi. Template method trên lớp cơ
  sở cho leverage tốt hơn ở đây.
