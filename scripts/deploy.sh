#!/usr/bin/env bash
# Збирає APK, встановлює його на приставку та запускає лаунчер.
# Використання: scripts/deploy.sh [release|debug]   (за замовчуванням release)
# TV_HOST — адреса приставки (за замовчуванням 192.168.0.111:5555).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

tvshot_resolve_variant "${1:-release}"

# На Windows Gradle потребує JDK: беремо JBR з Android Studio, якщо JAVA_HOME не задано.
JBR_WIN="/c/Program Files/Android/Android Studio/jbr"
if [[ -z "${JAVA_HOME:-}" && -d "$JBR_WIN" ]]; then
  export JAVA_HOME="$JBR_WIN"
fi

cd "$REPO_ROOT"

case "$VARIANT" in
  release) GRADLE_TASK="assembleRelease" ;;
  debug) GRADLE_TASK="assembleDebug" ;;
esac

echo "==> ./gradlew $GRADLE_TASK"
./gradlew "$GRADLE_TASK"

APK="app/build/outputs/apk/$VARIANT/app-$VARIANT.apk"
if [[ ! -f "$APK" ]]; then
  echo "Помилка: APK не знайдено: $APK" >&2
  exit 1
fi

tvshot_connect

echo "==> Встановлення на $TV_HOST"
out="$(adb -s "$TV_HOST" install -r "$APK" 2>&1 | tr -d '\r')" || true
echo "$out"
if ! grep -q '^Success' <<<"$out"; then
  echo "Помилка: встановлення не вдалося." >&2
  exit 1
fi

echo "==> Запуск $COMPONENT"
out="$(tvshot_shell am start -n "$COMPONENT" 2>&1)" || true
echo "$out"
if grep -q '^Error' <<<"$out"; then
  echo "Помилка: лаунчер не запустився." >&2
  exit 1
fi
