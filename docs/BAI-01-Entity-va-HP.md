# Bài 1 — Nâng cấp `Entity`: kế thừa, HP và hitbox

> Đây là bài đầu tiên trên đường tới **hệ thống quái vật + vũ khí**.
> Code khung đã được đặt sẵn, bạn chỉ cần tìm các comment `// TODO 1.x` và điền vào.

---

## 0. Nhịp học (đọc 1 lần rồi nhớ luôn)

1. Đọc mục 2 (khái niệm) — khoảng 10 phút, **đọc trước khi gõ**.
2. Mở đúng 4 file ở mục 4, làm lần lượt từng TODO theo số thứ tự (1.1 → 1.9).
3. Sau khi xong **hết** TODO: chạy game, đối chiếu mục 1 (DoD) và mục 7 (test phá game).
4. Trả lời 6 câu hỏi ở mục 6 rồi gửi lại cho mình → mình review code + chữa lỗi → sang Bài 2.

**Quy tắc quan trọng**: sau khi mình soạn khung xong, **game sẽ đứng hình** (nhân vật không đi được) cho tới khi bạn làm xong TODO 1.1 và 1.6. Đó là chủ ý, không phải lỗi — vì mình đã *dời* phần di chuyển từ `Player` sang `Entity`. Đừng hoảng 🙂

---

## 1. Mục tiêu & Definition of Done (DoD)

Làm xong bài này, chạy `mvn clean compile exec:java` bạn phải **thấy được**:

- [ ] Nhân vật vẫn đi lại được bằng WASD **và animation vẫn đổi 2 frame như cũ** (đây là điều kiện bắt buộc — refactor phải *giữ nguyên hành vi cũ*).
- [ ] Nhân vật **đứng im thì không "chạy tại chỗ"** (animation dừng).
- [ ] Có **hình chữ nhật đỏ mờ** bao quanh phần chân nhân vật = hitbox.
- [ ] Góc trên trái hiển thị `HP: 10/10`.
- [ ] Bấm `H` → HP giảm 1 (`HP: 9/10`), **giữ** `H` → HP **chỉ giảm 1 lần** cho tới khi nhả ra và bấm lại.
- [ ] Console in ra dòng kiểu `Player HP: 9` mỗi lần bấm `H`.

> Chưa cần quái, chưa cần vũ khí. Bài 1 chỉ là **nâng cấp bộ xương `Entity`** để Bài 4 (quái) và Bài 6 (vũ khí) cắm vào là chạy.

---

## 2. Khái niệm cần nắm (đọc trước khi gõ)

### 2.1. Kế thừa — `extends`

`Player extends Entity` nghĩa là: **Player có sẵn mọi thứ `public` của Entity** (x, y, speed, hp, solidArea...) mà không cần khai báo lại. Trước Bài 1, `Entity` gần như rỗng nên `Player` phải tự khai báo hết. Câu hỏi tư duy: *sau Bài 4, `Monster` cũng `extends Entity` — 2 lớp này chung nhau cái gì, khác nhau cái gì?*

Chung: toạ độ, tốc độ, sprite, HP, hitbox, cách dịch chuyển, cách nhận sát thương.
Khác: **cách quyết định hành động** (Player đọc bàn phím, Monster chạy AI) và **bộ ảnh** (player vs slime vs skeleton).

→ Chung thì để ở `Entity`, khác thì để ở lớp con. Đó chính là mục đích của kế thừa.

### 2.2. Hook method (Template Method) — `setAction()`

`Entity.update()` đã được viết sẵn theo đúng 3 bước cố định:

```java
public void update(){
    setAction();               // 1. quyết định hướng đi / hành động  <-- phần THAY ĐỔI theo lớp con
    if(collisionOn == false){
        move();                // 2. dịch chuyển                        <-- phần GIỐNG NHAU
    }
    animate();                 // 3. đổi hình để tạo animation          <-- phần GIỐNG NHAU
}
```

- `move()` và `animate()`: viết **một lần** ở `Entity`, mọi lớp con dùng chung.
- `setAction()`: lớp cha để **rỗng**, lớp con `@Override` để nhét hành vi riêng vào.

Vì sao thiết kế này tốt? Vì sau này bạn thêm 10 loại quái, mỗi con chỉ cần viết `setAction()` (~10 dòng AI), không cần viết lại phần dịch chuyển/animation nữa. Đây cũng là pattern **Template Method** — một trong những pattern hay gặp nhất khi làm game.

### 2.3. Hitbox: toạ độ **tuyệt đối** vs **tương đối**

- `x, y` của entity là **toạ độ tuyệt đối** trên màn hình (góc trên-trái của sprite).
- `solidArea` là hình chữ nhật **tương đối** so với `(x, y)`: `new Rectangle(8, 16, 32, 32)` nghĩa là "cách trái 8px, cách trên 16px, rộng 32, cao 32".

Muốn biết hitbox nằm ở đâu trên màn hình, phải **cộng** vào:

```java
x + solidArea.x          // toạ độ tuyệt đối của mép trái hitbox
y + solidArea.y          // toạ độ tuyệt đối của mép trên hitbox
```

Vì sao không cho hitbox = cả sprite 48×48? Vì sprite 48×48 **không phải là khối đặc**: phần đầu/tay của nhân vật chìa ra ngoài thân, nếu lấy cả 48×48 thì nhân vật sẽ "bị chặn từ xa" khi đứng cạnh tường. Cho hitbox nhỏ, đặt ở **phần chân** thì cảm giác va chạm mới tự nhiên (giống các game 2D top-down khác: Stardew Valley, Zelda...).

> **Chú ý**: 48 = `tileSize` = 16 × 3. Nếu sau này đổi `scale` trong `GamePanel`, `solidArea` cũng phải đổi theo cho tương xứng. Đây là "nợ kỹ thuật" nhỏ, sẽ xử lý ở bài sau nếu cần.

### 2.4. `solidAreaDefaultX` / `solidAreaDefaultY` — để làm gì?

Ở Bài 2, `CollisionChecker` sẽ **tạm dịch** `solidArea` tới vị trí sắp đi tới để kiểm tra, rồi phải **trả nó về gốc cũ**. Nếu không lưu gốc (default) thì mỗi frame hitbox lại lệch đi một ít → nhân vật sẽ "trôi" khỏi vùng va chạm đúng. Nên mình đã tạo sẵn 2 field này từ Bài 1.

### 2.5. `collisionOn` — cờ báo bị chặn

`Entity.update()` đã viết sẵn `if(collisionOn == false){ move(); }`. Nghĩa là: **ai đó** (chính là `CollisionChecker` ở Bài 2) bật cờ này lên khi phía trước có tường. Bài 1 chưa có ai bật, nên mặc định `false` → nhân vật đi bình thường. Viết sẵn thế này để Bài 2 chỉ cần thêm 1 class, không phải sửa lại `Entity`.

### 2.6. Phím "nhấn 1 lần" (one-shot) vs phím giữ

- `upPressed...` là phím **giữ**: bạn giữ `W` thì mỗi frame nó vẫn `true` → nhân vật đi liên tục. Đúng.
- `debugDamagePressed` là phím **nhấn 1 lần**: nếu không reset về `false`, giữ `H` sẽ trừ HP mỗi frame (60 HP/giây!) → nhân vật chết trong 1/6 giây. Vì vậy phải reset **ở cuối mỗi frame** (`GamePanel.update()` → TODO 1.8).

Cách làm này gọi là **edge trigger** (kích hoạt theo *sườn* nhấn), và đó cũng là cách bạn sẽ làm cho phím `SPACE` đánh ở Bài 6 (không ai muốn "giữ SPACE = chém 60 nhát/giây").

### 2.7. Quy ước đặt tên (mình đã sửa giúp 1 chỗ)

Code cũ có `int ANIMATION_RATE = 10;` trong `Player`. Theo quy ước Java:

- Hằng số thật sự (`static final`, dùng chung, không đổi) → viết `ALL_CAPS`: `MAX_FPS`.
- Field của object (mỗi entity có giá trị riêng, có thể đổi) → viết `camelCase`: `animationRate`.

Vì mình muốn sau này mỗi con quái có nhịp animation khác nhau, nên `animationRate` được đưa lên `Entity` dưới dạng field `camelCase`. Bạn sẽ thấy mình dùng tên này trong TODO 1.2.

---


## 3. Luồng chạy sau Bài 1 (mỗi frame, 60 lần/giây)

```
GamePanel.run()            [thread game, 60 FPS]
   └─ update()
        ├─ player.update()                    <-- Player.java
        │     ├─ if(keyH.debugDamagePressed) takeDamage(1)   <-- BẠN VIẾT (TODO 1.7)
        │     └─ super.update()               <-- Entity.java
        │           ├─ setAction()            <-- ĐA HÌNH: tự gọi Player.setAction() (TODO 1.6)
        │           │                              đọc WASD -> direction, moving
        │           ├─ if(!collisionOn) move()      <-- BẠN VIẾT (TODO 1.1): dịch chuyển x/y
        │           └─ animate()              <-- BẠN VIẾT (TODO 1.2): đổi spriteNum 1<->2
        └─ keyH.resetOneShotKeys()            <-- BẠN VIẾT (TODO 1.8)

GamePanel.paintComponent() [thread vẽ]
   ├─ tileM.draw(g2)
   ├─ player.paintComponent(g2)
   └─ if(debugMode)  player.drawDebugHitbox(g2) + "HP: x/y"   <-- BẠN VIẾT (TODO 1.9)
```

Nhìn sơ đồ này để thấy **tác dụng thật của kế thừa**: `Player` chỉ còn 3 dòng việc riêng, còn lại là dùng chung. Ở Bài 4, `Monster` sẽ có sơ đồ y hệt nhưng `setAction()` thay bằng AI.

---

## 4. Danh sách TODO — làm theo đúng thứ tự này

### Đã được mình viết sẵn (đừng sửa, chỉ đọc để hiểu)

| File | Mình đã thêm |
|---|---|
| `entity/Entity.java` | import `Color/Graphics2D/Rectangle`; khối field HP + hitbox; `setAction()`; `update()` khung 3 bước |
| `entity/Player.java` | bỏ `int ANIMATION_RATE = 10` (đã chuyển lên `Entity.animationRate`); tách sẵn chỗ cho `setAction()` |
| `game/KeyHandler.java` | field `debugDamagePressed`; phím `H` trong `keyPressed()`; hàm `resetOneShotKeys()` |
| `game/GamePanel.java` | field `debugMode = true` |

### Việc của bạn (9 TODO)

| # | File | Hàm | Nhiệm vụ | Gợi ý cốt lõi |
|---|---|---|---|---|
| **1.1** | `Entity.java` | `move()` | Dịch chuyển theo `direction` + `speed` | `switch(direction){ case "up": y -= speed; ... }` — copy từ code cũ trong `Player.update()` (giờ đã bị xoá, xem bằng `git show HEAD:Game/src/main/java/entity/Player.java`) |
| **1.2** | `Entity.java` | `animate()` | `spriteCounter++`, quá `animationRate` thì đổi `spriteNum` 1↔2 và reset counter | Chỉ animate khi `moving == true`, nếu không nhân vật "chạy tại chỗ" lúc đứng im |
| **1.3** | `Entity.java` | `takeDamage(int amount)` | Trừ HP, xử lý chết, in console | `if(invincibleCounter > 0 \|\| !alive) return;` → `hp -= amount;` → `if(hp <= 0){ hp = 0; alive = false; }` |
| **1.4** | `Entity.java` | `drawDebugHitbox(g2)` | Vẽ hitbox đỏ mờ | `g2.setColor(new Color(255,0,0,128)); g2.fillRect(x + solidArea.x, y + solidArea.y, solidArea.width, solidArea.height);` |
| **1.5** | `Player.java` | `setDefaultValue()` | Khởi tạo chỉ số chiến đấu | `maxHp = 10; hp = maxHp; attackPower = 1; alive = true;` |
| **1.6** | `Player.java` | `setAction()` | Đọc WASD → `direction`, và set `moving` | Chuyển 4 khối `if(keyH.xxPressed){ direction = "..."; }` từ `update()` cũ sang, **bỏ** các dòng `x += speed` |
| **1.7** | `Player.java` | `update()` | Thêm test HP bằng phím `H` | `if(keyH.debugDamagePressed){ takeDamage(1); }` đặt **trước** `super.update()`. Không gọi `setAction()` ở đây — `Entity.update()` đã gọi giúp (đa hình) |
| **1.8** | `GamePanel.java` | `update()` | Reset phím one-shot | `keyH.resetOneShotKeys();` ở cuối hàm |
| **1.9** | `GamePanel.java` | `paintComponent()` | Vẽ hitbox + `HP: x/y` khi `debugMode` | `player.drawDebugHitbox(g2);` rồi `g2.setColor(Color.white); g2.setFont(g2.getFont().deriveFont(20f)); g2.drawString("HP: " + player.hp + "/" + player.maxHp, 10, 25);` |

> **Mẹo tự kiểm tra sau mỗi TODO**: compile bằng `mvn -q compile`. Nếu lỗi đỏ ở dòng nào thì đọc lỗi từ dưới lên — dòng cuối cùng trong stack trace thường là chỗ *bạn* viết sai, còn mấy dòng trên là đường đi của lỗi.

---


## 5. Cách chạy & kiểm tra

Trong VS Code, mở terminal tại thư mục `Game/` (chỗ có `pom.xml`).

**Quan trọng**: máy bạn đã cài Maven 3.9.16 nhưng **chưa thêm vào PATH**, nên `mvn ...` sẽ báo "not recognized". Dùng 2 cách sau:

```powershell
# Cách A - gọi bằng đường dẫn đầy đủ (dùng ngay, khỏi cài gì)
cd "C:\Users\Bach Phan\Desktop\Project OOP\ProjectOOP_\Game"
& 'C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd' clean compile
& 'C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd' exec:java

# Cách B - thêm Maven vào PATH vĩnh viễn (làm 1 lần, sau đó gõ `mvn` là chạy)
[Environment]::SetEnvironmentVariable("Path", $env:Path + ";C:\Program Files\apache-maven-3.9.16\bin", "User")
# rồi ĐÓNG terminal và mở lại
```

Khi đang code thì chỉ cần `mvn -q compile` (nhanh, chỉ kiểm tra biên dịch). Chỉ `exec:java` khi muốn mở cửa sổ game — **nhớ tắt cửa sổ game trước khi chạy lại**, vì cửa sổ cũ sẽ chiếm luồng terminal.

Để kiểm tra kết quả, mở **Problems panel** trong VS Code (`Ctrl+Shift+M`) — mình đã cố tình để TODO nên bạn sẽ thấy vài warning "unused", đó là bình thường, không phải lỗi.

---

## 6. Câu hỏi tự kiểm tra (trả lời rồi gửi mình)

1. Trong `Player`, tại sao `setAction()` **không được** chứa dòng `y -= speed` nữa? Nếu vẫn để thì nhân vật có bug gì?
2. Nếu bỏ `if(moving)` trong `animate()`, chuyện gì xảy ra khi bạn nhấn `A` rồi nhả ra nhưng vẫn giữ nguyên hướng trái?
3. Tại sao `takeDamage()` phải kiểm tra `invincibleCounter > 0` **trước khi** trừ HP? (Bài 4 sẽ dùng: quái đứng đè lên người bạn)
4. `drawDebugHitbox()` dùng `x + solidArea.x`. Nếu bỏ `x +` thì hình đỏ sẽ nằm ở đâu?
5. Vì sao cần `keyH.resetOneShotKeys()`? Thử tưởng tượng nếu Bài 6 dùng cùng cơ chế cho `SPACE` mà quên reset thì chuyện gì xảy ra với game?
6. Trong `Entity.update()`, tại sao thứ tự lại là `setAction()` → `move()` → `animate()` mà không phải thứ tự khác? (gợi ý: nếu `animate()` chạy trước `move()` thì hình có bị "trễ" 1 frame không?)

---

## 7. Test "phá game" (bắt buộc thử hết)

| Thử | Kỳ vọng |
|---|---|
| Giữ `W` + `A` cùng lúc | Nhân vật đi chéo, chọn hướng theo thứ tự `if` (giống hành vi cũ) |
| Giữ `H` liên tục 3 giây | HP chỉ giảm **1**, không tụt liên tục |
| Bấm `H` 10 lần | HP về `0/10`, console in `Player HP: 0`, `alive = false` (không có gì nổ ra) |
| Bấm `H` lần 11 | HP **vẫn** `0/10` — vì `takeDamage()` đã `return` khi `alive == false` ✅ |
| Đứng yên | Nhân vật giữ nguyên 1 frame hình (không "chạy tại chỗ") |
| Đi ra mép màn hình | Vẫn đi ra được (va chạm chưa có — **Bài 2** mới chặn) |

Đặc biệt: **test bấm H lần 11** là bài học về *phòng vệ theo trạng thái* — hàm nhận sát thương luôn phải tự bảo vệ mình, không tin vào việc "bên ngoài sẽ không gọi sai".

---

## 8. Lỗi thường gặp & cách sửa

| Triệu chứng | Nguyên nhân 90% | Cách sửa |
|---|---|---|
| Nhân vật **không đi được** | `move()` (TODO 1.1) hoặc `setAction()` (TODO 1.6) còn rỗng, hoặc `Player.setAction()` quên set `direction` | Đặt `System.out.println(direction)` tạm để xem direction có đổi không |
| Đi nhanh gấp đôi | Còn sót `x += speed` trong `setAction()` (vừa ở `Player` vừa ở `Entity.move()`) | Xoá hết dòng dịch chuyển trong `Player` |
| Nhân vật **bị giật/nhảy 2 nấc** mỗi lần bấm phím | Gọi cả `move()` trực tiếp trong `Player.update()` lẫn `super.update()` | Trong `Player.update()` chỉ gọi `setAction()` và `super.update()` |
| Animation không chạy | TODO 1.2 còn rỗng, hoặc quên `moving = ...` trong TODO 1.6 | `moving` phải `true` khi có phím di chuyển |
| `NullPointerException` khi vẽ | `spriteNum`/`direction` chưa được set, hoặc `ImageIO.read` trả về `null` do sai tên file ảnh | Kiểm tra đường dẫn ảnh bắt đầu bằng `/player/...` |
| Hình đỏ hiện ở góc trên-trái màn hình | Dùng `solidArea.x` mà quên `x +` | TODO 1.4 |
| HP tụt liên tục khi giữ `H` | Quên TODO 1.8 | Thêm `keyH.resetOneShotKeys();` cuối `GamePanel.update()` |
| `variable ANIMATION_RATE might not have been initialized` | Còn dùng tên cũ | Dùng `animationRate` (đã chuyển lên `Entity`) |

---

## 9. Xong Bài 1 thì làm gì?

1. Chạy hết mục 7, trả lời mục 6, gửi mình để review.
2. Commit lại theo đúng kiểu của bạn đang dùng:

```powershell
git add Game/src/main/java/entity/Entity.java Game/src/main/java/entity/Player.java `
        Game/src/main/java/game/GamePanel.java Game/src/main/java/game/KeyHandler.java docs/
git commit -m "Bai 1: Entity co HP + hitbox + hook setAction, refactor Player"
```

3. **Bài 2 (preview)**: viết `game/CollisionChecker.java` gồm 3 hàm:
   - `checkTile(Entity e)` — bật `e.collisionOn = true` nếu ô tile phía trước có `collision == true`;
   - `checkEntity(Entity e, List<? extends Entity> targets)` — trả về index của đối tượng va chạm (dùng ở Bài 5 khi quái đụng nhau);
   - `checkPlayer(Entity e)` — dùng khi quái/đạn kiểm tra có trúng người chơi không.

   Để làm được bài 2, bạn sẽ phải trả lời: *"hitbox đang ở toạ độ nào, chia cho `tileSize` ra ô nào?"* — đó là toàn bộ phép toán của bài. Sau Bài 2, nhân vật sẽ bị tường chặn và hitbox đỏ sẽ "đứng lại" trước tường đúng 1 pixel.

