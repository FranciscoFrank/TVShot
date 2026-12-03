#!/usr/bin/env bash
# Вимірює холодний старт лаунчера (бюджет 1500 мс, CLAUDE.md, розділ 6).
# Використання: scripts/start-time.sh [release|debug] [кількість запусків, за замовчуванням 5]
# Кожен запуск холодний: поверх лаунчера відкривається Налаштування, процес зупиняється
# через force-stop, далі старт. Для значення береться WaitTime; TotalTime на Android 6 завищений.
# Наприкінці на екран повертається стоковий лаунчер (TV_RESTORE_HOME). Виходить з кодом 1, якщо медіана > 1500 мс.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

BUDGET_MS=1500

tvshot_resolve_variant "${1:-release}"
RUNS="${2:-5}"
if ! [[ "$RUNS" =~ ^[1-9][0-9]*$ ]]; then
  echo "Помилка: кількість запусків має бути додатним цілим числом, а не '$RUNS'." >&2
  exit 1
fi

tvshot_connect

# Незалежно від результату повертаємо на екран стоковий лаунчер.
trap tvshot_restore_home EXIT

waits=()
inflated=0
for ((i = 1; i <= RUNS; i++)); do
  # Інакше після force-stop система одразу перезапускає лаунчер як HOME, і старт не холодний.
  tvshot_shell am start -W -a android.settings.SETTINGS >/dev/null
  tvshot_shell am force-stop "$PKG" >/dev/null
  sleep 2

  out="$(tvshot_shell am start -W -n "$COMPONENT")"
  status="$(awk -F': *' '/^Status:/ { print $2; exit }' <<<"$out")"
  wait_ms="$(awk -F': *' '/^WaitTime:/ { print $2; exit }' <<<"$out")"
  total_ms="$(awk -F': *' '/^TotalTime:/ { print $2; exit }' <<<"$out")"

  if [[ "$status" != "ok" ]] || ! [[ "$wait_ms" =~ ^[0-9]+$ ]] || ! [[ "$total_ms" =~ ^[0-9]+$ ]]; then
    echo "Помилка: не вдалося розібрати вивід am start (запуск $i):" >&2
    echo "$out" >&2
    exit 1
  fi

  if (( total_ms > 2 * wait_ms )); then
    inflated=1
  fi
  waits+=("$wait_ms")
  printf 'Запуск %d: WaitTime %s мс, TotalTime %s мс\n' "$i" "$wait_ms" "$total_ms"
done

sorted=()
while IFS= read -r v; do
  sorted+=("$v")
done < <(printf '%s\n' "${waits[@]}" | sort -n)

n=${#sorted[@]}
mid=$((n / 2))
if (( n % 2 == 1 )); then
  median=${sorted[mid]}
else
  median=$(( (sorted[mid - 1] + sorted[mid]) / 2 ))
fi

echo "Мінімум: ${sorted[0]} мс"
echo "Медіана: $median мс (бюджет $BUDGET_MS мс)"
echo "Максимум: ${sorted[n - 1]} мс"

if (( inflated == 1 )); then
  echo "Примітка: TotalTime більший за 2×WaitTime; на Android 6 він завищений, тому береться WaitTime."
fi

if (( median > BUDGET_MS )); then
  echo "Холодний старт ПЕРЕВИЩУЄ бюджет."
  exit 1
fi
echo "Холодний старт у межах бюджету."
