#!/usr/bin/env python3
"""Generates the Dragon Codex (2.2): a portrait of every kind of dragon (its model rendered in flight with its own skin,
by texture_preview.py's renderer), the book's two-page spread, and the pages' text (from codex_text.py) in the lang file.

Run from the wonder-realms folder after generate_data.py (it needs the dragon skins, and adds to the lang file):
    python3 tools/generate_codex.py
"""
import json
import os
from pathlib import Path

import texture_preview as tp
from codex_text import CODEX, lang_entries
from generate_data import ALL_KINDS
from generate_dragon_assets import write_png
from texkit import fbm, h2, tone

ROOT = Path(os.environ.get("WR_RESOURCES") or Path(__file__).resolve().parent.parent / "src" / "main" / "resources")
ASSETS = ROOT / "assets" / "wonderrealms"

# The portraits: drawn at 122 x 60 in the book, from textures twice that.
PORTRAIT_W, PORTRAIT_H = 244, 120
# The spread, drawn one to one.
SPREAD_W, SPREAD_H = 296, 196


def portraits():
    geo = json.loads((ASSETS / "geckolib/models/entity/dragon.geo.json").read_text())
    anims = json.loads((ASSETS / "geckolib/animations/entity/dragon.animation.json").read_text())
    pose = tp.sample_pose(anims, "move.fly", 0.25)
    quads = tp.model_quads(geo, pose)[0]
    # Every kind shares the model, so one scale fits them all.
    probe = tp.render(geo, [[(0, 0, 0, 255)]], yaw=30, pitch=25, scale=1, pad=0, flip=True, quads=quads)
    scale = min((PORTRAIT_W - 6) / len(probe[0]), (PORTRAIT_H - 6) / len(probe))
    out = ASSETS / "textures" / "gui" / "codex"
    out.mkdir(parents=True, exist_ok=True)
    for kind in ALL_KINDS:
        skin = tp.read_png(ASSETS / "textures" / "entity" / f"{kind}_dragon.png")
        img = tp.render(geo, skin, yaw=30, pitch=25, scale=scale, pad=0, flip=True, quads=quads)
        canvas = [[(0, 0, 0, 0)] * PORTRAIT_W for _ in range(PORTRAIT_H)]
        ox, oy = (PORTRAIT_W - len(img[0])) // 2, (PORTRAIT_H - len(img)) // 2
        for y, row in enumerate(img):
            for x, c in enumerate(row):
                if c[3] and 0 <= oy + y < PORTRAIT_H and 0 <= ox + x < PORTRAIT_W:
                    canvas[oy + y][ox + x] = c
        write_png(out / f"{kind}.png", canvas)
    return len(ALL_KINDS)


LEATHER = (0x5a, 0x22, 0x18)
PARCHMENT = (0xf2, 0xe2, 0xc0)
GOLD = (0xd8, 0xa8, 0x48)


def spread():
    """Dark dragon-leather covers round two parchment pages, with a shadowed gutter and gold corners."""
    W, H = SPREAD_W, SPREAD_H
    img = [[(0, 0, 0, 0)] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            # Rounded corners.
            cx, cy = min(x, W - 1 - x), min(y, H - 1 - y)
            if cx + cy < 3:
                continue
            # Leather, tooled with overlapping scales.
            row, col = y // 5, (x + (y // 5 % 2) * 4) // 8
            fx, fy = (x + (y // 5 % 2) * 4) % 8, y % 5
            level = (fbm(x, y, 11, 7) - 0.5) * 0.35 + (0.18 if fy == 0 else 0) - (0.22 if fx in (0, 7) and fy > 2 else 0)
            level += (h2(col, row, 5) - 0.5) * 0.12
            c = tone(LEATHER, level)
            if cx < 2 or cy < 2:
                c = tone(LEATHER, -0.45)  # the cover's edge
            img[y][x] = (*c, 255)
    # Gold corner pieces.
    for (x0, y0, sx, sy) in ((0, 0, 1, 1), (W - 1, 0, -1, 1), (0, H - 1, 1, -1), (W - 1, H - 1, -1, -1)):
        for i in range(10):
            for j in range(10):
                if i + j < 10 and (i < 3 or j < 3):
                    x, y = x0 + sx * i, y0 + sy * j
                    if min(x, W - 1 - x) + min(y, H - 1 - y) >= 3:
                        shade = 0.25 if (i == 0 or j == 0) else -0.15 if i + j == 9 else 0.0
                        img[y][x] = (*tone(GOLD, shade + (h2(x, y, 3) - 0.5) * 0.1), 255)
    # The pages.
    for x0, x1 in ((8, 146), (150, 288)):
        for y in range(6, H - 6):
            for x in range(x0, x1):
                n = fbm(x, y, 23, 9)
                c = tone(PARCHMENT, (n - 0.5) * 0.12 + (h2(x, y, 7) - 0.5) * 0.04)
                # Darker towards the page's edges, and much darker in the gutter.
                edge = min(x - x0, x1 - 1 - x, y - 6, H - 7 - y)
                if edge < 4:
                    c = tone(c, -0.05 * (4 - edge))
                gutter = (146 - x) if x0 == 8 else (x - 150)
                if gutter < 10:
                    c = tone(c, -0.035 * (10 - gutter))
                img[y][x] = (*c, 255)
        # Page edges below: the stack of leaves.
        for x in range(x0 + 1, x1 - 1):
            img[H - 6][x] = (*tone(PARCHMENT, -0.25), 255)
            img[H - 5][x] = (*tone(PARCHMENT, -0.1), 255)
            img[H - 4][x] = (*tone(PARCHMENT, -0.3), 255)
    # The spine between the pages.
    for y in range(4, H - 4):
        for x in range(146, 150):
            img[y][x] = (*tone(LEATHER, -0.4 + (0.12 if x in (147, 148) else 0)), 255)
    return img


def main():
    count = portraits()
    write_png(ASSETS / "textures" / "gui" / "dragon_codex.png", spread())
    missing = [kind for kind in ALL_KINDS if kind not in CODEX]
    assert not missing, f"no codex page for {missing}"
    lang_path = ASSETS / "lang" / "en_us.json"
    lang = json.loads(lang_path.read_text())
    lang.update(lang_entries())
    lang_path.write_text(json.dumps(dict(sorted(lang.items())), indent=2) + "\n")
    print(f"Wrote {count} codex portraits, the codex spread and {len(CODEX)} pages of text")


if __name__ == "__main__":
    main()
