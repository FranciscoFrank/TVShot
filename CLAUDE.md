# TV-Shot — лаунчер для MXQ Pro

Власний домашній екран (launcher) для TV-приставки MXQ Pro на Jetpack Compose. Він замінює
стоковий MboxLauncher і збирає в одному місці все, чим користуються вдома: застосунки,
медіа з USB/SD, трансляцію, налаштування лаунчера й Android.

Приставкою користуються **різні люди, не лише розробник**. Тому стандартна поведінка має бути
зрозумілою без пояснень, а технічні речі (рядок стану, редагування, PIN) ховаються в
«Розширеному» режимі.

- Задачі та фази: [`docs/TASKS.md`](docs/TASKS.md)
- Макет (канва з трьома екранами): https://claude.ai/artifact/LpJp6rGHJgEAuH8TTtyWvH
  (локальна копія артбордів: [`docs/design/`](docs/design/))
- Пакет і `applicationId`: `com.tvshot.launcher`

---

## 1. Цільовий пристрій (перевірено через ADB)

| | |
|---|---|
| SoC | Amlogic S905X (`gxl`, плата `p212`), 4× Cortex-A53 до 1,5 ГГц, GPU Mali-450 |
| ОС | **Android 6.0.1, API 23**, збірка `userdebug`/`test-keys`, патч безпеки 2016-08-01 |
| ABI | **тільки `armeabi-v7a`** — 32-бітний userspace, arm64-бібліотеки не встановляться |
| RAM | 1 ГБ (система бачить 818 МБ), у звичайному стані вільно ~290 МБ, zram 484 МБ |
| Сховище | 8 ГБ NAND, `/data` 4,6 ГБ |
| Мережа | Ethernet; Wi-Fi SSV6051 (лише 2,4 ГГц, слабкий) |
| Екран | 1920×1080, density 240 (`hdpi`) |
| Пульт | ІЧ, D-pad + OK + Back + Menu + Home. Сенсорного екрана немає |
| WebView | 44 (2015) — **не використовувати WebView взагалі** |

На приставці також: YouTube (SmartTube), sweet.tv, Netflix, Chrome, AirScreen, системні
Miracast і DLNA від `droidlogic`. Стоковий лаунчер: `com.droidlogic.mboxlauncher`. Запасний
лаунчер `com.android.launcher` **не вимикати ніколи**: він рятує, якщо наш упаде.

## 2. Стек

- Kotlin, Jetpack Compose (**без Material / Material3**: лише `foundation`, `ui`, `animation`,
  `runtime`). Компоненти власні, див. розділ 4.
- `minSdk 23`, `targetSdk`/`compileSdk` — актуальні стабільні. `abiFilters "armeabi-v7a"`.
- `coreLibraryDesugaring` увімкнено (для `java.time` на API 23).
- Стан: `ViewModel` + `StateFlow`, Coroutines. DI ручний (без Hilt/Koin).
- Зберігання налаштувань: DataStore (Preferences). Позиції перегляду: Room або DataStore Proto
  (рішення в LN-10).
- Відтворення: Media3 ExoPlayer + MediaSession.
- Мережа (лише погода): `HttpURLConnection` + `kotlinx.serialization`. Без OkHttp/Retrofit, поки
  не знадобиться.
- Навігація: власний sealed-стек екранів + `BackHandler`, без navigation-compose.
- Зображення: власний легкий завантажувач (іконки й банери з `PackageManager`, мініатюри з
  `ThumbnailUtils`/`MediaMetadataRetriever`) + `LruCache`. Без Coil/Glide.

**Правило залежностей:** перед додаванням бібліотеки перевір її `minSdk` (≤ 23), розмір і чи
не тягне вона Material. Версії фіксуються у `gradle/libs.versions.toml`. Якщо нова версія
Compose чи AndroidX підніме `minSdk` вище 23, лишаємося на останній сумісній.

## 3. Архітектура

Один Gradle-модуль `app`, поділ за пакетами:

```
app/src/main/java/com/tvshot/launcher/
  core/design      токени, типографіка, компоненти фокуса
  core/system      sysinfo (/proc, StatFs, thermal), мережа, сховища, props
  core/data        DataStore, репозиторії (застосунки, налаштування, позиції)
  feature/home     головний екран
  feature/settings об'єднані налаштування
  feature/media    браузер файлів
  feature/player   плеєр відео й музики
  feature/cast     трансляція
  feature/lock     режими й PIN
  MainActivity.kt  єдина Activity (HOME)
```

- Одна Activity з `launchMode="singleTask"`, `HOME` + `DEFAULT` + `LAUNCHER` у intent-filter.
- Список застосунків: `queryIntentActivities` для `CATEGORY_LAUNCHER` **і**
  `CATEGORY_LEANBACK_LAUNCHER`, дедуплікація за пакетом. Банер (`loadBanner`) має пріоритет
  над іконкою.
- Оновлення списку через `BroadcastReceiver` на `PACKAGE_ADDED/REMOVED/CHANGED`.
- Жодної роботи, поки екран невидимий: опитування `/proc`, годинник і погода прив'язані до
  `Lifecycle.STARTED`.

## 4. Дизайн-система

### Кольори (палітра власника — нові відтінки лише похідні від неї)

| Токен | Hex | Де |
|---|---|---|
| `cream` | `#EBEBD8` | фон |
| `surface` | `#F3F3E6` | плитки, картки |
| `surfaceMuted` | `#DCE0C6` | підкладки іконок, сегменти |
| `outline` | `#D9DBC4` | рамки, роздільники |
| `sage` | `#9BA685` | кільце фокуса, акценти, лише великі елементи |
| `olive` | `#637545` | заповнення прогресу, перемикачі, великий текст |
| `oliveDark` | `#455230` | основний текст, фокусовані плитки |
| `textMuted` | `#55663A` | дрібний вторинний текст (контраст 5,2:1 на `cream`) |
| `onDark` | `#EBEBD8` / `#C9D0B5` | текст на `oliveDark` (основний / вторинний) |
| `deep` | `#2E3820` | текст на `sage` |

`#637545` на `cream` дає лише 4,2:1, тож він годиться тільки для тексту від 24 px.

### Шрифти

- **Fixel** (Text: 400/500/600; Display: 300/600) — заголовки й підписи. OFL, `github.com/macpaw/Fixel`.
- **IBM Plex Mono** (400/500/600) — числа, метадані, мітки секцій. OFL.
- Усі `TextStyle` мають `LineHeightStyle(Alignment.Center, Trim.Both)` і
  `PlatformTextStyle(includeFontPadding = false)`. Без цього значок, підпис і значення в одному
  рядку не центруються оптично (на макеті це вже виправлено).

| Стиль | Шрифт | Розмір |
|---|---|---|
| `clock` | Fixel Display 300 | 64 sp |
| `titleL` | Fixel Display 600 | 32–34 sp |
| `title` | Fixel 500 | 22 sp |
| `body` | Fixel 400 | 18–20 sp |
| `meta` | Plex Mono 400 | 15–16 sp |
| `label` | Plex Mono 500, tracking 1,5 | 15–16 sp, ВЕРХНІЙ РЕГІСТР |
| `metric` | Plex Mono 600 | 22 sp |

### Форми й відступи

- Радіуси: великі плитки 28, малі 22, рядки налаштувань 22, чипи 14–28 (pill), кнопки-кола 32.
- Безпечна зона екрана: 56 dp зверху й знизу, 72 dp з боків. Шкала відступів: 4 / 8 / 14 / 18 / 24 / 40.
- У стопці «назва + підпис» відстань між рядками 14 dp на великих плитках і 10 dp в інших місцях.
- Роздільники: 2 dp, `outline`. Між сайдбаром і контентом завжди є вертикальний роздільник.

### Стан фокуса (єдиний для всього)

- `scale 1.0 → 1.06` для плиток (1.05 для карток медіа) + кільце `sage` 3 dp з відступом 6 dp
  + фон `oliveDark` + м'яка тінь.
- Тривалість 150 мс, `FastOutSlowInEasing`. Анімувати **лише** через `graphicsLayer`
  (scale, alpha). Анімації розмірів і відступів, що викликають перерахунок layout, заборонені.
- Режими анімацій: «Повні» / «Легкі» (за замовчуванням) / «Вимкнені». У режимі «Вимкнені»
  фокус показується кільцем без масштабу.

### Фон

Статичні візерунки (кільця, точкова сітка, хвиляста лінія, хрестики) малюються **один раз**
у `Canvas` у порожніх зонах, без анімацій. Їх можна вимкнути в налаштуваннях. Живих і
відео-шпалер не буде.

## 5. D-pad і фокус

- Кожен екран має явний стартовий фокус; після повернення фокус стає на попередній елемент.
- ↑ з першого ряду плиток веде у верхню панель (мережа → USB → налаштування). Рядок стану
  не фокусується.
- Довге OK на плитці відкриває меню дій. Back закриває меню чи екран, але на головному
  екрані нічого не робить: це HOME.
- Внизу завжди є підказка кнопок для елемента у фокусі (LN-4).
- Кожен інтерактивний елемент має `contentDescription`. Фокус має бути видимим на будь-якому фоні.

## 6. Бюджет продуктивності (обов'язковий)

| Метрика | Ліміт | Як міряти |
|---|---|---|
| PSS головного екрана в спокої | ≤ 40 МБ | `adb shell dumpsys meminfo <pkg>` → `TOTAL` |
| Холодний старт | ≤ 1,5 с | `adb shell am start -W -n <pkg>/.MainActivity` → `TotalTime` |
| Кадр під час руху фокуса | без пропусків | `adb shell dumpsys gfxinfo <pkg>` |
| APK (release) | ≤ 8 МБ | розмір після R8 |

- Банери й мініатюри декодуються під розмір плитки (`inSampleSize`); `RGB_565`, якщо прозорість
  не потрібна; `LruCache` з лімітом ~8 МБ.
- Опитування `/proc` раз на 2 с, годинник раз на хвилину (через `ACTION_TIME_TICK`).
- Ключі в `LazyRow`/`LazyVerticalGrid`; стабільні моделі (`@Immutable`), лямбди без захоплення
  змінного стану.
- Якщо задача погіршує будь-яку метрику з таблиці, це треба вказати в описі коміту чи PR.

## 7. Підводні камені API 23

- Runtime-дозволи вже є: `READ_EXTERNAL_STORAGE` запитується в рантаймі (на D-pad діалог
  працює).
- `registerDefaultNetworkCallback` з'явився лише в API 24: використовуємо
  `registerNetworkCallback(NetworkRequest)`.
- `java.time` недоступний без desugaring, він увімкнений.
- Watch Next / TvProvider (API 26+) відсутні, тож «Продовжити перегляд» лише для власного
  плеєра.
- Програмно вимкнути USB-накопичувач без системного підпису не можна. «Безпечне вилучення»
  відкриває системний екран сховища.
- `Settings.Global` писати не можна без `WRITE_SECURE_SETTINGS`, тож ADB, роздільна здатність тощо
  лише показуються, а змінюються через Intent у TvSettings.
- Перевіряти, чи кожен `Settings.ACTION_*` має обробник (`resolveActivity`); фолбек —
  `Settings.ACTION_SETTINGS`.
- `StorageManager.getStorageVolumes()` з'явився лише в API 24. Томи USB/SD на API 23 беремо з
  `getExternalFilesDirs` + `/proc/mounts` (або рефлексією `getVolumeList`).
- Android 6 не довіряє кореню Let's Encrypt ISRG Root X1, а `network_security_config` є лише
  з API 24. Для HTTPS (погода) потрібен власний `TrustManager` з корінням у ресурсах.

## 8. Робочий процес

1. Візьми наступну незакриту підзадачу з `docs/TASKS.md` (LN-x.y), не перестрибуючи залежності.
2. Гілка на задачу верхнього рівня: `ln-<x>-<коротка-назва>` (наприклад, `ln-2-home`).
   Злиття в `main` через PR, коли закриті всі підзадачі LN-x.
3. Кожна підзадача — щонайменше один коміт. У тому ж коміті став `[x]` у `docs/TASKS.md`.
4. Перед комітом: `./gradlew lint testDebugUnitTest assembleDebug` без помилок.
5. Якщо задача стосується UI, перевір її на приставці (розділ 9) і заміряй бюджет із розділу 6.
6. Якщо по ходу з'являється нова робота, додай підзадачу в `TASKS.md` окремим комітом `docs:`
   і не роби її мовчки.

### Коміти — Conventional Commits

```
<type>(<scope>): <що змінилося, наказовий спосіб, англійською, ≤ 72 символи>

<навіщо й що важливо знати — 1–4 рядки, можна українською>

Refs: LN-2.3
```

- `type`: `feat`, `fix`, `refactor`, `perf`, `style`, `test`, `docs`, `build`, `ci`, `chore`.
- `scope`: `home`, `settings`, `media`, `player`, `cast`, `lock`, `design`, `system`, `data`,
  `build`, `docs`.
- Один коміт — одна логічна зміна. Заборонені повідомлення на кшталт «fix», «wip», «updates».
- Коміти робляться й підписуються від імені власника (git user + SSH-підпис). Рядків
  `Co-Authored-By` і посилань на сесії чи розмови (`Claude-Session` тощо) у комітах і PR
  **не додавати**.

Приклади:
```
feat(home): add pinned apps row with manual ordering
perf(home): decode app banners at tile size with RGB_565
fix(system): read CPU load from /proc/stat deltas instead of loadavg
docs(tasks): split LN-9.2 into indexing and thumbnails
```

## 9. Команди

`TV_HOST` за замовчуванням дорівнює `192.168.0.111:5555`.

Збірка потребує JDK 17+; на Windows підходить JBR з Android Studio
(`JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"`). Debug має `applicationId`
`com.tvshot.launcher.debug`, release — `com.tvshot.launcher`. Бюджет (§6) міряється **лише
на release**: debug без R8 і з інструментами Compose важчий у рази.

```bash
adb connect $TV_HOST
./gradlew assembleRelease
adb -s $TV_HOST install -r app/build/outputs/apk/release/app-release.apk
adb -s $TV_HOST shell am start -W -n com.tvshot.launcher/com.tvshot.launcher.MainActivity
adb -s $TV_HOST logcat | grep -F "$(adb -s $TV_HOST shell ps | grep 'com.tvshot.launcher$' | awk '{print $2}')"
adb -s $TV_HOST shell dumpsys meminfo com.tvshot.launcher
```

Особливості Android 6 на приставці:

- `pidof` у toybox зламаний (повертає всі PID), а `logcat --pid` ще не існує. PID беремо з `ps`.
- Після `am force-stop` лаунчера система одразу перезапускає його процес як HOME, тож старт
  уже не холодний. Для холодного старту спершу відкрий інший екран
  (`am start -W -a android.settings.SETTINGS`), потім `force-stop`, потім запуск.
- `TotalTime` з `am start -W` у домашньому стеку буває завищеним (рахується від давнішого
  запуску). Якщо `TotalTime` ≫ `WaitTime`, правильне значення — `WaitTime`.

Скрипти для цього живуть у `scripts/` (LN-1.6): `deploy.sh`, `mem.sh`, `start-time.sh`.

## 10. Готово (Definition of Done)

- Працює лише з пульта, без миші й сенсорного екрана.
- Відповідає макету: кольори й шрифти з токенів, без захардкоджених значень у фічах.
- Дотримано бюджет з розділу 6 (або відхилення пояснено в коміті).
- Немає нових попереджень lint. Логіка, що не належить до UI, покрита юніт-тестами.
- Галочка в `docs/TASKS.md` поставлена.

## 11. Чого не робити

- Не додавати Material/Material3, WebView, аналітику, рекламу чи будь-яку телеметрію.
- Не робити функцій, що вимагають root. Системний підпис (platform `test-keys`) — лише в
  окремому flavor і лише в задачах, де це прямо сказано (LN-14).
- Не вимикати й не видаляти пакети на приставці з коду чи скриптів без явного запиту власника.
- Не вимикати `com.android.launcher` (запасний лаунчер).
- Не виконувати мережеві запити й I/O в головному потоці.