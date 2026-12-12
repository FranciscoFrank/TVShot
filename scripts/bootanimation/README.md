# bootanimation.zip зі знаком «Хвиля» (LN-21.3)

Генератор малює кадри 640×360 за геометрією знака (`ic_launcher.xml`, див. також
`docs/design/logo/`) на фоні `bg` темної теми `#1C2318`: плитка проявляється, хвиля
малюється, зʼявляється сонце (`part0`, один раз), далі короткий цикл із кільцем навколо
сонця (`part1`, без кінця). 24 кадри, 15 fps, zip ≈ 0,24 МБ.

> Статус: **файл згенеровано, на приставці НЕ встановлено.** Установка потребує root або
> системного доступу й залежить від LN-14.2 / LN-21.1.

## Генерація

```bash
pip install pillow          # або: uv run --no-project --with pillow python scripts/bootanimation/make.py
python scripts/bootanimation/make.py
```

Результат у `build/bootanimation/` (у `.gitignore`, у git не потрапляє):
`part0/`, `part1/`, `desc.txt` (`640 360 15`, `p 1 0 part0`, `p 0 0 part1`) і
`bootanimation.zip`. Записи в zip збережені **без стиснення** (STORE): Android інакше
не прочитає архів.

## Установка (потрібен root і remount /system; не виконано)

Спершу LN-21.1: резервна копія. Усі команди вручну, з перевіркою на кожному кроці.

```bash
adb connect $TV_HOST && adb root && adb remount        # якщо remount відмовляє: /system лише для читання
adb pull /system/media/bootanimation.zip backup/bootanimation.orig.zip   # якщо файлу немає, це теж інформація
adb shell ls -l /system/media/                                          # запишіть розмір оригіналу
adb push build/bootanimation/bootanimation.zip /sdcard/bootanimation.zip
adb shell "cp /sdcard/bootanimation.zip /system/media/bootanimation.zip && chmod 644 /system/media/bootanimation.zip"
adb reboot
```

Перевірка: перезавантажити й подивитися заставку; замір часу завантаження (LN-21.3)
робиться окремо, до і після.

## Відкат

```bash
adb root && adb remount
adb push backup/bootanimation.orig.zip /sdcard/bootanimation.zip
adb shell "cp /sdcard/bootanimation.zip /system/media/bootanimation.zip && chmod 644 /system/media/bootanimation.zip"
adb reboot
```

Якщо оригіналу не було, видалити наш файл: `adb shell rm /system/media/bootanimation.zip`.
Приставка, що не завантажується, відновлюється через стоковий recovery або повторний запис
образу `system`; тому не починайте без копії з LN-21.1.

## Примітки

- Приставка масштабує 640×360 на екран 1920×1080. Мало кадрів тримає розмір і час
  декодування малими.
- `desc.txt` має закінчуватися переводом рядка й не містити CRLF (скрипт пише LF).
