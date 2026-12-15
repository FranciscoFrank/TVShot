# Сторонні ресурси

## Значки застосунків (`core/design/AppGlyphIcons.kt`)

Контури частини значків адаптовано з [Lucide](https://lucide.dev) (ліцензія ISC):
`globe` (Browser), `music` (Music), `folder` (Files), `image` (Gallery), `clock` (Clock),
`shopping-bag` (Store), `terminal` (Terminal). Решту (VideoStream, VideoPlayer, Messenger, Tv)
намальовано власноруч у тому ж стилі; Settings і ScreenMirror беруть `TvIcons.Gear` / `TvIcons.Cast`.
Логотипів брендів немає.

```
ISC License

Copyright (c) for portions of Lucide are held by Cole Bemis 2013-2022 as part of Feather (MIT).
All other copyright (c) for Lucide are held by Lucide Contributors 2022.

Permission to use, copy, modify, and/or distribute this software for any purpose with or without
fee is hereby granted, provided that the above copyright notice and this permission notice appear
in all copies.

THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES WITH REGARD TO THIS
SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS. IN NO EVENT SHALL THE
AUTHOR BE LIABLE FOR ANY SPECIAL, DIRECT, INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES
WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS, WHETHER IN AN ACTION OF CONTRACT,
NEGLIGENCE OR OTHER TORTIOUS ACTION, ARISING OUT OF OR IN CONNECTION WITH THE USE OR PERFORMANCE
OF THIS SOFTWARE.
```

## Сезонне оформлення (`core/design/season`, LN-29)

### Як додати сезон

1. `Season` + правило дат у `seasonFor` (`core/system/Season.kt`), тест у `SeasonTest`.
2. Група барв сезону в `SeasonColors` (`core/design/Color.kt`), світла й темна теми.
3. `<Сезон>Decor.kt` (і за потреби `<Сезон>Shapes.kt`) у `core/design/season`: об'єкт, що
   реалізує `SeasonDecor`; залежить лише від контракту, своєї групи барв і власних фігур.
4. Один рядок у реєстрі `SeasonDecors.of`.

Малюнки: власні векторні (`Path`-код) або CC0 / OFL із записаним джерелом. Кожну фігуру внеси
в таблицю свого сезону: назва, походження («власний векторний малюнок, TV-Shot» чи джерело й
ліцензія). Без растру, APK росте ≤ 100 КБ.

### Зима

| Малюнок | Походження |
|---|---|
| Сніг: цятки різного радіуса й сніжинки з шести променів із гілочками | власний векторний малюнок, TV-Shot |
| Гірлянда: дріт і лампочки | власний векторний малюнок, TV-Shot |
| «Шапка» снігу на верхньому краї великих плиток | власний векторний малюнок, TV-Shot |

### Гелловін

| Малюнок | Походження |
|---|---|
| Павутинка (чверть, 6 променів, 4 кільця) | власний векторний малюнок, TV-Shot |
| Павучок на нитці | власний векторний малюнок, TV-Shot |
| Гарбузик (ребра, пеньок, листочок, обличчя) | власний векторний малюнок, TV-Shot |
| Кажанчик | власний векторний малюнок, TV-Shot |

### Літо

| Малюнок | Походження |
|---|---|
| Смуга піску (дюна) з хвилястим верхом | власний векторний малюнок, TV-Shot |
| Піщаний замок: три башти, зубці, ворота, прапорець | власний векторний малюнок, TV-Shot |
| Мушля-віяло з ребрами | власний векторний малюнок, TV-Shot |
| Мушля-равлик зі спіраллю | власний векторний малюнок, TV-Shot |
| Сонечко з вісьмома променями | власний векторний малюнок, TV-Shot |

## Шрифти

- **Fixel** (MacPaw), SIL Open Font License 1.1: <https://github.com/macpaw/Fixel>
- **IBM Plex Mono** (IBM), SIL Open Font License 1.1: <https://github.com/IBM/plex>
