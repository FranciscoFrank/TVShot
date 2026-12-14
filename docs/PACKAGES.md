# Аудит стокових пакетів (LN-28.1)

Дата: 2026-12-12. Пристрій: MXQ Pro (Amlogic S905X, p212), Android 6.0.1, збірка `userdebug`/`test-keys`.

Мета: для кожного стокового застосунку з'ясувати, що це, хто від нього залежить, що втратимо
при вимкненні й чим його замінює TV-Shot. Рішення приймає власник.

- Нічого не вимикається без явного рішення власника.
- **`com.android.launcher` (запасний лаунчер) не вимикати ніколи.**
- Shell `pm disable-user` на цій збірці заборонений (SecurityException для uid 2000). Вимикати
  будемо з платформно-підписаної системної збірки TV-Shot (LN-28.5, сторінка «Стокові застосунки»).
- Вже вирішено власником: вимкнути `com.android.music` і `com.droidlogic.videoplayer`, коли наш
  плеєр обробляє VIEW (зроблено в LN-10.8). Решта рішень відкриті.

Позначки: **[П]** перевірено на пристрої чи в APK (`dumpsys package`, `aapt`, рядки в DEX),
**[В]** виведено, **[Web]** з інтернету.

Що вже є в TV-Shot: власний плеєр (VIEW-обробник відео й аудіо), браузер медіа з мініатюрами,
переглядач фото, сторінки налаштувань із посиланнями в TvSettings, екран трансляції; заплановано
галерею (LN-28.2) і файловий менеджер (LN-28.3/28.4).

## Superuser (`com.thirdparty.superuser`)
- Що це [П]: Koush Superuser 1.0.3.0, `/system/app/Superuser`, звичайний uid. Бінарник
  `/system/xbin/su` існує (`-rwsr-sr-x root`, setuid, виконується всіма); `/system/bin/su` немає.
  Приймає `BOOT_COMPLETED`, процес живий.
- Залежності [П]: дозвіл `ACCESS_SUPERUSER` оголошує лише він, інші системні пакети його не
  запитують. Згадує його лише `MboxLauncher` (рядок, не залежність).
- Безпека: на сімейному пристрої будь-який застосунок може просити root. Політики Superuser
  (дані недоступні) не перевіряли; чи видає `su` root без запиту, не перевіряли.
- Якщо вимкнути [В]: зникне діалог схвалення, `su` залишиться; сторонні програми втратять root.
  Вимкнення без видалення `su` ризик не прибирає.
- Заміна: не потрібна.
- Вердикт: **рекомендовано вимкнути (чекає рішення власника)**; видалення `su` потребує root і ремаунту
  `/system`, поза цим завданням.

## Browser (`com.android.browser`)
- Що це [П]: AOSP-браузер 6.0.1 на WebView 44 (`com.android.webview` 44.0.2403.119). Обробляє
  `VIEW http/https`; у preferred стоїть для `https`.
- Залежності [П]: згадують `MboxLauncher` і Play Store. Chrome 106.0.5249.126 встановлений
  окремо (остання версія для Android 6) і теж обробляє http(s).
- Якщо вимкнути [В]: втрачаємо застарілий небезпечний браузер; посилання відкриє Chrome.
- Заміна: Chrome. WebView у TV-Shot не використовується.
- Вердикт: **вимкнути після того, як Chrome стане типовим для http/https**; мінімум сховати.

## PPPoE (`com.droidlogic.PPPoE`)
- Що це [П]: PPPoE-підключення, `sharedUserId=android.uid.system`, прапор PERSISTENT, сервіс
  `MyPppoeService` працює, приймає `BOOT_COMPLETED` і `com.droidlogic.linkchange`.
- Залежності [П]: згадує `MboxLauncher`.
- Якщо вимкнути [В]: втрата PPPoE; на домашньому Ethernet (DHCP) не потрібне. Побічні ефекти
  вимкнення persistent-пакета з uid system не перевіряли.
- Заміна: не потрібна.
- Вердикт: **лише сховати** (вигода мала, ризик є).

## Media Center (`com.droidlogic.mediacenter`, `/system/priv-app/DLNA`)
- Що це [П]: DLNA/AirPlay/Hpplay (Lebo) приймач. Привілейований, `android.uid.mediacenter`.
  Має власні активності `dlna.VideoPlayer`, `dlna.MusicPlayer`, `dlna.ImageFromUrl`,
  `airplay.VideoPlayer`, `airplay.Photo`, `hpplay.player.Mirror`, `MediaCenterActivity`; сервіси
  `MediaCenterService`, `DmpService`, `AirPlayService`, hpplay `mainServer`/`daemonService`.
  Відео відтворює сам; явних посилань на `videoplayer` чи `music` у DEX немає.
- Фон [П]: приймає `BOOT_COMPLETED`, `CONNECTIVITY_CHANGE`, `WIFI_AP_STATE_CHANGED`
  (`DMRBroadcastReceiver`). Під час аудиту процес не працював.
- Телеметрія й реклама [П, рядки в DEX]: Umeng (`alogus.umeng.com`), Tencent MTA (`mta.qq.com`,
  `pingma.qq.com`), Hpplay (`api.hpplay.com.cn`, `lebo_tongji`), рекламні SDK intowow та
  optimix/crystalexpress (`AdActivity`, `SplashAdActivity`). Суперечить правилу проєкту «без
  телеметрії».
- Залежності: `MboxLauncher` (згадка) [П].
- Якщо вимкнути [В]: зникнуть DLNA-кастинг і AirPlay від телефонів.
- Заміна: екран трансляції TV-Shot (AirScreen, Miracast).
- Вердикт: **вимкнути після підтвердження, що кастинг іде через AirScreen/Miracast** (перевірити
  DLNA-сценарії).

## AppInstaller (`com.droidlogic.appinstall`)
- Що це [П]: встановлення APK з накопичувача, `android.uid.system`, права `INSTALL_PACKAGES`/
  `DELETE_PACKAGES`; одна активність `.main`, фільтрів `VIEW`/`INSTALL_PACKAGE` немає.
- Залежності [П]: лише `MboxLauncher` (згадка). Системний `com.android.packageinstaller` є і
  обробляє `application/vnd.android.package-archive`; він типовий для `application/*`.
- Якщо вимкнути [В]: нічого, дубль.
- Заміна: файловий менеджер LN-28.3 (відкриття APK через `VIEW` -> PackageInstaller).
- Вердикт: **вимкнути зараз** (або після LN-28.3, якщо потрібен зручний вибір APK з USB).

## Settings: TvSettings і `com.android.settings`
- [П] Іконка «Settings» на головному екрані — `com.android.tv.settings/.MainSettings`
  (Leanback: мережа, екран, звук, застосунки, клавіатура, сховище, мова, розробник, про пристрій).
  У `com.android.settings` launcher-активності **немає**, але він обробляє те, чого немає в
  TvSettings: Bluetooth, користувачі, `HOME_SETTINGS`, `USAGE_ACCESS`, `NOTIFICATION_LISTENER`,
  `package:`-екрани тощо.
- Для TV-Shot [В]: основний вхід `android.settings.SETTINGS` (його обробляє TvSettings); розділи,
  яких немає в TvSettings, відкривати явно в `com.android.settings`. Завжди `resolveActivity`,
  фолбек `ACTION_SETTINGS`.
- Заміна: сторінки налаштувань TV-Shot лише посилаються в ці екрани.
- Вердикт: **лишити обидва**.

## UPDATE&BACKUP (`com.droidlogic.otaupgrade`)
- Що це [П]: Amlogic OTA і резервна копія; активності `MainActivity`, `UpdateActivity`,
  `BackupActivity`, `InstallPackage`, `FileSelector`; обробляє `android.settings.SYSTEM_UPDATE_SETTINGS`.
- Фон [П]: `LoaderReceiver` приймає `BOOT_COMPLETED` і `CONNECTIVITY_CHANGE`; `UpdateService`
  (`autocheck`/`check`/`download`).
- Сервер [П]: `ro.product.otaupdateurl = http://10.28.11.53:8080/otaupdate/update` — приватна
  адреса виробника, поза його мережею недосяжна ([В]: онлайн-оновлень не буде). Доступ до самого
  сервера не перевіряли.
- Якщо вимкнути [В]: втрачаємо оновлення з локального `update.zip` і бекап.
- Заміна: немає.
- Вердикт: **лише сховати** (локальне оновлення може знадобитися); вимкнути, якщо власник відмовляється
  від прошивки з USB.

## Music (`com.android.music`)
- Що це [П]: стоковий музичний плеєр (`MusicBrowserActivity`, `MediaPlaybackActivity`,
  `AudioPreview`); обробляє `audio/*`.
- Залежності [П]: стандартні broadcast `musicservicecommand` від Gallery2, VideoPlayer, DLNA;
  згадує `MboxLauncher`. Явних компонентних викликів не знайдено.
- Заміна: власний плеєр TV-Shot (VIEW для аудіо, LN-10.8) і браузер медіа.
- Вердикт: **вимкнути, як вирішив власник** (плеєр TV-Shot уже обробляє VIEW).

## MoviePlayer (`com.droidlogic.videoplayer`)
- Що це [П]: стоковий відеоплеєр Amlogic, `FileList` (LAUNCHER + LEANBACK), обробляє `video/*`.
- Залежності [П]: згадує лише `MboxLauncher`. Відео також обробляють `gallery3d.MovieActivity` і
  Chrome.
- Заміна: власний плеєр TV-Shot (Media3, VIEW для відео, LN-10.8).
- Вердикт: **вимкнути, як вирішив власник**.

## ImagePlayer (`com.droidlogic.imageplayer`)
- Що це [П]: `NativeImagePlayer`, `FullImageActivity`; без launcher-ярлика. Закріплений типовим
  для `image/*` (preferred).
- Залежності [П]: лише `MboxLauncher`.
- Якщо вимкнути [В]: типовий обробник зображень зникне, поки не вибрано інший.
- Заміна: переглядач фото TV-Shot (потрібно зробити його обробником `image/*` і скинути
  закріплення).
- Вердикт: **вимкнути після того, як переглядач фото TV-Shot обробляє `image/*`**; поки що лише сховати.

## Gallery (`com.android.gallery3d`)
- Що це [П]: AOSP Gallery 1.1.40030; обробляє `image/*`, `video/*` (`MovieActivity`),
  обрізання (`CropActivity`), шпалери (`Wallpaper`).
- Залежності [П]: `MboxLauncher` (згадка). Інші застосунки можуть викликати його для вибору
  зображень і обрізання [В].
- Заміна: галерея LN-28.2 («Усі фото»).
- Вердикт: **вимкнути після LN-28.2**; до того лише сховати.

## FileBrowser (`com.droidlogic.FileBrower`)
- Що це [П]: стоковий файловий менеджер (LAUNCHER + LEANBACK).
- Залежності [П]: плеєри викликає за implicit-intent (імен компонентів у ньому немає); згадує
  `MboxLauncher`.
- Заміна: браузер медіа TV-Shot, далі файловий менеджер (LN-28.3) і операції з файлами (LN-28.4).
- Вердикт: **вимкнути після LN-28.3/28.4**; до того лише сховати.

## Play Store і Play Services (`com.android.vending`, `com.google.android.gms`)
- Версії [П]: Play Store 5.5.12 (versionCode 80351200, `/system/priv-app/Phonesky`);
  Play Services 26.26.34 у `/data/app` (системний GmsCore 8.7.03); GSF 5.1.
- Знахідки [Web]: у липні 2026 повідомлялося, що Play Services тепер вимагає Android 7.0+
  (Android 6 прибрали з вимог у червні-липні 2026), а оновлення Play Store заблокувало доступ до
  магазину на Android 6. Номера версії Play Store, що ще працює на API 23, джерела не називають.
  На APKMirror є збірки з min API 23 (напр. 42.6.23, варіант для Android TV 50.0.35-23), але
  працездатність саме тут не перевірялася.
- Висновок [В]: самооновлення Store на API 23 розраховувати не варто. Ручне `adb install -r`
  можливе, але на userdebug/test-keys підпис системного Phonesky може не збігатися
  (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`); ризики: сторонній APK, несумісність із GMS.
- Вердикт: **лишити, не чіпати** (від них залежить решта Google-застосунків); оновлення лише за
  рішенням власника й з резервною копією.
- Джерела: [Android Authority](https://www.androidauthority.com/google-android-6-marshmallow-support-ended-3691168/),
  [BGR](https://bgr.com/2225995/why-some-android-phones-no-longer-have-google-play-support/),
  [APKMirror Play Store 42.6.23](https://apkmirror.com/apk/google-inc/google-play-store/google-play-store-42-6-23-release/google-play-store-42-6-23-23-0-pr-670678617-2-android-apk-download).

## Підсумкова таблиця

| Пакет | Що це | Залежать | Чим замінюємо | Вердикт |
|---|---|---|---|---|
| com.thirdparty.superuser | Superuser, setuid `su` | лише згадка в MboxLauncher | не потрібне | рекомендовано вимкнути (чекає рішення) |
| com.android.browser | AOSP-браузер, WebView 44 | MboxLauncher, Play (згадка) | Chrome 106 | вимкнути після типового Chrome |
| com.droidlogic.PPPoE | PPPoE, uid system, persistent | MboxLauncher (згадка) | не потрібне | лише сховати |
| com.droidlogic.mediacenter | DLNA/AirPlay + телеметрія й реклама | boot-receiver, MboxLauncher | екран трансляції (AirScreen, Miracast) | вимкнути після підтвердження кастингу |
| com.droidlogic.appinstall | інсталятор APK | MboxLauncher | PackageInstaller + LN-28.3 | вимкнути зараз |
| com.android.tv.settings | «Settings» на екрані | `SETTINGS`, мережа, екран, звук | сторінки TV-Shot лише посилаються | лишити |
| com.android.settings | телефонні Settings, без іконки | Bluetooth, користувачі, права | — | лишити |
| com.droidlogic.otaupgrade | OTA/бекап, сервер недосяжний | `SYSTEM_UPDATE_SETTINGS`, boot-receiver | немає | лише сховати |
| com.android.music | стоковий аудіоплеєр | broadcast від плеєрів | плеєр TV-Shot (LN-10.8) | вимкнути (рішення власника) |
| com.droidlogic.videoplayer | стоковий відеоплеєр | MboxLauncher | плеєр TV-Shot (LN-10.8) | вимкнути (рішення власника) |
| com.droidlogic.imageplayer | переглядач зображень, типовий `image/*` | MboxLauncher | переглядач фото TV-Shot | вимкнути після переходу `image/*` |
| com.android.gallery3d | AOSP Gallery | MboxLauncher; crop/pick | галерея LN-28.2 | вимкнути після LN-28.2 |
| com.droidlogic.FileBrower | файловий менеджер | MboxLauncher | LN-28.3/28.4 | вимкнути після LN-28.3/28.4 |
| com.android.vending / gms | Play Store 5.5.12, GMS 26.26.34 | усе Google | — | лишити |
| com.android.launcher | запасний лаунчер | рятує, якщо TV-Shot упаде | — | **ніколи не вимикати** |
