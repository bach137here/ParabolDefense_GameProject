# Bài 2 — Bản đồ từ file, va chạm tường và **đi chéo** (vector hoá hướng di chuyển)

> Bài 1 đã dựng xong bộ xương `Entity`. Bài 2 **khó hơn hẳn**: mình chỉ gợi ý mức "đủ để không lạc",
> phần còn lại bạn phải tự tra (Javadoc, Google). Đây là kỹ năng bạn sẽ cần cho đồ án.
>
> Lần này game **vẫn chạy được ngay** từ đầu: `loadMap()` được mình để tạm tạo map toàn cỏ.
> Nhưng tường **chưa chặn** và bạn **vẫn không đi chéo được** cho tới khi xong TODO 2.7 + 2.8. Đó là chủ ý.

---

## 0. Nhịp học

1. **Đọc mục 5 trước tiên** (5 phút) — có 3 lỗi ở code Bài 1 của bạn: **2 lỗi cần bạn sửa**, 1 lỗi bạn đã tự sửa.
2. Đọc mục 2 (15 phút). Bài này toàn số học đơn giản nhưng nhiều cạm bẫy, đọc trước rồi hãy gõ.
3. Làm TODO 2.2 → 2.9 theo thứ tự (2.6 và 2.10 là **bonus**, làm sau cũng được).
4. `mvn -q clean compile` → chạy harness `Level2Smoke` (mục 6) → phải được **0 FAIL**.
5. Chạy game thật, thử hết bảng ở mục 8, trả lời 9 câu ở mục 7 rồi gửi mình review → sang Bài 3.

---

## 1. Mục tiêu & Definition of Done (DoD)

Làm xong bài này, chạy game bạn phải **thấy được**:

- [ ] Bản đồ hiện **tường gạch** đúng theo file `Game/src/main/resources/maps/world01.txt` — không còn toàn cỏ.
- [ ] Nhân vật đi được **8 hướng** (WASD + tổ hợp chéo), và đi **thẳng** thì tốc độ **không đổi** so với Bài 1.
- [ ] **Đi chéo không nhanh hơn đi thẳng** (cái này nhìn bằng mắt là thấy ngay nếu bạn quên chuẩn hoá).
- [ ] Đâm vào tường → **dừng lại** đúng trước tường: hình chữ nhật đỏ **không lọt** vào ô tường.
- [ ] Áp tường mà bấm chéo → **trượt dọc theo tường**, không bị "dính chết".
- [ ] Hitbox "bóng" (TODO 2.9) hiện màu **cyan**; khi bị chặn chuyển màu **vàng**.
- [ ] Bấm `F1` bật/tắt chế độ debug (bonus 2.10) — để quay video demo không bị hitbox đỏ che mặt nhân vật.
- [ ] Harness `Level2Smoke`: **0 FAIL**.

> Chưa có quái, chưa có vũ khí. Nhưng sau Bài 2, `CollisionChecker` là **nơi duy nhất** trả lời câu hỏi
> "ô này có đi được không?" — Bài 4 (quái), Bài 5 (quái đụng nhau) và Bài 7 (đạn trúng tường)
> đều sẽ hỏi lại đúng hàm đó. Đây gọi là **single source of truth**.

---

## 2. Khái niệm cần nắm (đọc trước khi gõ)

### 2.1. Hướng đi (`direction`) và vector (`dx, dy`) là **hai việc khác nhau**

Ở Bài 1, `direction` gánh 2 nhiệm vụ: **chọn ảnh** và **dịch chuyển**. Nhưng 2 việc này cần kiểu dữ liệu khác nhau:

| Việc | Cần gì | Vì sao |
|---|---|---|
| Chọn ảnh | 1 giá trị trong 4 (`"up"`,`"down"`,`"left"`,`"right"`) | Bạn chỉ có 4 bộ ảnh, không có ảnh "chéo" |
| Dịch chuyển | **2 giá trị độc lập** `dx`, `dy` | "Vừa phải vừa xuống" = phải và xuống cùng lúc |

Vì `direction` là `String`, gán `direction = "right"` rồi `direction = "down"` thì cái sau **ghi đè** cái trước —
thông tin "đang bấm cả D và S" bị **mất**. Đó chính là lý do bạn không đi chéo được ở Bài 1.

Nên Bài 2 tách ra:

```java
direction   // chỉ để chọn ảnh  -> vẫn chỉ 1 trong 4
dx, dy      // để dịch chuyển   -> huong DA CHUAN HOA, |(dx,dy)| <= 1
```

Điểm quan trọng: **mất `direction` thì chỉ sai ảnh; mất `dx`/`dy` thì sai chuyển động.** Hai thứ lỗi khác nhau hoàn toàn.

### 2.2. Vì sao `dx = 1, dy = 1` là bug kinh điển

Giả sử đi thẳng: `x += speed` → mỗi frame đi **4px**. Đi chéo: `x += 4, y += 4`.

> Định lý Pythagoras: quãng đường thực = `√(4² + 4²) = 5.66` px/frame.

Nghĩa là **đi chéo nhanh hơn đi thẳng 1.41 lần** (`√2`). Trong game hành động, người chơi sẽ phát hiện ra ngay
và "lạm dụng" nó (đi chéo để chạy trốn). Cùng một bug còn làm quái đuổi bạn chậm hơn khi chúng đi chéo.

Cách sửa: giữ **độ dài vector = 1** rồi mới nhân `speed` — gọi là **chuẩn hoá** (normalize).

### 2.3. Chuẩn hoá vector: chia cho độ dài

```java
len = √(mx² + my²)      // mx, my chỉ có thể là -1, 0 hoặc 1
dx  = mx / len
dy  = my / len
```

Vì `mx`, `my` chỉ nhận giá trị trong `{-1, 0, 1}`, nên `len` chỉ có thể là:

| Trường hợp | (mx, my) | len | Kết quả (dx, dy) |
|---|---|---|---|
| 1 hướng | (1,0) | 1 | (1, 0) — đi thẳng giữ nguyên tốc độ |
| 1 hướng | (0,-1) | 1 | (0, -1) |
| **chéo** | (1,1) | √2 ≈ 1.4142 | (0.7071, 0.7071) |
| chéo | (-1,1) | √2 | (-0.7071, 0.7071) |

Kiểm tra lại: `√(0.7071² + 0.7071²) = √(0.5 + 0.5) = 1` ✅ → quãng đường mỗi frame **luôn bằng `speed`**, bất kể hướng.

Vì `mx, my ∈ {-1,0,1}`, bạn có thể viết gọn bằng cách nhận diện trường hợp chéo:

```java
if(mx != 0 && my != 0){          // hai truc cung co tin hieu -> cheo
    dx = mx / Math.sqrt(2);      // nho Math.sqrt tra ve double
    dy = my / Math.sqrt(2);
}else{
    dx = mx;
    dy = my;
}
```

Cách viết này dùng hằng số `√2` nên gọn, nhưng **có điều kiện**: nó chỉ đúng khi `mx, my` chỉ là `-1/0/1`.
Nếu Bài 4 bạn cho quái đi theo joystick/góc bất kỳ (giá trị liên tục), phải dùng công thức tổng quát `mx / √(mx² + my²)`.
(Ở bài này cách nào cũng được, miễn harness kiểm tra `|(dx,dy)| = 1`.)

> ⚠️ **Cạm bẫy int**: `dx` là `double`, nhưng nếu bạn viết `int len = (int) Math.sqrt(...)` thì với đường chéo
> `len = (int) 1.4142 = 1` → chia cho 1 → **không chuẩn hoá được gì cả**. Đừng để `int` xen vào phép chia này.

### 2.4. Vì sao `Entity` phải giữ `gp` (`super(gp)`)

Kiểm tra va chạm cần biết `tileSize` và cần hỏi `TileManager` xem ô đó có đặc không — **cả hai đều nằm trong `GamePanel`**.
Vậy `Entity.move()` (viết ở lớp cha) lấy chúng từ đâu ra? Có 3 cách:

1. `Entity.move(a, b, cChecker, tileSize)` — truyền tham số mỗi lần gọi → dài dòng, dễ sai thứ tự.
2. Dùng biến `static` toàn cục → phá tính hướng đối tượng, không làm được 2 map cùng lúc.
3. **Cho mỗi Entity giữ 1 tham chiếu `gp`** ← chọn cách này.

```java
public class Entity {
    public GamePanel gp;              // moi entity deu giu gp
    public Entity(GamePanel gp){ this.gp = gp; }
}

public class Player extends Entity {
    public Player(GamePanel gp, KeyHandler keyH){
        super(gp);                    // BAT BUOC: goi truoc moi dong khac
        this.keyH = keyH;
    }
}
```

Vì sao `super(gp)` **phải là dòng đầu**? Vì constructor lớp cha chạy trước thân hàm lớp con, và `gp` phải có giá trị
trước khi field nào của lớp con dùng tới. Nếu ai đó (Bài 4: `new Monster(gp)`) quên `super(gp)` → `gp == null`
→ `NullPointerException` ngay lần đầu `move()` chạm tường. Lỗi kinh điển, nhớ kỹ.

Nhân tiện: field `gp` được **dời từ `Player` lên `Entity`** — refactor đúng hướng, vì Bài 4 `Monster` cũng cần `gp`.

### 2.5. Bản đồ là **DỮ LIỆU**; `draw()` chỉ là cách hiển thị

Nếu chỉ có 16 lệnh `g2.drawImage(...)` vẽ tường trong `paintComponent()`, thì câu hỏi "ô (row 2, col 7) có đâm được không?"
trả lời bằng cách nào? Không có cách nào — bạn phải **nhìn màn hình**, mà máy thì không nhìn được.

Nên Bài 2 tách làm 2:

```java
public int[][] map;                          // NGUON SU THAT: map[row][col] = so hieu tile
public void loadMap(){ ... doc file ... }    // nap du lieu          (TODO 2.2)
public void draw(Graphics2D g2){ ... }       // CHI ve theo du lieu  (TODO 2.3)
```

Cùng mảng `map[][]` này sẽ được dùng lại ở: Bài 3 (camera + map lớn), Bài 4 (quái tự tránh tường),
Bài 7 (đạn bay vào tường thì biến mất). Đó là lý do phải làm cho đúng **ngay từ đầu**.

Hai chi tiết nhỏ nhưng hay sai:

- **Thứ tự chỉ số**: `map[row][col]` — `row` là hàng (trục y), `col` là cột (trục x). Viết ngược thành `map[col][row]` thì
  map **quay 90°** (hoặc `ArrayIndexOutOfBoundsException` nếu map không vuông). Vì vậy mình đặt tên tham số `isSolidAt`
  là `worldX, worldY` rồi mới đổi sang `col, row` — tên biến nói rõ nó thuộc trục nào, đỡ nhầm.
- **`char` → `int` phải trừ `'0'`**: ký tự `'1'` không phải số 1 mà là mã ASCII **49**. Nên phải viết
  `map[row][col] = line.charAt(col) - '0';`. (Thử `System.out.println((int)'1');` sẽ thấy ngay vì sao.)

---

### 2.6. Từ pixel → chỉ số ô: chia rồi **làm tròn xuống**, và cái bẫy số âm

Với `tileSize = 48`:

```
pixel x = 100  ->  o nao?   100 / 48 = 2.08  ->  lam tron xuong = o col 2  (o 2 trai tu 96 den 143)
```

Trong Java có 2 cách, **chỉ giống nhau khi toạ độ dương**:

| x | `(int)(x / 48)` | `Math.floorDiv(x, 48)` | Đúng? |
|---|---|---|---|
| 100 | 2 | 2 | cả hai đúng |
| -1 | 0 | **-1** | `(int)` **SAI** — x = -1 nằm ở ô -1, không phải ô 0 |
| -100 | -2 | **-3** | `(int)` **SAI** |

Vì sao chi tiết này quyết định đúng/sai của game: nếu bạn **không** kiểm tra biên (ngoài map = tường), player ở `x = -1`
sẽ được coi là "ô 0" → nằm trong map → **không đâm vào tường biên** → đi xuyên ra ngoài màn hình và không quay lại được.

Nên trong `isSolidAt(worldX, worldY)` bạn phải làm **cả hai** việc:

1. `col = Math.floorDiv(worldX, gp.tileSize);` — dùng `floorDiv`, đừng dùng `(int) /`
2. Kiểm tra biên: `row < 0 || row >= map.length || col < 0 || col >= map[row].length` → **`return true`**
   (ngoài map coi như tường vô hình — đây cũng là cách "nhốt" người chơi trong màn hình mà không cần vẽ thêm tường)

Harness kiểm tra đúng 2 điểm này: `isSolidAt(24,24) → true` (ô tường), `isSolidAt(-100,-100) → true` (ngoài map).

### 2.7. Hitbox 32×32 trên ô 48×48: phải kiểm tra **cả 4 mép**, không chỉ 1 điểm

Đây là chi tiết mà rất nhiều người mới làm game bỏ qua. Hitbox rộng `32` còn ô là `48`, nhưng nó **có thể nằm vắt qua đường kẻ ô**:

```
        col 5            col 6             col 7
   |--------------|---------------|---------------|
   ...            [==hitbox 32px==]
                  ^ mep trai o 6   ^ mep phai da sang o 7  <- CHAM TUONG
```

Nếu bạn chỉ kiểm tra **tâm** hitbox (hoặc chỉ 1 điểm), tâm vẫn nằm ở ô cỏ → bạn kết luận "không đâm" → **lọt tường**.
Nên phải tính 4 mép bằng pixel rồi duyệt **mọi ô trong khoảng `[leftCol..rightCol] × [topRow..bottomRow]`**.

Đặt tên cẩn thận để không lẫn:

```java
left, right, top, bottom             // TOA DO PIXEL cua 4 mep (right/bottom la pixel CUOI CUNG -> nho -1)
leftCol, rightCol, topRow, bottomRow // CHI SO O tuong ung
```

Vì sao mép phải phải là `x + solidArea.x + solidArea.width - 1`? Vì `Rectangle` rộng 32 bắt đầu tại pixel 100 thì nó phủ
các pixel `100..131`, **không phải** `100..132`. Quên `-1` thì hitbox "ảo" rộng thêm 1px, bạn bị chặn trước tường 1px vô cớ.
(Sai 1px khó thấy bằng mắt, nhưng harness có test đúng tình huống này.)

### 2.8. Vì sao kiểm tra **riêng từng trục** — linh hồn của Bài 2

Giả sử bạn gộp lại, kiểm tra 1 lần với tổ hợp dịch chuyển `(moveX, moveY)`:

> Bạn đang áp sát tường bên phải, bấm **S** (xuống) → tổ hợp `(0, 4)` → không đụng tường → đi được ✅
> Nhưng bạn bấm **D + S** (xuống-phải) → tổ hợp `(4, 4)` → mép phải chạm tường → bị chặn **cả 2 trục** → nhân vật
> **đứng im** dù lẽ ra phải đi xuống được. Người chơi gọi đây là "**dính tường**" — lỗi khó chịu nhất trong game 2D.

Cách đúng — mỗi trục tự lo phần mình:

```java
// TRUC X
if(gp.cChecker.willCollide(this, doLechX, 0)){ collisionOn = true; }   // chan X -> giu nguyen x
else { x += (int) Math.round(doLechX); }

// TRUC Y (doc lap hoan toan voi X)
if(gp.cChecker.willCollide(this, 0, doLechY)){ collisionOn = true; }
else { y += (int) Math.round(doLechY); }
```

Kết quả: `x` bị chặn nhưng `y` vẫn chạy → nhân vật **trượt dọc theo tường**. Và bạn có **cả 8 hướng** mà không cần
viết 8 nhánh `if` nào. Đây là kỹ thuật chuẩn của mọi game 2D.

> ⚠️ **Vì thế `Entity.update()` của Bài 1 phải bỏ dòng `if(collisionOn == false) move();`** — mình đã sửa giúp bạn.
> Lý do: khi trục X bị chặn, `collisionOn = true`; frame sau bạn bấm sang trái (đường thoáng) thì cờ **vẫn còn `true`
> từ frame trước** → `move()` không được gọi → nhân vật **đứng yên** cho tới khi bạn nhả phím.
> Va chạm giờ được kiểm tra **bên trong** `move()` cho từng trục, nên `collisionOn` chỉ còn là **thông tin để vẽ debug**
> (hitbox vàng), không dùng để chặn nữa.

### 2.9. `double` + `Math.round()` — và vì sao không thể "chính xác tuyệt đối"

`dy = 0.7071`, `speed = 4` → mỗi frame phải dịch `2.8284` pixel. Màn hình chỉ có pixel nguyên, nên phải chọn:

| Cách | Kết quả | Hệ quả |
|---|---|---|
| `(int) 2.8284` | 2 | mỗi frame **mất 0.83px** → chéo chậm hơn thẳng ~20% (nhìn là thấy) |
| `Math.round(2.8284)` | 3 | lệch +0.17px/frame — sai số nhỏ, chấp nhận được |

Nên dùng `Math.round()`. Lưu ý 2 điều:

- `Math.round(double)` trả về **`long`** → phải ép: `x += (int) Math.round(doLechX);`
- **Nhận xét thú vị** mình phát hiện khi viết harness: đi chéo mỗi trục chỉ nhích **3px** (thay vì 4px), nên hitbox
  **tiến sát tường thêm 1px** so với khi đi thẳng. Không phải bug — chỉ là hệ quả của làm tròn. Muốn mượt tuyệt đối thì
  phải dùng kỹ thuật **sub-pixel movement** (lưu `x` dạng `double`, chỉ `Math.round` lúc vẽ) — để dành bài sau.

---

## 3. Luồng chạy sau Bài 2 (mỗi frame, 60 lần/giây)

```
GamePanel.run()                        [thread game, 60 FPS]
   ├─ update()
   │    ├─ player.update()                                  Player.java
   │    │     ├─ if(keyH.debugDamagePressed) takeDamage(1)
   │    │     └─ super.update()                             Entity.java
   │    │           ├─ setAction()          <-- ĐA HÌNH: tự gọi Player.setAction()   (TODO 2.8)
   │    │           │      đọc WASD -> mx, my -> CHUẨN HOÁ -> dx, dy + direction (để chọn ảnh)
   │    │           ├─ move()               <-- BẠN VIẾT (TODO 2.7)
   │    │           │     ├─ gp.cChecker.willCollide(this, dx*speed, 0)  -> TRỤC X   (TODO 2.5)
   │    │           │     └─ gp.cChecker.willCollide(this, 0, dy*speed)  -> TRỤC Y   (TODO 2.5)
   │    │           │           └─ isSolidAt(worldX, worldY)                          (TODO 2.4)
   │    │           │                 └─ gp.tileM.map[row][col] -> tiles[n].collision
   │    │           └─ animate()
   │    ├─ if(keyH.debugTogglePressed) debugMode = !debugMode            (TODO 2.10 - BONUS)
   │    └─ keyH.resetOneShotKeys()
   │
   └─ paintComponent()                   [thread vẽ]
        ├─ tileM.draw(g2)                <-- BẠN VIẾT (TODO 2.3): vẽ theo map[][]
        ├─ player.paintComponent(g2)
        └─ if(debugMode)  hitbox đỏ + "HP: x/y" + hitbox BÓNG (TODO 2.9)
```

Để ý: `move()` gọi `willCollide()` **2 lần** (một cho mỗi trục), và mỗi lần `willCollide()` có thể gọi `isSolidAt()`
tới **4 lần** (4 ô của vùng bao). Mỗi frame 60 FPS → khoảng 500 phép tra bảng/giây. Đây là lý do người ta thích
những phép toán rẻ như chia và so sánh — đừng bao giờ cho `willCollide()` làm việc nặng (như đọc file hay tạo ảnh mới).

---

## 4. Danh sách TODO — làm theo đúng thứ tự này

### Đã được mình viết sẵn (đừng sửa, chỉ đọc để hiểu)

| File | Mình đã thêm |
|---|---|
| `maps/world01.txt` | **File bản đồ mới**: 12 hàng × 16 cột. `1` = viền tường + vài cột trụ bên trong, `0` = cỏ |
| `game/CollisionChecker.java` | **Class mới**: field `gp`, constructor, 3 hàm rỗng chờ bạn điền (2.4 / 2.5 / 2.6) |
| `tile/TileManager.java` | field `public int[][] map`; **đổi số hiệu tile** (`0` = cỏ đi được, `1` = gạch đặc — Bài 1 ngược lại); import `BufferedReader/InputStream/InputStreamReader`; gọi `loadMap()` trong constructor; `draw()` khung vòng lặp |
| `entity/Entity.java` | field `public GamePanel gp` + constructor `Entity(gp)`; field `dx, dy`; `move()` rỗng chờ bạn viết (2.7); **bỏ** `if(collisionOn == false)` trong `update()` (xem mục 2.8); thêm comment review 2 lỗi Bài 1 |
| `entity/Player.java` | `super(gp)` trong constructor; bỏ field `gp` (đã dời lên `Entity`); `setAction()` giữ nguyên code Bài 1 của bạn làm **đối chứng** — bạn sẽ viết lại bên dưới nó |
| `game/GamePanel.java` | field `public CollisionChecker cChecker = new CollisionChecker(this);`; 2 comment TODO 2.9 / 2.10 |
| `game/KeyHandler.java` | field `debugTogglePressed`; phím `F1` trong `keyPressed()`; reset trong `resetOneShotKeys()` |
| `tools/Level2Smoke.java` | **Harness tự kiểm tra** (28 test, có cả BONUS 2.6/2.9/2.10) — xem mục 6 |

### Việc của bạn

| # | File | Hàm / chỗ | Nhiệm vụ | Gợi ý cốt lõi |
|---|---|---|---|---|
| **2.1** | — | — | **Đã làm sẵn**: đổi số hiệu tile + khai báo `map` + gọi `loadMap()` | Không phải làm, nhưng **phải hiểu mục 2.5** |
| **2.2** | `TileManager` | `loadMap()` | Đọc `world01.txt` → `map[][]` | `getResourceAsStream("/maps/world01.txt")` + `BufferedReader` + `readLine()`; `map[row][col] = line.charAt(col) - '0'`; bắt `IOException` → map toàn cỏ + in lỗi |
| **2.3** | `TileManager` | `draw()` | Vẽ tile theo `map[row][col]` | `g2.drawImage(tiles[tileNum].image, col*gp.tileSize, row*gp.tileSize, gp.tileSize, gp.tileSize, null)` |
| **2.4** | `CollisionChecker` | `isSolidAt(int worldX, int worldY)` | Ô chứa điểm này có đặc không? | `Math.floorDiv` + kiểm tra biên (`return true` khi ngoài map) + trả `tiles[n].collision` (mục 2.6) |
| **2.5** | `CollisionChecker` | `willCollide(Entity e, double moveX, double moveY)` | Nếu dịch thêm `(moveX, moveY)` thì có đâm không? | Tính `left/right/top/bottom` (**nhớ `-1`**), đổi sang `col/row`, duyệt 2 vòng `for` và gọi `isSolidAt()` (mục 2.7) |
| **2.6** | `CollisionChecker` | `collidedTiles(...)` | **BONUS**: trả về `List<Point>` (tâm) các ô đang chặn | Dùng lại 2.5, chỉ khác là *gom* thay vì *return ngay*. Dùng để tô đỏ ô tường trong debug |
| **2.7** | `Entity` | `move()` | Dịch chuyển theo `(dx*speed, dy*speed)`, **kiểm tra riêng từng trục** | Xem mục 2.8. `Math.round` rồi mới ép `int`. Đặt `collisionOn = false;` **trước** dòng `if(dx==0 && dy==0) return;` (nếu không, khi đứng yên cờ cũ còn nguyên → bóng hitbox vàng mãi) |
| **2.8** | `Player` | `setAction()` | WASD → `mx, my` → **chuẩn hoá** → `dx, dy`; `direction` để chọn ảnh | `mx = (right?1:0) - (left?1:0)`, `my = (down?1:0) - (up?1:0)`; chéo thì chia `√2` (mục 2.3). **Đứng im thì giữ nguyên `direction` cũ**, đừng gán lại `"down"` |
| **2.9** | `GamePanel` | `paintComponent()` | Vẽ hitbox "bóng" + đổi màu khi bị chặn | Tâm ở `player.x + Math.round(player.dx*player.speed) + player.solidArea.x`; màu `collisionOn ? Color.yellow : Color.cyan`; `g2.drawRect(...)` |
| **2.10** | `GamePanel` | `update()` | **BONUS**: `F1` bật/tắt debug | `if(keyH.debugTogglePressed){ debugMode = !debugMode; }` — **phải đặt TRƯỚC** `resetOneShotKeys()` |

> **Mẹo tự kiểm tra sau mỗi TODO**: `mvn -q compile`. Lỗi đỏ thì đọc **từ dưới lên** — dòng cuối trong stack trace
> thường là chỗ *bạn* viết, mấy dòng trên chỉ là đường đi của lỗi.

---

## 5. Review code Bài 1 của bạn (đọc trước khi làm bài — có 2 lỗi cần sửa)

Mình đọc code Bài 1 của bạn: **kiến trúc đúng**, `Entity.update()` 3 bước rõ ràng, `Player` sạch (không còn dòng dịch chuyển nào — chuẩn).
Nhưng có **3 lỗi logic**, trong đó **2 lỗi chưa sửa** và harness sẽ báo `[FAIL]` nếu bạn không sửa:

### 🔴 FIX-1 — `takeDamage()` sai luật De Morgan (nghiêm trọng nhất)

Code hiện tại của bạn:

```java
if( !(invincibleCounter > 0 || alive) ) return;   // SAI
```

Hãy bung dấu `!` ra theo De Morgan: `!(A || B) = !A && !B`, nên câu trên tương đương:

```java
if( invincibleCounter <= 0 && !alive ) return;    // chạy được nhưng vô nghĩa
```

Dịch ra tiếng người: *"chỉ bỏ qua sát thương khi entity đã chết VÀ đang hết bất tử"* — hai điều kiện này gần như
không bao giờ đúng cùng lúc, nên **hàm không bao giờ `return`** → `invincibleCounter` hoàn toàn **vô tác dụng**.

Vì sao phải sửa **bây giờ** dù Bài 1 chưa thấy hậu quả: Bài 4 cho quái đứng đè lên người bạn. Ở 60 FPS, mỗi frame quái
gây 1 sát thương → bạn mất **60 HP/giây** và chết trong ~1/6 giây, dù đã có "bất tử 30 frame". Sửa thành:

```java
if(invincibleCounter > 0 || alive == false) return;   // dang bat tu HOAC da chet -> bo qua
```

> Bài học: khi viết điều kiện phủ định, luôn **đọc lại thành câu tiếng Việt**. Nếu câu đó vô lý thì code cũng vô lý.

### 🟠 FIX-2 — `solidArea` không khớp `solidAreaDefaultX/Y`

```java
public Rectangle solidArea = new Rectangle(8, 8, 32, 40);   // y = 8
public int solidAreaDefaultX = 8;
public int solidAreaDefaultY = 16;                          // ... nhung default lai la 16
```

Hai dữ liệu này **phải nói cùng một điều**. Nhóm "default" dùng để **trả hitbox về gốc** sau khi tạm dịch nó đi kiểm tra
(một số cách viết `CollisionChecker` cổ điển dịch hẳn hình chữ nhật rồi trả về). Nếu lệch nhau, mỗi frame hitbox lệch đi
một chút → nhân vật **trôi dần** khỏi vùng va chạm: đi xa tường mới bị chặn, hoặc lọt vào tường rồi mới dừng.

Cách viết ở bài này (**`willCollide` không sửa `solidArea`**, chỉ cộng số vào toạ độ) *che* được lỗi này — nhưng hãy sửa
để dữ liệu nhất quán:

```java
public Rectangle solidArea = new Rectangle(8, 16, 32, 32);  // khop voi default 8/16
```

> Vì sao `y = 16` mà không phải `8`? Vì sprite cao 48px, phần "thân dưới" (nơi va chạm) chiếm 32px cuối.
> Để `y = 8, height = 40` thì hitbox trùm cả đầu → nhân vật bị chặn bởi mép tường khi đầu còn cách tường, trông rất "cứng".
> Hãy đổi và **nhìn bằng mắt** khi bật `debugMode` (hitbox đỏ nên nằm ở chân, không chùm lên đầu).

### ✅ FIX-3 — đứng im vẫn "chạy tại chỗ": bạn đã tự sửa

Lần đầu mình đọc, `animate()` chạy vô điều kiện nên nhân vật "chạy tại chỗ" khi đứng yên. Giờ trong file đã có:

```java
public void animate(){
    if(!moving) return;     // <- ban da them, tot
    ...
}
```

✅ Đúng rồi. Một tinh chỉnh **tuỳ chọn**: khi dừng, `spriteNum` giữ nguyên frame lúc dừng (có thể là frame 2 = "đang bước")
→ trông như đứng im giữa bước chân. Muốn "chỉnh chu" thì khi `moving == false` hãy đưa về frame 1:

```java
if(!moving){ spriteNum = 1; spriteCounter = 0; return; }
```

Không bắt buộc (harness chỉ kiểm tra "đứng im thì spriteNum không đổi").

### ✅ Những chỗ bạn làm đúng (đừng vô tình phá đi)

- `Player.update()` **không** gọi `setAction()` — nhờ vậy `setAction()` chạy đúng 1 lần/frame. Rất nhiều bạn gọi cả 2 chỗ rồi thắc mắc tại sao AI quái "random 2 lần".
- `resetOneShotKeys()` đặt ở cuối `GamePanel.update()` — đúng cơ chế edge trigger.
- `takeDamage()` in ra console bằng `getClass().getSimpleName()` — tên lớp con (`Player`), tiện cho Bài 4 khi có 4 loại quái.

---

## 6. Cách chạy & kiểm tra

Trong VS Code, mở terminal tại thư mục `Game/` (chỗ có `pom.xml`).

Máy bạn có Maven 3.9.16 nhưng **chưa thêm vào PATH**, nên dùng đường dẫn đầy đủ:

```powershell
cd "C:\Users\Bach Phan\Desktop\Project OOP\ProjectOOP_\Game"
& 'C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd' -q clean compile   # chỉ kiểm tra biên dịch
& 'C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd' exec:java           # mở cửa sổ game
```

### Harness tự kiểm tra (`tools/Level2Smoke.java`)

Mình viết sẵn **28 test** phủ toàn bộ hành vi của Bài 2 (2.2 → 2.10) **và** 3 mục kiểm tra lỗi review Bài 1.
Nó chạy **headless** (không mở cửa sổ), nên bạn kiểm tra được mọi thứ mà không cần nhìn màn hình.
Phần **BONUS cũng được kiểm tra tự động** ở mục 8 của harness: 2.6 (`collidedTiles` — rỗng khi chưa chạm, và đủ **4 ô**
khi hitbox nằm gọn trong khối tường 2×2), 2.9 (gọi `paintComponent()` thật vào một `BufferedImage` xem có ném exception không),
2.10 (phím `F1` lật `debugMode` đúng 1 lần mỗi lần bấm).
Riêng **màu sắc** (bóng cyan/vàng, ô tường tô đỏ) thì máy không kiểm tra được — bạn vẫn phải nhìn bằng mắt ở mục 8.

```powershell
cd "C:\Users\Bach Phan\Desktop\Project OOP\ProjectOOP_\Game"
& 'C:\Program Files\apache-maven-3.9.16\bin\mvn.cmd' -q clean compile
javac -encoding UTF-8 -d tools/out -cp target/classes tools/Level2Smoke.java
java -cp "target/classes;tools/out" Level2Smoke
```

> ⚠️ Ba lệnh này phải chạy **tuần tự** (đừng mở 2 terminal chạy song song: `clean` sẽ xoá `target/classes` đúng lúc
> `javac` đang đọc nó → lỗi `package game does not exist`).

Kết quả mong đợi — trích từ lần mình chạy thử với **bản giải mẫu**:

```
=== KIEM TRA BAI 2: di cheo (vector) + va cham (map tu file) ===
    tileSize = 48, speed = 4, solidArea = java.awt.Rectangle[x=8,y=16,width=32,height=32]

[PASS] 2.2 loadMap: map co 12 hang x 16 cot
        -> map[12][16] OK
...
[PASS] 2.8 di cheo: vector duoc CHUAN HOA (|v| = 1)
        -> dx = 0.7071, dy = 0.7071, |v| = 1.0000 (mong doi ~1.0000)
[PASS] 2.7 di cheo: moi truc < speed (khong di nhanh hon 1.41 lan)
        -> moi truc 3 px < speed 4 (mong doi 3)
[PASS] 2.7 TRUOT DOC TUONG: X dung yen, Y van di duoc
        -> x: 295 -> 295, y: 96 -> 98
...
===== TONG KET: 23 PASS / 0 FAIL =====
```

Harness kiểm tra đúng những điểm "dễ sai mà không thấy bằng mắt": `|(dx,dy)| = 1`, mỗi trục đi 3px (không phải 4px),
tường chặn đúng 1px trước mép, trượt tường, không xuyên viền, `isSolidAt(-100,-100) = true`, và 3 mục FIX của Bài 1.

Nếu có `[FAIL]`: đọc kỹ dòng `->` ngay dưới nó — mình đã in cả **số liệu thực tế vs mong đợi**, đủ để bạn đoán ra chỗ sai.

---

## 7. Câu hỏi tự kiểm tra (trả lời rồi gửi mình)

1. Vì sao với **một** biến `direction` kiểu `String` thì *về mặt dữ liệu* bạn **không thể** đi chéo? (Đừng trả lời "vì code chỉ có 4 if" — trả lời về **thông tin bị mất**.)
2. `dx = 1, dy = 1`, `speed = 4`: đi chéo nhanh hơn đi thẳng bao nhiêu lần, và con số đó **từ đâu ra**? Vì sao người chơi lại để ý chuyện này?
3. Nếu bạn viết `dx = mx / (int) Math.sqrt(2)` (chú ý: có ép `int`) thì khi đi chéo, `dx` bằng bao nhiêu? Điều gì xảy ra với tốc độ?
4. Mô tả tình huống "**dính tường**" mà cách kiểm tra **gộp 2 trục** gây ra (bạn đứng ở đâu, bấm gì, kết quả sai là gì). Vì sao kiểm tra riêng từng trục lại chữa được?
5. `Math.floorDiv(-10, 48)` = ? Còn `(int)(-10 / 48)` = ? Vì sao chọn cái đầu **và** tại sao vẫn còn cần kiểm tra biên?
6. Hitbox 32×32 nằm trong lưới ô 48×48: vẽ (hoặc mô tả) một vị trí mà **tâm** hitbox nằm ở ô cỏ nhưng **mép phải** đã sang ô tường. Nếu chỉ kiểm tra tâm thì chuyện gì xảy ra?
7. Trong `right = x + solidArea.x + solidArea.width - 1`, dấu `- 1` để làm gì? Xoá nó đi thì hiện tượng gì xảy ra khi chạm tường?
8. `super(gp)` trong constructor `Player`: vì sao nó **phải là dòng đầu tiên**? Nếu quên, chương trình crash ở đâu và **vào lúc nào** (không phải lúc `new Player(...)` nhé)?
9. (Câu mở) Nếu muốn thêm tile loại 2 = "nước" (đi được nhưng chậm ½ tốc độ), bạn phải sửa **những file/hàm nào** và **không** phải sửa những gì?

---

## 8. Test "phá game" (bắt buộc thử hết)

| Thử | Kỳ vọng |
|---|---|
| Giữ `W` + `D` | Đi chéo. **Không** nhanh hơn lúc chỉ giữ `D` (nhìn màn hình để so) |
| Giữ `D` + `S` rồi áp sát tường bên phải | Vẫn **trượt xuống** dọc tường, không bị dừng cứng |
| Đi thẳng vào tường | Dừng lại; hitbox đỏ **không** lọt sang ô gạch. Hitbox bóng chuyển **vàng** |
| Giữ `D` + `A` cùng lúc (hoặc `W` + `S`) | **Đứng yên** — vì `mx = 0` (hoặc `my = 0`). Nếu thấy nhân vật giật/chạy thì công thức trừ `mx, my` của bạn sai |
| Đi ra 4 mép màn hình (mỗi mép) | Không ra khỏi màn hình, dừng ở viền tường |
| Đi vào các "cột trụ" ở giữa map | Bị chặn ở cả 4 phía |
| Đứng im 5 giây sau khi đang đi | Animation dừng; hướng (ảnh) giữ nguyên, **không** tự quay về `"down"` |
| Bấm `F1` | Hitbox đỏ + dòng HP biến mất, bấm `F1` lần nữa hiện lại (bonus 2.10) |
| Mở `world01.txt`, **xoá 1 ký tự** ở dòng 5 rồi chạy lại | Lỗi `ArrayIndexOutOfBoundsException` (các dòng không bằng nhau) → bài học: dữ liệu phải đúng khuôn, và đó là lý do `loadMap()` cần `try/catch` |
| Mở `world01.txt`, đổi **một** ô `0` thành `1` ở giữa map rồi chạy lại | Đúng ô đó biến thành tường và chặn bạn → **chứng minh** `map[][]` là nguồn sự thật, không phải hình vẽ |
| Đổi `speed = 60` trong `Player.setDefaultValue()` rồi áp vào tường | **Xuyên tường!** Đây là lỗi **tunneling**: một bước 60px > 48px (tileSize) nên nhân vật "nhảy qua" cả ô tường. Cách sửa: chia bước di chuyển thành nhiều bước nhỏ (move in steps) hoặc kẹp `speed < tileSize - solidArea.width`. (Chưa cần làm ở bài này, nhưng Bài 4 khi quái chạy nhanh sẽ phải xử lý.) |

---

## 9. Lỗi thường gặp & cách sửa

| Triệu chứng | Nguyên nhân 90% | Cách sửa |
|---|---|---|
| Đi **chéo nhanh hơn** đi thẳng | Quên chuẩn hoá (chia `√2`), hoặc chia nhưng bị `int` (câu 3 mục 7) | `dx = mx / Math.sqrt(2); dy = my / Math.sqrt(2);` khi cả 2 trục đều khác 0 |
| **Không đi chéo được**, vẫn theo 4 hướng rời rạc | `move()` còn `switch(direction)` kiểu Bài 1, hoặc chỉ dùng `dx` mà bỏ `dy` | `move()` chỉ được dùng `dx, dy` — không được tham chiếu `direction` |
| **Dính tường**: áp tường rồi bấm chéo thì đứng im | (a) gộp 2 trục thành 1 lần kiểm tra, hoặc (b) `update()` còn `if(collisionOn == false) move();` | Làm đúng mục 2.8: kiểm tra riêng X/Y **bên trong** `move()`, bỏ `if` ở `update()` |
| **Đi xuyên tường** khi đi chéo | Chỉ kiểm tra **tâm** hitbox (1 điểm) | Kiểm tra **cả 4 mép** rồi duyệt mọi ô trong khoảng (mục 2.7) |
| Dừng lại **sớm 1px** trước tường (thấy rõ ở mép) | Quên `- 1` ở `right`/`bottom` → hitbox "ảo" to hơn 1px | `right = x + solidArea.x + solidArea.width - 1` |
| Đi ra **ngoài màn hình** ở mép trái/trên | Không kiểm tra biên, hoặc dùng `(int)(x/tileSize)` cho số âm | `Math.floorDiv` + `if(ngoài biên) return true;` |
| `NullPointerException` khi vừa chạm tường (hoặc ngay frame đầu) | Quên `super(gp)` trong `Player`, hoặc `keyH` chưa gán trước khi dùng | `super(gp);` là dòng đầu constructor |
| Map vẫn **toàn cỏ** dù đã viết `loadMap()` | `getResourceAsStream` trả `null`: thiếu `/` ở đầu (`"maps/..."` thay vì `"/maps/..."`), hoặc file không nằm trong `src/main/resources/maps/` | Kiểm tra `if(is == null) System.out.println("Khong tim thay map!");` để lộ lỗi ngay |
| Map bị **quay 90°** / lỗi index | Viết `map[col][row]` hoặc `draw()` truyền `row` vào tham số x | `map[row][col]`, `x = col * tileSize`, `y = row * tileSize` |
| Ô tường hiện **ảnh cỏ** (hoặc ngược lại) | Số hiệu tile giữa `getTileImages()` và file map không khớp (bài này: `0` = cỏ, `1` = gạch) | Đọc lại mục 2.5 và bảng "đã làm sẵn" ở mục 4 |
| Hitbox bóng **lệch khỏi** nhân vật | Quên cộng `player.solidArea.x/y` (dùng toạ độ tương đối làm tuyệt đối) | `player.x + Math.round(...) + player.solidArea.x` |
| `collisionOn` **luôn `true`** (hitbox bóng luôn vàng) | Quên `collisionOn = false;` ở đầu `move()` | Cờ này phải được tính lại **từ đầu mỗi frame** |
| `Level2Smoke` báo `package game does not exist` | Chạy `javac` trước khi `mvn compile` xong (hoặc 2 terminal song song với `clean`) | Chạy tuần tự: `mvn -q clean compile` → `javac ...` → `java ...` |

---

## 10. Đáp án tham khảo (chỉ mở khi đã thử ≥ 20 phút)

<details>
<summary>Bấm để xem — `CollisionChecker.isSolidAt()`</summary>

```java
public boolean isSolidAt(int worldX, int worldY){
    int col = Math.floorDiv(worldX, gp.tileSize);
    int row = Math.floorDiv(worldY, gp.tileSize);

    if(gp.tileM.map == null) return false;               // chua load map xong
    if(row < 0 || row >= gp.tileM.map.length ||
       col < 0 || col >= gp.tileM.map[row].length){
        return true;                                     // ngoai map = tuong vo hinh
    }
    int tileNum = gp.tileM.map[row][col];
    return gp.tileM.tiles[tileNum].collision;
}
```
</details>

<details>
<summary>Bấm để xem — `CollisionChecker.willCollide()`</summary>

```java
public boolean willCollide(Entity e, double moveX, double moveY){
    int left   = (int) Math.floor(e.x + e.solidArea.x + moveX);
    int right  = (int) Math.floor(e.x + e.solidArea.x + e.solidArea.width  - 1 + moveX);
    int top    = (int) Math.floor(e.y + e.solidArea.y + moveY);
    int bottom = (int) Math.floor(e.y + e.solidArea.y + e.solidArea.height - 1 + moveY);

    int leftCol   = Math.floorDiv(left,   gp.tileSize);
    int rightCol  = Math.floorDiv(right,  gp.tileSize);
    int topRow    = Math.floorDiv(top,    gp.tileSize);
    int bottomRow = Math.floorDiv(bottom, gp.tileSize);

    for(int row = topRow; row <= bottomRow; row++){
        for(int col = leftCol; col <= rightCol; col++){
            int centerX = col * gp.tileSize + gp.tileSize / 2;
            int centerY = row * gp.tileSize + gp.tileSize / 2;
            if(isSolidAt(centerX, centerY)) return true;
        }
    }
    return false;
}
```
</details>

<details>
<summary>Bấm để xem — `Entity.move()`</summary>

```java
public void move(){
    collisionOn = false;              // reset TRUOC: co nay phai duoc tinh lai tu dau moi frame
    if(dx == 0 && dy == 0) return;    // dung im -> khong lam gi

    double doLechX = dx * speed;
    if(gp.cChecker.willCollide(this, doLechX, 0)){
        collisionOn = true;
    }else{
        x += (int) Math.round(doLechX);
    }

    double doLechY = dy * speed;
    if(gp.cChecker.willCollide(this, 0, doLechY)){
        collisionOn = true;
    }else{
        y += (int) Math.round(doLechY);
    }
}
```
</details>

<details>
<summary>Bấm để xem — `Player.setAction()`</summary>

```java
@Override
public void setAction(){
    int mx = (keyH.rightPressed ? 1 : 0) - (keyH.leftPressed ? 1 : 0);
    int my = (keyH.downPressed  ? 1 : 0) - (keyH.upPressed   ? 1 : 0);

    moving = (mx != 0 || my != 0);

    if(mx != 0 && my != 0){            // cheo -> chuan hoa
        dx = mx / Math.sqrt(2);
        dy = my / Math.sqrt(2);
    }else{                             // thang -> giu nguyen
        dx = mx;
        dy = my;
    }

    // direction CHI de chon anh: uu tien truc ngang, dung im thi giu nguyen
    if(mx > 0)      direction = "right";
    else if(mx < 0) direction = "left";
    else if(my > 0) direction = "down";
    else if(my < 0) direction = "up";
}
```
</details>

<details>
<summary>Bấm để xem — `TileManager.loadMap()`</summary>

```java
public void loadMap(){
    try{
        InputStream is = getClass().getResourceAsStream("/maps/world01.txt");
        BufferedReader br = new BufferedReader(new InputStreamReader(is));

        java.util.List<String> lines = new java.util.ArrayList<>();
        String line;
        while((line = br.readLine()) != null){
            if(line.trim().length() > 0) lines.add(line);   // bo qua dong trong
        }
        br.close();

        int rows = lines.size();
        int cols = lines.get(0).length();
        map = new int[rows][cols];

        for(int row = 0; row < rows; row++){
            for(int col = 0; col < cols; col++){
                map[row][col] = lines.get(row).charAt(col) - '0';
            }
        }
    }catch(IOException e){
        System.out.println("Khong doc duoc /maps/world01.txt -> dung map rong: " + e.getMessage());
        map = new int[gp.maxScreenRow][gp.maxScreenCol];    // fallback: game van chay
    }
}
```
</details>

<details>
<summary>Bấm để xem — `TileManager.draw()` (2.3)</summary>

```java
public void draw(Graphics2D g2){
    for(int row = 0; row < gp.maxScreenRow; row++){
        for(int col = 0; col < gp.maxScreenCol; col++){
            int tileNum = map[row][col];                          // du lieu quyet dinh ve cai gi
            g2.drawImage(tiles[tileNum].image,
                         col * gp.tileSize, row * gp.tileSize,    // Bai 3: tru them camera.x / camera.y vao 2 tham so nay
                         gp.tileSize, gp.tileSize, null);
        }
    }
}
```
</details>

<details>
<summary>Bấm để xem — `CollisionChecker.collidedTiles()` (BONUS 2.6)</summary>

```java
public List<Point> collidedTiles(Entity e, double moveX, double moveY){
    List<Point> result = new ArrayList<>();

    int[] box = hitboxAfterMove(e, moveX, moveY);       // DUNG LAI ham chung voi 2.5 (DRY)
    int leftCol   = Math.floorDiv(box[0], gp.tileSize);
    int rightCol  = Math.floorDiv(box[2], gp.tileSize);
    int topRow    = Math.floorDiv(box[1], gp.tileSize);
    int bottomRow = Math.floorDiv(box[3], gp.tileSize);

    for(int row = topRow; row <= bottomRow; row++){
        for(int col = leftCol; col <= rightCol; col++){
            int centerX = col * gp.tileSize + gp.tileSize / 2;
            int centerY = row * gp.tileSize + gp.tileSize / 2;
            if(isSolidAt(centerX, centerY)){
                result.add(new Point(centerX, centerY));   // <-- khac 2.5 dung dong nay
            }
        }
    }
    return result;
}
```

Và phần dùng chung (đặt `private` trong `CollisionChecker`) để 2.5 và 2.6 không lặp code:

```java
private int[] hitboxAfterMove(Entity e, double moveX, double moveY){
    int left   = (int) Math.floor(e.x + e.solidArea.x + moveX);
    int right  = (int) Math.floor(e.x + e.solidArea.x + e.solidArea.width  - 1 + moveX);
    int top    = (int) Math.floor(e.y + e.solidArea.y + moveY);
    int bottom = (int) Math.floor(e.y + e.solidArea.y + e.solidArea.height - 1 + moveY);
    return new int[]{ left, top, right, bottom };
}
```
</details>

<details>
<summary>Bấm để xem — `GamePanel`: hitbox bóng (2.9) và phím F1 (2.10)</summary>

Trong `paintComponent()`, **bên trong** `if(debugMode){ ... }`:

```java
int stepX = (int) Math.round(player.dx * player.speed);
int stepY = (int) Math.round(player.dy * player.speed);
int gx = player.x + stepX + player.solidArea.x;
int gy = player.y + stepY + player.solidArea.y;

g2.setColor(player.collisionOn ? Color.yellow : Color.cyan);
g2.drawRect(gx, gy, player.solidArea.width, player.solidArea.height);   // VIEN, khong fill

// BONUS 2.6: to do cac o dang chan
List<Point> blocked = cChecker.collidedTiles(player, player.dx * player.speed, player.dy * player.speed);
g2.setColor(new Color(255, 0, 0, 90));
for(Point center : blocked){
    g2.fillRect(center.x - tileSize / 2, center.y - tileSize / 2, tileSize, tileSize);
}
```

Trong `update()`, **trước** `keyH.resetOneShotKeys();`:

```java
if(keyH.debugTogglePressed){
    debugMode = !debugMode;
}
```
</details>

> Đây chỉ là **một** cách viết đúng. Miễn harness `0 FAIL` và bạn **giải thích được từng dòng** là đạt.

---

## 11. Xong Bài 2 thì làm gì?

1. Chạy hết mục 8, trả lời 9 câu ở mục 7, chạy `Level2Smoke` tới `0 FAIL` → gửi mình để review.
2. Commit:

```powershell
git add Game/src/main/java/game/CollisionChecker.java Game/src/main/java/tile/TileManager.java `
        Game/src/main/java/entity/Entity.java Game/src/main/java/entity/Player.java `
        Game/src/main/java/game/GamePanel.java Game/src/main/java/game/KeyHandler.java `
        Game/src/main/resources/maps/world01.txt Game/tools/Level2Smoke.java docs/
git commit -m "Bai 2: CollisionChecker + map tu file + di cheo bang vector"
```

3. **Bài 3 (preview) — Camera và bản đồ lớn.** Hiện tại map đúng bằng màn hình (16×12 ô = 768×576 px), nên bạn chưa cần camera.
   Bài 3 sẽ:
   - Mở rộng `world01.txt` thành map lớn (ví dụ 50×50 ô) và thêm `maxWorldCol/Row` (số ô thật của map) **tách khỏi**
     `maxScreenCol/Row` (số ô nhìn thấy được).
   - Đổi `Entity.x, y` (toạ độ màn hình) thành **`worldX, worldY`** (toạ độ trong thế giới) + thêm `camera` để tính
     `screenX = worldX - camera.x`.
   - Và đây là lý do mình đặt tên tham số là `worldX, worldY` ngay từ Bài 2: khi sang Bài 3, `CollisionChecker`
     **không cần sửa một dòng nào** — nó vốn đã làm việc với toạ độ thế giới. Đó là giá trị của việc đặt tên đúng.
4. **Bài 4 (quái)**: `Monster extends Entity` + AI đuổi theo `player`. Cũng chính `cChecker` này sẽ giúp quái biết
   đâu là tường → đó là lý do mình yêu cầu bạn làm Bài 2 thật chắc.



