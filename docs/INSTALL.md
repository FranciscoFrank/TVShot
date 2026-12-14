# Встановлення TV-Shot на приставку MXQ Pro

Інструкція для власника й для всіх, хто перевстановлює приставку. Усі команди виконуються
в Git Bash (на Windows) або в будь-якому POSIX-шеллі з кореня репозиторію.

Пов'язані документи: [`CLAUDE.md`](../CLAUDE.md) (правила проєкту), [`TASKS.md`](TASKS.md),
[`PACKAGES.md`](PACKAGES.md) (аудит стокових пакетів, LN-28.1).

---

## 1. Що потрібно

| Що | Навіщо |
|---|---|
| **ADB** (Android platform-tools) у `PATH` | встановлення й керування приставкою |
| **JDK 17+**: на Windows підходить JBR з Android Studio | збірка Gradle |
| **Платформний ключ** (`.p12`, AOSP test-keys) | лише для збірки `system`; **ніколи не комітиться** |
| Приставка в мережі, ADB по мережі ввімкнено | типова адреса `192.168.0.241:5555` (Ethernet) |

JDK для Gradle:

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
```

(`scripts/deploy.sh` підставляє цей шлях сам, якщо `JAVA_HOME` не задано.)

Ключ для збірки `system` прописується локально в `local.properties` (файл не в git):

```properties
tvshot.platformKeystore=C:/шлях/до/platform.p12
```

Пароль і alias за замовчуванням: `android` і `platform`. Якщо інші, додай
`tvshot.platformKeystorePassword` та `tvshot.platformKeyAlias`. Без ключа збірка `system`
лишається непідписаною й не встановиться.

Адреса приставки задається змінною `TV_HOST`:

```bash
export MSYS_NO_PATHCONV=1                  # у Git Bash, щоб шляхи на кшталт /sdcard не псувалися
export TV_HOST=192.168.0.111:5555          # якщо приставка на іншій адресі (наприклад, по Wi-Fi)
```

---

## 2. Три збірки

| Збірка | Gradle-задача | applicationId | Підпис | Для чого |
|---|---|---|---|---|
| `debug` | `assembleDebug` | `com.tvshot.launcher.debug` | debug-ключ | розробка; без R8, важча в рази, бюджет на ній не міряється |
| `release` | `assembleRelease` | `com.tvshot.launcher` | поки debug-ключ (release-підпис: LN-17.1) | заміри бюджету (CLAUDE.md §6), перевірка без системних прав |
| `system` | `assembleSystem` | `com.tvshot.launcher` | **платформний ключ** AOSP test-keys | **робоча збірка на приставці** |

Файли після збірки:

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/apk/system/app-system.apk`

**Чому на приставці стоїть `system`.** Прошивка підписана публічним ключем AOSP test-keys, а
збірка `system` підписана тим самим. Через збіг підпису лаунчер отримує дозволи, яких
звичайний застосунок не має:

- `WRITE_SECURE_SETTINGS` і `WRITE_SETTINGS`: вибір нашої заставки системною й поле
  «Вмикати через» (`screen_off_timeout`);
- `droidlogic.permission.SYSTEM_CONTROL`: сервіс Amlogic `system_control`, через який
  перемикається governor процесора на `interactive` («Швидкий відгук процесора», LN-14.6);
- можливість вимикати стокові застосунки зі сторінки «Стокові застосунки» (LN-28.5).

`release` і `debug` мають інший підпис, тож **поверх `system` вони не встановляться** (і навпаки),
див. розділ 7. `debug` має інший `applicationId`, тому може стояти поруч.

---

## 3. Встановлення й оновлення

### Швидкий шлях (release або debug)

```bash
scripts/deploy.sh            # release
scripts/deploy.sh debug      # debug
```

Скрипт збирає APK, підключається до `TV_HOST`, робить `adb install -r` і запускає
`MainActivity`. Збірки `system` скрипт **не підтримує** (приймає лише `release` і `debug`).

### Збірка `system` вручну

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew assembleSystem

adb connect 192.168.0.241:5555
adb -s 192.168.0.241:5555 install -r app/build/outputs/apk/system/app-system.apk
adb -s 192.168.0.241:5555 shell am start -n com.tvshot.launcher/com.tvshot.launcher.MainActivity
```

`install -r` зберігає дані, якщо підпис той самий: звичайне оновлення `system` поверх `system`
не стирає налаштувань.

### Wi-Fi повільний

Wi-Fi приставки (SSV6051, лише 2,4 ГГц) віддає близько **0,2 МБ/с**, тож APK встановлюється
довго, а `adb install` може обірватися. Користуйся Ethernet (Wi-Fi вимикається, коли кабель
підключено). Якщо без Wi-Fi ніяк, дай установці час і не переривай її.

### Перші дії після встановлення

1. На екрані Медіа підтверди запит `READ_EXTERNAL_STORAGE` (рантайм-дозвіл, Android 6).
2. Зроби TV-Shot головним екраном (розділ 4).
3. Видай дозволи й перевір: `adb -s $TV_HOST shell dumpsys package com.tvshot.launcher | grep -E "WRITE_SECURE|SYSTEM_CONTROL"`.
   Для `system` вони мають бути `granted=true`.

---

## 4. TV-Shot як домашній екран (HOME)

**Стан на 2026-12-12:** `com.droidlogic.mboxlauncher` вимкнено (`su -c 'pm disable …'`), TV-Shot —
єдиний HOME. `com.android.launcher` на цій прошивці не має категорії `HOME`, тож запасним
домашнім екраном він не є. Якщо TV-Shot не стартує, поверни стоковий з ПК:
`adb -s $TV_HOST shell "su -c 'pm enable com.droidlogic.mboxlauncher'"`.

Коли на приставці два HOME-застосунки (стоковий і TV-Shot) без вибору за замовчуванням, кнопка
Home на пульті відкриває системний діалог вибору.

### Через діалог Android 6

1. Натисни **Home** на пульті. З'явиться діалог «Завершити дію за допомогою».
2. Вибери **TV-Shot**.
3. Обери **«Завжди»** (а не «Лише цього разу»). Після цього Home веде в TV-Shot.

### Через налаштування

- В самому TV-Shot: Налаштування → пункт вибору домашнього екрана. Він відкриває системний
  `Settings.ACTION_HOME_SETTINGS`.
- Або з ПК:

```bash
adb -s $TV_HOST shell am start -a android.settings.HOME_SETTINGS
```

Якщо обробника немає, відкрий загальні налаштування (`android.settings.SETTINGS`) і пошукай
розділ «Головний екран» (назва залежить від прошивки).

### Чого не можна

- **Не надсилай `KEYCODE_HOME` у скриптованих тестах і замірах**, поки на приставці два HOME
  без вибору за замовчуванням: замість переходу додому відкриється діалог вибору, і скрипт
  зависне на ньому. Для повернення на стоковий лаунчер у скриптах використовується
  `tvshot_restore_home` з `scripts/common.sh` (команда `monkey ... -c android.intent.category.HOME`).
- **Не вимикай і не видаляй `com.android.launcher`.** На цій прошивці він не HOME (без категорії
  `HOME`), але лишається системним пакетом, якого ми не чіпаємо (розділ 8). Те саме стосується системних пакетів, яких не торкається `docs/PACKAGES.md`.

---

## 5. Наш плеєр для відео й аудіо (LN-10.8)

TV-Shot має власний плеєр, який реєструється обробником `VIEW` для `video/*` і `audio/*`
(`file://`, `content://`, а також `http(s)` потоки). Пріоритет вищий за стокові плеєри.

1. Відкрий відео чи музику з іншого застосунку (файловий менеджер, Медіацентр/DLNA).
2. У діалозі «Відкрити за допомогою» вибери **TV-Shot**.
3. Натисни **«Завжди»**, щоб запам'ятати вибір окремо для відео й окремо для аудіо
   (діалог з'являється для кожного типу окремо).

Скинути вибір за замовчуванням:

- На приставці: Налаштування → Застосунки → **TV-Shot** → «Запуск за замовчуванням» →
  **«Очистити налаштування за замовчуванням»**. Те саме можна зробити в застосунку, якого
  стосувався вибір (наприклад, стоковий відеоплеєр), якщо він був типовим.

Після скидання наступне відкриття файлу знову покаже діалог вибору.

---

## 6. Стокові застосунки: вимкнення й повернення

**Через `adb shell` вимкнути пакети не вийде.** На цій збірці (Android 6, `adb` працює як
uid 2000) команда

```bash
adb -s $TV_HOST shell pm disable-user --user 0 <пакет>
```

закінчується `SecurityException` (немає права на зміну стану компонента). Тому
скрипти й ручні команди пакети **не вимикають**.

**План (LN-28.5, LN-10.9):** вимикати замінені стокові пакети зі сторінки лаунчера
**«Стокові застосунки»**. Це працює лише в збірці `system` (платформний підпис), лише за
рішенням власника з аудиту [`PACKAGES.md`](PACKAGES.md). `com.android.launcher` на цій сторінці
не вимикається ніколи.

### Як повернути вимкнений пакет

1. **Через TV-Shot (основний шлях):** Налаштування → «Стокові застосунки» (видно лише в
   «Розширеному» режимі) → перемкни пакет назад. Вимкнені пакети лишаються в списку саме для цього.
2. **Через ADB (спробуй, але найімовірніше теж буде відмовлено):**

```bash
adb -s $TV_HOST shell pm enable <пакет>
```

   Якщо видає `SecurityException`, використай шлях 1.

   На цій прошивці є `su` (`/system/xbin/su`), тож надійний шлях через ADB:
   `adb -s $TV_HOST shell "su -c 'pm enable <пакет>'"`.

**Стан на 2026-12-12 (рішення власника):** вимкнені `com.android.music`,
`com.droidlogic.videoplayer`, `com.android.gallery3d`, `com.droidlogic.FileBrower`,
`com.droidlogic.appinstall`, `com.android.browser`, `com.droidlogic.PPPoE`,
`com.droidlogic.otaupgrade`, `com.thirdparty.superuser`. Лишається ввімкненим
`com.droidlogic.imageplayer` (до того, як наш переглядач обробляє `image/*`, LN-10.10).

**Вікно «Нове сховище» вимкнено (2026-12-15, запит власника).** Коли флешка монтується, TvSettings
сам відкривав `NewStorageActivity` поверх лаунчера (і при старті приставки з уже вставленою
флешкою). Запускає його приймач `NewStorageActivity$DiskReceiver`; вимкнено лише цей компонент,
сторінки сховища в налаштуваннях працюють. Про флешку повідомляє лаунчер. Повернути:
`adb -s $TV_HOST shell "su -c 'pm enable com.android.tv.settings/.device.storage.NewStorageActivity\$DiskReceiver'"`.

**Superuser вимкнено, але не видаляти (2026-12-12):** `su` пускає `shell` і системні uid без
застосунку, тож ADB-шлях `su -c` працює й з вимкненим Superuser. Але `su` перевіряє теку
`/data/data/com.thirdparty.superuser`: без неї відмовляє навіть `shell` (перевірено). Видалення
APK зітре теку при перезавантаженні, і root зникне без відкату. Повернути: `su -c 'pm enable
com.thirdparty.superuser'` або «Стокові застосунки» в TV-Shot.

**Media Center видалено (2026-12-12, рішення власника):** `/system/priv-app/DLNA` (DLNA/AirPlay
Hpplay з телеметрією й рекламою, TV-Shot його не використовує). Копія:
`TVShot-backup/packages-20261212/DLNA/` на ПК власника. Повернути:

```bash
adb -s $TV_HOST push DLNA /sdcard/DLNA
adb -s $TV_HOST shell "su -c 'mount -o remount,rw /system && cp -r /sdcard/DLNA /system/priv-app/ && chmod 755 /system/priv-app/DLNA /system/priv-app/DLNA/lib /system/priv-app/DLNA/lib/arm && chmod 644 /system/priv-app/DLNA/DLNA.apk /system/priv-app/DLNA/lib/arm/* && mount -o remount,ro /system'"
adb -s $TV_HOST reboot
```

**Google вимкнено (2026-12-12, рішення власника):** `com.google.android.gms`, `com.android.vending`
(Play Маркет без GMS не працює), `com.google.android.gsf`, `gsf.login`, `partnersetup`,
`syncadapters.calendar`, `syncadapters.contacts`, `onetimeinitializer`, `feedback`,
`backuptransport`, `tag`. Доступна пам'ять зросла з ~210 до ~465 МБ. TV-Shot GMS не
використовує. Застосунки ставляться APK-файлом (Медіа → Файли, «Розширений» режим); SmartTube
працює без GMS. Chrome видалено (`pm uninstall`), sweet.tv на приставці вже не було. Повернути
Google: `su -c 'pm enable <пакет>'` для кожного пакета зі списку, почати з `gsf` і `gms`.
3. **Якщо TV-Shot недоступний** (не стартує, видалений): запусти запасний лаунчер
   (розділ 8), відкрий Налаштування → Застосунки, знайди пакет (якщо прошивка показує вимкнені) →
   «Увімкнути». На цій прошивці не перевірено.
4. **Останній засіб:** повернення прошивки Amlogic через USB Burning Tool (стирає все).

Список того, що вимкнено, дивись так (тільки читання):

```bash
adb -s $TV_HOST shell pm list packages -d
```

Лише читання безпечне; нічого на приставці не змінюється.

---

## 7. Відкат

### Повернути MboxLauncher як HOME

1. Налаштування → пункт вибору домашнього екрана (або
   `adb -s $TV_HOST shell am start -a android.settings.HOME_SETTINGS`).
2. Вибери **MboxLauncher** і підтверди «Завжди».
3. Якщо вибір не відкривається: Налаштування → Застосунки → **TV-Shot** →
   «Запуск за замовчуванням» → «Очистити налаштування за замовчуванням». Наступне натискання
   Home знову покаже діалог вибору.

Поки екран не повернуто, стоковий лаунчер можна просто запустити:

```bash
adb -s $TV_HOST shell monkey -p com.droidlogic.mboxlauncher -c android.intent.category.HOME 1
```

### Видалити або знизити версію TV-Shot

```bash
# Видалити (стираються й дані застосунку):
adb -s $TV_HOST uninstall com.tvshot.launcher

# Знизити версію тим самим підписом: спершу видалити, потім встановити потрібний APK
# (adb install -r не дозволяє знизити versionCode; -d працює лише для debuggable-збірок).
adb -s $TV_HOST install app-system.apk
```

### Що буде з налаштуваннями й даними

- Налаштування лаунчера (DataStore: тема, акцент, режим, «Головне», PIN, заставка тощо)
  лежать у приватному сховищі застосунку. **Звичайне оновлення (`install -r` з тим самим
  підписом) їх зберігає. Видалення стирає все.**
- Зміна підпису (`release`/`debug` ↔ `system`) вимагає видалення, а отже втрати даних.
  **Перед видаленням зроби резервну копію** (LN-16): Налаштування → «Резервна копія» →
  експорт у JSON на USB-флешку (налаштування й макет «Головного»). Після встановлення
  імпортуй копію (з переглядом змін; перевіряється версія схеми) і задай PIN заново.
- `READ_EXTERNAL_STORAGE` після перевстановлення запитується заново на екрані Медіа.
- Позиції перегляду й PIN — частина даних застосунку. PIN у копію **не потрапляє ніколи**
  (у схемі копії для нього немає поля): після імпорту задай його заново.
- Вимкнені стокові пакети (розділ 6) **не повертаються видаленням TV-Shot**: спершу увімкни
  їх, потім видаляй лаунчер.

Порядок для безпечної заміни TV-Shot на іншу збірку:

1. Експорт резервної копії на флешку (і скопіюй її на ПК).
2. Увімкни вимкнені стокові пакети, якщо вони потрібні без TV-Shot.
3. Поверни MboxLauncher як HOME (вище).
4. `adb uninstall com.tvshot.launcher`, потім `adb install` нової збірки.
5. Вибери TV-Shot домашнім екраном (розділ 4), імпортуй копію.

---

## 8. Якщо щось пішло не так

### Приставка «не реагує»

Імовірно, вона просто заснула (екран вимкнено). Розбуди командою:

```bash
adb -s $TV_HOST shell input keyevent 224    # KEYCODE_WAKEUP
```

Якщо ADB теж недоступний, перевір кабель Ethernet і `adb connect $TV_HOST`.
Приставка може засинати швидко: час визначає `screen_off_timeout`. У TV-Shot він
змінюється полем **«Вмикати через»** в налаштуваннях заставки (потрібна збірка `system`;
інакше значення лише показується). Прочитати поточне значення:

```bash
adb -s $TV_HOST shell settings get system screen_off_timeout
```

### Лаунчер впав або не стартує

- Система сама перезапускає HOME-процес. Якщо він знову падає, запасний лаунчер
  `com.android.launcher` рятує: тому його **не вимикають**.
- Запусти стоковий лаунчер вручну (команда `monkey` з розділу 7) і подивись лог.
- Перевстанови останню робочу збірку (розділ 3).

### Особливості Android 6 для команд

- `pidof` у toybox зламаний (повертає **всі** PID). PID береться з `ps`:

```bash
adb -s $TV_HOST shell ps | grep 'com.tvshot.launcher$' | awk '{print $2}'
```

- `logcat --pid` ще не існує. Лог лаунчера фільтрують за PID через `grep -F`:

```bash
adb -s $TV_HOST logcat | grep -F "$(adb -s $TV_HOST shell ps | grep 'com.tvshot.launcher$' | awk '{print $2}')"
```

- Після `am force-stop` лаунчера система одразу перезапускає його як HOME, тож старт уже
  не холодний. Для холодного старту спершу відкрий інший екран
  (`am start -W -a android.settings.SETTINGS`), потім `force-stop`, потім запуск.
- У Git Bash став `export MSYS_NO_PATHCONV=1`, інакше шляхи на кшталт `/sdcard` перетворюються
  на шляхи Windows.
- Вивід `adb shell` містить `\r`; у скриптах прибирай його (`tr -d '\r'`).

### Корисні скрипти

| Скрипт | Що робить |
|---|---|
| `scripts/deploy.sh [release\|debug]` | збирає, встановлює, запускає |
| `scripts/mem.sh` | PSS застосунку (`dumpsys meminfo`) |
| `scripts/start-time.sh` | заміряє холодний старт |
| `scripts/common.sh` | спільні налаштування (`TV_HOST`, `tvshot_restore_home`), через `source` |
