#!/usr/bin/env bash
# Biên dịch và chạy toàn bộ bộ kiểm tra của Parabol Defense mà KHÔNG cần Maven.
#
#   scripts/verify.sh              # biên dịch main + test, chạy mọi lớp kiểm tra
#   scripts/verify.sh CombatCheck  # chỉ chạy những lớp có tên khớp
#
# Vì sao có script này: Game/pom.xml không dùng JUnit/Surefire (xem docs/adr/ADR-0004),
# và trên một số máy Maven không nạp được (classworlds). Script chỉ cần JDK + jar
# Jackson đã có trong ~/.m2. Ảnh do test xuất ra ghi vào thư mục tạm nên repo sạch.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GAME="$ROOT/Game"
OUT="$GAME/target"
FILTER="${1:-}"

case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
  *)                    SEP=':' ;;
esac

# javac/java là chương trình native: đường dẫn kiểu MSYS phải đổi sang dạng native
# (trên Windows, MSYS không tự chuyển tham số của chương trình native).
nat() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

JACKSON="$(find "$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-core" \
             -name 'jackson-core-*.jar' 2>/dev/null | sort | tail -1)"
if [ -z "$JACKSON" ]; then
  echo "! Không thấy jackson-core trong ~/.m2 — chạy 'cd Game && mvn -q dependency:resolve' trước." >&2
  exit 2
fi

N_OUT="$(nat "$OUT")"
N_RES="$(nat "$GAME/src/main/resources")"
N_JAR="$(nat "$JACKSON")"
MAIN_CP="$N_OUT/classes$SEP$N_RES$SEP$N_JAR"
TEST_CP="$N_OUT/test-classes$SEP$MAIN_CP"

WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
N_WORK="$(nat "$WORK")"

echo "== biên dịch src/main/java =="
mkdir -p "$OUT/classes"
find "$(nat "$GAME/src/main/java")" -name '*.java' > "$WORK/main.txt"
javac --release 21 -encoding UTF-8 -nowarn -cp "$N_JAR" -d "$N_OUT/classes" "@$(nat "$WORK/main.txt")" || exit 1

echo "== biên dịch src/test/java =="
mkdir -p "$OUT/test-classes"
find "$(nat "$GAME/src/test/java")" -name '*.java' > "$WORK/test.txt"
javac --release 21 -encoding UTF-8 -nowarn -cp "$MAIN_CP" -d "$N_OUT/test-classes" "@$(nat "$WORK/test.txt")" || exit 1

# Mỗi lớp có main() là một bài kiểm tra. WeaponArtPreview cần cửa sổ thật nên bỏ qua.
SKIP="WeaponArtPreview"
CLASSES=""
while IFS= read -r f; do
  case "$f" in *"$SKIP".java) continue ;; esac
  grep -q "static void main" "$f" || continue
  cls="$(echo "${f#"$GAME/src/test/java/"}" | sed 's|/|.|g; s|\.java$||')"
  if [ -n "$FILTER" ]; then
    case "$cls" in *"$FILTER"*) ;; *) continue ;; esac
  fi
  CLASSES="$CLASSES $cls"
done < <(find "$GAME/src/test/java" -name '*.java' | sort)

if [ -z "$CLASSES" ]; then
  echo "! Không có lớp kiểm tra nào khớp '$FILTER'" >&2
  exit 2
fi

echo "== chạy kiểm tra (ảnh ghi vào $WORK) =="
FAILED=0
for cls in $CLASSES; do
  printf '%-40s' "$cls"
  out="$(java -ea -Djava.awt.headless=true -cp "$TEST_CP" "$cls" "$N_WORK" 2>&1)"
  code=$?
  if [ $code -eq 0 ]; then
    echo "PASS"
  else
    echo "FAIL (exit $code)"
    echo "$out" | tail -12 | sed 's/^/    /'
    FAILED=$((FAILED + 1))
  fi
done

echo
if [ "$FAILED" -eq 0 ]; then
  echo "TẤT CẢ PASS"
else
  echo "$FAILED bài kiểm tra THẤT BẠI"
fi
exit "$FAILED"
