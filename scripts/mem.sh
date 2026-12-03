#!/usr/bin/env bash
# Показує пам'ять (PSS) лаунчера на приставці з dumpsys meminfo.
# Використання: scripts/mem.sh [release|debug]   (за замовчуванням release)
# Ліміт 40 МБ (CLAUDE.md, розділ 6) стосується release-збірки. Для debug число лише для довідки.
# Виходить з кодом 1, якщо PSS перевищує 40 МБ або застосунок не запущено.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

BUDGET_KB=$((40 * 1024))

tvshot_resolve_variant "${1:-release}"
tvshot_connect

# Рядок підсумку таблиці виду "        TOTAL    16346 ...": PSS у другій колонці.
# Рядки "TOTAL:" (App Summary) і "TOTAL SWAP" не збігаються з шаблоном.
pss_kb="$(tvshot_shell dumpsys meminfo "$PKG" | awk '/^ *TOTAL +[0-9]/ && !seen { print $2; seen = 1 }')"

if [[ -z "$pss_kb" ]]; then
  echo "Застосунок $PKG не запущено. Спершу запусти його: adb -s $TV_HOST shell am start -n $COMPONENT" >&2
  exit 1
fi

pss_mb="$(awk -v kb="$pss_kb" 'BEGIN { printf "%.1f", kb / 1024 }')"

if (( pss_kb > BUDGET_KB )); then
  echo "PSS: ${pss_mb} МБ (ліміт 40 МБ) — ПЕРЕВИЩЕНО"
  status=1
else
  echo "PSS: ${pss_mb} МБ (ліміт 40 МБ) — OK"
  status=0
fi

if [[ "$VARIANT" == "debug" ]]; then
  echo "Примітка: ліміт бюджету діє для release-збірки; debug-збірка показана для довідки."
  status=0
fi

exit "$status"
