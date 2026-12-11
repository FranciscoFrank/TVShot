#!/usr/bin/env bash
# Заливає колекції фото для заставки (LN-12.5) у теку застосунку на приставці:
#   /sdcard/Android/data/<pkg>/files/collections/<акцент>/
# Фото не входять в APK: їх описує assets/manifest.tsv, а assets/fetch.sh докачує бракуючі.
# Використання: scripts/push-collections.sh [release|debug]   (за замовчуванням release;
# збірка system має той самий пакет, що й release).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"
ASSETS="$(cd "$SCRIPT_DIR/../assets" && pwd)"

tvshot_resolve_variant "${1:-release}"
tvshot_connect

bash "$ASSETS/fetch.sh"

# Git Bash на Windows переписує /sdcard/... у шлях до Git; вимикаємо це, а локальні теки
# віддаємо adb.exe у вигляді C:/... (cygpath є лише там).
export MSYS_NO_PATHCONV=1
local_path() { if command -v cygpath >/dev/null; then cygpath -m "$1"; else echo "$1"; fi; }

DEST="/sdcard/Android/data/$PKG/files/collections"
for accent in olive moss khaki; do
  count=$(find "$ASSETS/$accent" -maxdepth 1 -name '*.jpg' | wc -l)
  if [[ "$count" -eq 0 ]]; then
    echo "Пропуск $accent: немає фото в assets/$accent." >&2
    continue
  fi
  # Тека акценту замінюється повністю, щоб прибрані з manifest фото не лишались на приставці.
  tvshot_shell rm -rf "$DEST/$accent"
  tvshot_shell mkdir -p "$DEST/$accent"
  adb -s "$TV_HOST" push "$(local_path "$ASSETS/$accent")/." "$DEST/$accent/" >/dev/null
  # Автори для сторінки «Колекція» й підпису на заставці (LN-12.15): id<TAB>автор.
  credits="$(mktemp)"
  awk -F'\t' -v a="$accent" '$1 == a && $4 != "" { print $2 "\t" $4 }' "$ASSETS/manifest.tsv" > "$credits"
  adb -s "$TV_HOST" push "$(local_path "$credits")" "$DEST/$accent/credits.tsv" >/dev/null
  rm -f "$credits"
  echo "$accent: $(tvshot_shell ls "$DEST/$accent" | wc -l) фото"
done
