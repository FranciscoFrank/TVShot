#!/usr/bin/env python3
"""Генератор bootanimation.zip зі знаком «Хвиля» (LN-21.3).

Запуск:  python scripts/bootanimation/make.py   (потрібен Pillow)
Результат: build/bootanimation/{part0,part1,desc.txt,bootanimation.zip}
Геометрія знака береться з app/src/main/res/drawable/ic_launcher.xml (viewBox 120x120).
"""
import os
import shutil
import zipfile
from PIL import Image, ImageDraw

W, H, FPS = 640, 360, 15
SS = 3                      # суперсемплінг для згладжування
BG = (0x1C, 0x23, 0x18)     # bg темної теми
TILE = (0x8E, 0x9A, 0x74)   # strong, олива, темна
WAVE = (0x1A, 0x20, 0x15)   # onStrong
SUN = (0xC4, 0xCC, 0xA9)    # soft
RING = (0x6F, 0x7E, 0x52)   # mid
SCALE = 1.8                 # 120 одиниць знака -> 216 px
OX, OY = (W - 120 * SCALE) / 2, (H - 120 * SCALE) / 2 - 6

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "build", "bootanimation")


def P(x, y):
    return ((OX + x * SCALE) * SS, (OY + y * SCALE) * SS)


def bez(p0, p1, p2, p3, n=24):
    pts = []
    for i in range(n + 1):
        t = i / n
        u = 1 - t
        pts.append((u**3 * p0[0] + 3 * u * u * t * p1[0] + 3 * u * t * t * p2[0] + t**3 * p3[0],
                    u**3 * p0[1] + 3 * u * u * t * p1[1] + 3 * u * t * t * p2[1] + t**3 * p3[1]))
    return pts


# M18,78 c14,-16 28,-16 42,0 s28,16 42,0
WAVE_PTS = bez((18, 78), (32, 62), (46, 62), (60, 78)) + bez((60, 78), (74, 94), (88, 94), (102, 78))[1:]


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def ease(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def partial(pts, frac):
    """Початок полілінії довжиною frac (0..1) від повної."""
    seg = [((pts[i + 1][0] - pts[i][0]) ** 2 + (pts[i + 1][1] - pts[i][1]) ** 2) ** 0.5
           for i in range(len(pts) - 1)]
    left = sum(seg) * frac
    out = [pts[0]]
    for i, s in enumerate(seg):
        if left >= s:
            out.append(pts[i + 1])
            left -= s
        else:
            f = left / s if s else 0
            out.append((pts[i][0] + (pts[i + 1][0] - pts[i][0]) * f,
                        pts[i][1] + (pts[i + 1][1] - pts[i][1]) * f))
            break
    return out


def frame(tile_a=1.0, wave=1.0, sun=1.0, ring=0.0):
    img = Image.new("RGB", (W * SS, H * SS), BG)
    d = ImageDraw.Draw(img)
    if tile_a > 0:
        x0, y0 = P(6, 6)
        x1, y1 = P(114, 114)
        d.rounded_rectangle([x0, y0, x1, y1], radius=30 * SCALE * SS, fill=lerp(BG, TILE, tile_a))
    if wave > 0:
        pts = [P(*p) for p in partial(WAVE_PTS, wave)]
        r = 4 * SCALE * SS
        d.line(pts, fill=WAVE, width=round(2 * r), joint="curve")
        for p in (pts[0], pts[-1]):
            d.ellipse([p[0] - r, p[1] - r, p[0] + r, p[1] + r], fill=WAVE)
    if sun > 0:
        cx, cy = P(80, 42)
        r = 11 * SCALE * SS * ease(sun)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=lerp(TILE, SUN, min(1.0, sun * 1.5)))
    if ring > 0:  # кільце-«хвиля» від сонця, лише в циклі
        cx, cy = P(80, 42)
        r = (11 + 10 * ring) * SCALE * SS
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=lerp(TILE, RING, 1 - ring),
                  width=round(2 * SCALE * SS))
    return img.resize((W, H), Image.LANCZOS)


def main():
    out = os.path.normpath(OUT)
    shutil.rmtree(out, ignore_errors=True)
    for part in ("part0", "part1"):
        os.makedirs(os.path.join(out, part))
    frames = {"part0": [], "part1": []}
    # part0 (1 раз): плитка проявляється, хвиля малюється, сонце зʼявляється
    for i in range(4):
        frames["part0"].append(frame(tile_a=ease((i + 1) / 4), wave=0, sun=0))
    for i in range(8):
        frames["part0"].append(frame(wave=(i + 1) / 8, sun=0))
    for i in range(4):
        frames["part0"].append(frame(sun=(i + 1) / 4))
    # part1 (цикл): кільце розходиться від сонця; перший кадр = стан після part0
    for i in range(8):
        r = i / 8
        frames["part1"].append(frame(ring=r if i else 0.0))
    for part, imgs in frames.items():
        for i, im in enumerate(imgs):
            im.save(os.path.join(out, part, "%04d.png" % i), optimize=True)
    with open(os.path.join(out, "desc.txt"), "w", newline="\n") as f:
        f.write("%d %d %d\np 1 0 part0\np 0 0 part1\n" % (W, H, FPS))
    zp = os.path.join(out, "bootanimation.zip")
    with zipfile.ZipFile(zp, "w", zipfile.ZIP_STORED) as z:  # Android вимагає STORE
        z.write(os.path.join(out, "desc.txt"), "desc.txt")
        for part in ("part0", "part1"):
            for n in sorted(os.listdir(os.path.join(out, part))):
                z.write(os.path.join(out, part, n), "%s/%s" % (part, n))
    n = sum(len(v) for v in frames.values())
    print("frames=%d zip=%s size=%d bytes" % (n, zp, os.path.getsize(zp)))


if __name__ == "__main__":
    main()
