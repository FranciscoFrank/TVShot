#!/usr/bin/env bash
# Спільні налаштування для scripts/*.sh. Не запускається напряму, лише через source.
# shellcheck disable=SC2034  # PKG, COMPONENT і VARIANT читають скрипти, що підключають файл

# Адреса приставки; можна перевизначити: TV_HOST=10.0.0.5:5555 scripts/mem.sh
TV_HOST="${TV_HOST:-192.168.0.111:5555}"

# tvshot_resolve_variant [release|debug]
# Виставляє VARIANT, PKG і COMPONENT. Клас Activity лишається з базовим пакетом і в debug.
tvshot_resolve_variant() {
  VARIANT="${1:-release}"
  case "$VARIANT" in
    release) PKG="com.tvshot.launcher" ;;
    debug) PKG="com.tvshot.launcher.debug" ;;
    *)
      echo "Помилка: невідомий варіант '$VARIANT'. Очікується release або debug." >&2
      exit 1
      ;;
  esac
  COMPONENT="$PKG/com.tvshot.launcher.MainActivity"
}

# tvshot_connect: підключає adb до приставки й перевіряє, що вона відповідає.
tvshot_connect() {
  adb connect "$TV_HOST" >/dev/null
  if ! adb -s "$TV_HOST" get-state >/dev/null 2>&1; then
    echo "Помилка: приставка $TV_HOST недоступна (перевір мережу та adb tcpip)." >&2
    exit 1
  fi
}

# tvshot_shell <команда...>: виконує adb shell і прибирає \r, яких багато на цій приставці.
tvshot_shell() {
  adb -s "$TV_HOST" shell "$@" | tr -d '\r'
}

# Лаунчер, на який повертаємо екран після замірів. KEYCODE_HOME не годиться: поки на приставці
# два HOME-застосунки без вибору за замовчуванням, він відкриває системний діалог вибору.
TV_RESTORE_HOME="${TV_RESTORE_HOME:-com.droidlogic.mboxlauncher}"

# tvshot_restore_home: виводить на екран стоковий лаунчер (або TV_RESTORE_HOME).
tvshot_restore_home() {
  adb -s "$TV_HOST" shell monkey -p "$TV_RESTORE_HOME" -c android.intent.category.HOME 1 \
    >/dev/null 2>&1 || true
}
