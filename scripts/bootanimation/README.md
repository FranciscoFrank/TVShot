# Заставка завантаження зі знаком «Хвиля» (LN-21.2, LN-21.3)

Приставка показує під час увімкнення дві картинки: спершу логотип завантажувача (`bootup` з
розділу `logo`), потім Android-анімацію (`/system/media/bootanimation.zip`). Генератор робить
їх однаковими, тож для глядача це одна заставка: знак «Хвиля» 360×360 по центру чорного
екрана, а коли стартує Android, від сонця починає розходитися кільце.

- `bootup`: BMP 16 біт RGB565 (BI_BITFIELDS), 360×360, рівно 259 272 байти, як оригінал.
  Завантажувач малює його 1:1 по центру 1080p на чорному.
- `bootanimation.zip`: `desc.txt` = `360 360 12`, `p 1 0 part0` (1 кадр, нерухомий знак),
  `p 0 0 part1` (12 кадрів, кільце). Android малює кадри 1:1 по центру. Кадри квантовані до
  RGB565, тому перший кадр збігається з `bootup` до пікселя. Zip ≈ 0,16 МБ, без стиснення
  (STORE), бо інакше Android його не прочитає.

Геометрія знака: `app/src/main/res/drawable/ic_launcher.xml` (див. також `docs/design/logo/`).

## Генерація

```bash
uv run --no-project --with pillow python scripts/bootanimation/make.py \
  --logo <копія оригінального logo.img>
```

Результат у `build/bootanimation/` (у `.gitignore`): `part0/`, `part1/`, `desc.txt`,
`bootanimation.zip`, `bootup.bmp` і з `--logo` — `logo.img`. У `logo.img` замінено лише
`bootup` (на місці, той самий розмір) і перераховано CRC заголовка `AML_RES_IMG`
(`crc32(дані[4:imgSz]) ^ 0xFFFFFFFF`); решта образу байт у байт збігається з оригіналом.

## Установка (зроблено 2026-12-12)

Потрібен `su` (`/system/xbin/su` на цій прошивці). Перед установкою — копія з LN-21.1.
`logo.img` 32 МіБ по Wi-Fi йде ~3 хв: давайте `adb push` тайм-аут ≥ 5 хв і звіряйте md5.

```bash
adb push build/bootanimation/bootanimation.zip /sdcard/tvshot-boot.zip
adb push build/bootanimation/logo.img /sdcard/tvshot-logo.img
adb shell md5sum /sdcard/tvshot-logo.img          # має збігатися з md5 файлу на ПК
adb shell 'su -c "mount -o remount,rw /system; cp /sdcard/tvshot-boot.zip /system/media/bootanimation.zip; chmod 644 /system/media/bootanimation.zip; sync; mount -o remount,ro /system"'
adb shell 'su -c "dd if=/sdcard/tvshot-logo.img of=/dev/block/logo bs=1048576 count=32; sync; md5sum /dev/block/logo"'
adb reboot
```

## Відкат

Оригінали: `TVShot-backup/boot-20261212/` на ПК власника (`logo.img` md5 `5c80b61a…`,
`bootanimation.zip` 5,6 МБ). Ті самі команди, лише з оригінальними файлами замість наших.
Пошкоджений `logo` не заважає Android завантажитися (зникне лише перша картинка), тож відкат
можна зробити по adb з уже завантаженої приставки.
