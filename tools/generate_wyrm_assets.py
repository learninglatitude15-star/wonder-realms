#!/usr/bin/env python3
"""Generates the Sky Wyrm (2.2), the storm serpent coiled round the Storm Spire: its GeckoLib models (the head, and a
body segment that also serves as its legged segments and its finned tail, each skin painting only its own parts),
animations, skins and glowmasks; the Storm Altar block; the Wyrm Crown (icon and as worn), Wyrm Scale and storm orb.

Run from the wonder-realms folder after generate_creature_assets.py:  python3 tools/generate_wyrm_assets.py
"""
import json
import math
import os
from pathlib import Path

import item_art as art
from creature_skins import paint_model
from dragon_skins import box_faces, frame, shade_pick, skin_ramp
from generate_creature_assets import pack, wave
from generate_dragon_assets import box_uv_size, kf, write_png
from texkit import blank, h2, mix, scale_cell, scale_light, tone

ROOT = Path(os.environ.get("WR_RESOURCES") or Path(__file__).resolve().parent.parent / "src" / "main" / "resources")
ASSETS = ROOT / "assets" / "wonderrealms"
DATA = ROOT / "data" / "wonderrealms"
NS = "wonderrealms"

TEX = 128
# Storm-dark indigo, a pale gold belly, ivory horns, and lightning: crackling yellow streaks, cyan eyes.
DARK, BASE, LIGHT = (0x16, 0x12, 0x34), (0x34, 0x2c, 0x74), (0x6a, 0x5c, 0xc0)
BELLY = (0xe8, 0xd4, 0x86)
HORN = (0xf0, 0xe8, 0xd0)
BOLT = (0xff, 0xf2, 0x80)
EYE = (0x80, 0xf8, 0xff)
MANE = (0xd8, 0xe8, 0xff)

# --- Models: bones (name, parent, pivot, rotation, [(cube, origin, size, kind, mirror)]), in pixels, facing -Z --------

HEAD = [
    ("root", None, [0, 0, 0], None, []),
    ("head", "root", [0, 10, 4], None, [
        ("skull", [-8, 4, -10], [16, 12, 18], "skull", False),
        ("snout", [-6, 4, -24], [12, 8, 14], "snout", False),
        ("brow", [-9, 13, -12], [18, 3, 6], "brow", False),
        ("eye", [7.5, 10, -9], [1, 2, 3], "eye", False),
        ("eye", [-8.5, 10, -9], [1, 2, 3], "eye", True),
        ("teeth", [-5.5, 3, -23.5], [11, 1, 12], "teeth", False),
        ("crest", [-0.5, 16, -8], [1, 5, 18], "crest", False),
        ("mane", [-10, 2, 6], [20, 16, 3], "mane", False),
    ]),
    ("jaw", "head", [0, 4, -9], None, [
        ("jaw", [-5.5, 0, -23], [11, 4, 14], "jaw", False),
        ("lower_teeth", [-5, 4, -22.5], [10, 1, 12], "teeth", False),
    ]),
    ("horn_left", "head", [5.5, 15, 0], [28, 0, 0], [
        ("horn", [4, 14, -1], [3, 3, 16], "horn", False),
        ("horn_tip", [4.5, 14.5, 15], [2, 2, 6], "horn", False),
    ]),
    ("horn_right", "head", [-5.5, 15, 0], [28, 0, 0], [
        ("horn", [-7, 14, -1], [3, 3, 16], "horn", True),
        ("horn_tip", [-6.5, 14.5, 15], [2, 2, 6], "horn", True),
    ]),
    ("whisker_left", "head", [6, 6, -21], [10, -25, 0], [("whisker", [6, 5.5, -21], [1, 1, 16], "whisker", False)]),
    ("whisker_right", "head", [-6, 6, -21], [10, 25, 0], [("whisker", [-7, 5.5, -21], [1, 1, 16], "whisker", True)]),
]

SEGMENT = [
    ("root", None, [0, 0, 0], None, []),
    ("body", "root", [0, 9, 0], None, [
        ("body", [-9, 0, -11], [18, 18, 22], "body", False),
        ("belly", [-7, -1, -10], [14, 1, 20], "belly", False),
        ("spine", [-0.5, 18, -9], [1, 7, 18], "spine", False),
    ]),
    ("leg_left", "body", [9, 4, -1], None, [
        ("leg", [9, -5, -3], [4, 10, 5], "leg", False),
        ("claw", [9, -7, -6], [4, 2, 8], "claw", False),
    ]),
    ("leg_right", "body", [-9, 4, -1], None, [
        ("leg", [-13, -5, -3], [4, 10, 5], "leg", True),
        ("claw", [-13, -7, -6], [4, 2, 8], "claw", True),
    ]),
    ("fin", "body", [0, 9, 10], None, [("fin", [-0.5, 0, 9], [1, 20, 16], "fin", False)]),
]


def geometry(identifier, bones, placed, bounds):
    out = []
    for name, parent, pivot, rotation, cubes in bones:
        bone = {"name": name, "pivot": pivot}
        if parent:
            bone["parent"] = parent
        if rotation:
            bone["rotation"] = rotation
        if cubes:
            bone["cubes"] = []
            for cname, origin, size, _, mirror in cubes:
                u, v, _, _ = placed[cname]
                cube = {"origin": origin, "size": size, "uv": [u, v]}
                if mirror:
                    cube["mirror"] = True
                bone["cubes"].append(cube)
        out.append(bone)
    width, height, offset = bounds
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.{identifier}", "texture_width": TEX, "texture_height": TEX,
                        "visible_bounds_width": width, "visible_bounds_height": height, "visible_bounds_offset": [0, offset, 0]},
        "bones": out,
    }]}


def packed(bones):
    return pack([(name, parent, pivot, cubes) for name, parent, pivot, _, cubes in bones], TEX)


def head_animations():
    idle = {"jaw": {"rotation": wave(5, 2.4, 0.0, offset=6)},
            "whisker_left": {"rotation": wave(9, 3.0, 0.0, axis=1)},
            "whisker_right": {"rotation": wave(-9, 3.0, 0.0, axis=1)}}
    bite = {"jaw": {"rotation": kf((0, [6, 0, 0]), (0.25, [38, 0, 0]), (0.45, [40, 0, 0]), (0.6, [0, 0, 0]), (0.8, [6, 0, 0]))},
            "head": {"rotation": kf((0, [0, 0, 0]), (0.25, [-10, 0, 0]), (0.6, [6, 0, 0]), (0.8, [0, 0, 0]))}}
    roar = {"jaw": {"rotation": kf((0, [6, 0, 0]), (0.3, [45, 0, 0]), (1.4, [45, 0, 0]), (1.8, [6, 0, 0]))},
            "head": {"rotation": kf((0, [0, 0, 0]), (0.3, [-18, 0, 0]), (1.4, [-18, 0, 0]), (1.8, [0, 0, 0]))},
            "whisker_left": {"rotation": kf((0, [0, 0, 0]), (0.3, [-25, 20, 0]), (1.4, [-25, 20, 0]), (1.8, [0, 0, 0]))},
            "whisker_right": {"rotation": kf((0, [0, 0, 0]), (0.3, [-25, -20, 0]), (1.4, [-25, -20, 0]), (1.8, [0, 0, 0]))}}
    return {"misc.idle": {"loop": True, "animation_length": 2.4, "bones": idle},
            "attack.bite": {"loop": False, "animation_length": 0.8, "bones": bite},
            "attack.roar": {"loop": False, "animation_length": 1.8, "bones": roar}}


def segment_animations():
    swim = {"leg_left": {"rotation": wave(28, 1.6, 0.0)}, "leg_right": {"rotation": wave(-28, 1.6, 0.0)},
            "fin": {"rotation": wave(8, 2.0, 0.0, axis=1)}}
    return {"move.swim": {"loop": True, "animation_length": 2.0, "bones": swim}}


def write_model(name, bones, placed, bounds, animations):
    models = ASSETS / "geckolib" / "models" / "entity"
    models.mkdir(parents=True, exist_ok=True)
    (models / f"{name}.geo.json").write_text(json.dumps(geometry(name, bones, placed, bounds), indent=1))
    anims = ASSETS / "geckolib" / "animations" / "entity"
    anims.mkdir(parents=True, exist_ok=True)
    (anims / f"{name}.animation.json").write_text(json.dumps({"format_version": "1.8.0", "animations": animations}, indent=1))


# --- Skins ----------------------------------------------------------------------------------------------------------

SCALES = skin_ramp(DARK, BASE, LIGHT)
GOLD = skin_ramp(tone(BELLY, -0.5), BELLY, tone(BELLY, 0.4))
IVORY = skin_ramp(tone(HORN, -0.55), HORN, tone(HORN, 0.35))
STORM = skin_ramp(tone(BOLT, -0.4), BOLT, (0xff, 0xff, 0xe8))


def scaled(px, py, level):
    """Overlapping storm-dark scales, catching the light along their upper rims."""
    cell, cx, cy = scale_cell(px, py, 4, 3)
    return shade_pick(SCALES, level + scale_light(cx, cy, 4, 3) * 0.55 + (h2(cell[0], cell[1], 11) - 0.5) * 0.15, px, py)


def zigzag(along, down, fh, seed):
    """Whether a texel lies on a lightning streak running along a flank."""
    mid = fh * (0.35 + 0.3 * h2(along // 6, 0, seed))
    path = mid + (2 if (along // 2) % 4 < 2 else -2) * (1 if h2(along // 8, 1, seed) > 0.5 else -1)
    return abs(down - path) < 0.8 + 0.4 * h2(along, down, seed + 1)


def body_texel(legs, tail):
    def texel(name, kind, face, xx, yy, fw, fh, px, py):
        along, down, across = frame(face, xx, yy, fw, fh)
        if kind == "body":
            if face == "bottom":
                return shade_pick(GOLD, -0.1 + 0.25 * ((along or 0) % 3 == 0), px, py)  # belly plates
            if face in ("east", "west"):
                if down is not None and down > fh - 4:
                    return shade_pick(GOLD, 0.1 - 0.15 * (fh - down), px, py)
                if zigzag(along or 0, down, fh, 31 if face == "east" else 37):
                    return STORM[4]
                return scaled(px, py, 0.1 - 0.35 * down / max(1, fh - 1))
            if face == "top":
                return scaled(px, py, 0.35)
            return scaled(px, py, -0.15)  # the ends, hidden in the neighbours
        if kind == "belly":
            return shade_pick(GOLD, 0.2 if (along or 0) % 3 == 0 else -0.1, px, py)
        if kind == "spine":
            if face in ("east", "west"):
                # Saw-toothed spines, tipped with crackling yellow.
                tooth = (along or 0) % 6
                height = 2 + (tooth if tooth < 3 else 6 - tooth) * 2
                if (fh - 1 - down) >= height:
                    return None
                return STORM[3] if (fh - 1 - down) >= height - 1 else SCALES[2]
            return SCALES[2]
        if kind == "leg":
            if not legs:
                return None
            return scaled(px, py, 0.1 - 0.3 * (down or 0) / max(1, fh - 1)) if face != "bottom" else SCALES[1]
        if kind == "claw":
            if not legs:
                return None
            return IVORY[4] if (xx + yy) % 3 else IVORY[2]
        if kind == "fin":
            if not tail or face not in ("east", "west"):
                return None if not tail else STORM[2]
            # A tail fin shaped like a lightning bolt.
            a = (along or 0) / max(1, fw - 1)
            d = (down or 0) / max(1, fh - 1)
            bolt = abs(d - (0.15 + 0.7 * a + 0.12 * math.sin(a * 9))) < 0.22 - 0.1 * a
            return (STORM[5] if (xx + yy) % 4 else STORM[3]) if bolt else None
        return None
    return texel


def body_glow(legs, tail):
    paint = body_texel(legs, tail)

    def texel(name, kind, face, xx, yy, fw, fh, px, py):
        c = paint(name, kind, face, xx, yy, fw, fh, px, py)
        if c is None:
            return None
        return c if c in (STORM[3], STORM[4], STORM[5]) else None
    return texel


def head_texel(name, kind, face, xx, yy, fw, fh, px, py):
    along, down, across = frame(face, xx, yy, fw, fh)
    if kind in ("skull", "snout", "brow", "jaw"):
        if face == "bottom" or kind == "jaw" and face in ("east", "west") and (down or 0) > fh - 2:
            return shade_pick(GOLD, -0.05, px, py)
        if kind == "snout" and face == "north":
            return SCALES[1] if (xx in (2, fw - 3) and yy == 2) else scaled(px, py, 0.0)  # nostrils
        if kind in ("skull", "snout") and face in ("east", "west") and zigzag(along or 0, down, fh, 41):
            return STORM[4]
        return scaled(px, py, 0.3 if face == "top" else -0.05)
    if kind == "eye":
        return EYE if (xx + yy) % 3 else tone(EYE, 0.5)
    if kind == "teeth":
        if face in ("east", "west", "north", "south"):
            return IVORY[5] if xx % 2 == 0 else None
        return IVORY[4]
    if kind == "crest":
        if face in ("east", "west"):
            tooth = (along or 0) % 5
            if (fh - 1 - down) > 1 + tooth:
                return None
            return STORM[4] if (fh - 1 - down) == tooth + 1 else SCALES[2]
        return SCALES[2]
    if kind == "mane":
        if face in ("north", "south"):
            # A ragged frill of storm cloud behind the head, crackling at its edges.
            ragged = h2(xx, 0, 5) * 4
            if yy < ragged or xx < 1 + h2(0, yy, 6) * 2 or xx > fw - 2 - h2(1, yy, 6) * 2:
                return None
            if yy < ragged + 1.5:
                return STORM[5]
            return shade_pick(skin_ramp(tone(MANE, -0.7), tone(MANE, -0.35), MANE), 0.3 - 0.6 * yy / fh, px, py)
        return tone(MANE, -0.3)
    if kind == "horn":
        return shade_pick(IVORY, 0.25 - 0.5 * ((along or 0) % 6) / 6, px, py)
    if kind == "whisker":
        return STORM[4] if (along or 0) % 3 else STORM[2]
    return None


def head_glow(name, kind, face, xx, yy, fw, fh, px, py):
    c = head_texel(name, kind, face, xx, yy, fw, fh, px, py)
    if c is None:
        return None
    return c if kind in ("eye", "whisker") or c in (STORM[4], STORM[5]) else None


# --- The Storm Altar ------------------------------------------------------------------------------------------------

def altar_texture(part, lit):
    stone = skin_ramp((0x14, 0x12, 0x1c), (0x2a, 0x26, 0x36), (0x48, 0x42, 0x5a))
    img = blank(16, 16)
    for y in range(16):
        for x in range(16):
            brick = (y // 4 + (x // 8 if y // 4 % 2 else (x + 4) // 8)) % 2
            mortar = y % 4 == 3 or (x + (4 if y // 4 % 2 else 0)) % 8 == 7
            c = stone[1] if mortar else shade_pick(stone, 0.15 * brick - 0.1 + (h2(x, y, 3) - 0.5) * 0.3, x, y)
            img[y][x] = (*c, 255)
    rune = STORM[4] if lit else (0x3a, 0x40, 0x52)
    if part == "top":
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if 5.2 < d < 6.6:
                    img[y][x] = (*(rune if (x + y) % 2 else tone(rune, -0.25)), 255)
                elif d < 2.2:
                    img[y][x] = (*(EYE if lit else (0x30, 0x3a, 0x48)), 255)
                elif d < 3.2 and abs(x - 7.5) < 1:
                    img[y][x] = (*(tone(EYE, -0.4) if lit else (0x24, 0x28, 0x34)), 255)
    elif part == "side":
        for y in range(3, 14):
            # a lightning rune down the middle
            x = 7 + (1 if (y // 2) % 2 else -1) * (1 if y < 9 else -1)
            img[y][x] = (*rune, 255)
            img[y][x + 1] = (*tone(rune, -0.3), 255)
    return img


def dump(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


# --- Items ----------------------------------------------------------------------------------------------------------

CROWN = [
    "................",
    "................",
    "................",
    "..G...G..G...G..",
    "..GG..GG.GG..GG.",
    "..GGG.GGGGGG.GG.",
    "..GGGGGGGGGGGGG.",
    "..GbGGGcGGGGbGG.",
    "..GGGGGGGGGGGGG.",
    "..GGGGGGGGGGGGG.",
    "...GGGGGGGGGGG..",
    "................",
    "................",
    "................",
    "................",
    "................",
]

ORB = [
    "................",
    "................",
    "................",
    ".....OOOOOO.....",
    "....OOOOOOOO....",
    "...OOwOOOOOOO...",
    "...OwwOOOOOOO...",
    "...OOOOOOOOOO...",
    "...OOOOOOOOOO...",
    "...OOOOOOOOOO...",
    "...OOOOOOOOOO...",
    "....OOOOOOOO....",
    ".....OOOOOO.....",
    "................",
    "................",
    "................",
]


def crown_icon():
    """The Wyrm Crown: gold, five-pointed, set with storm-blue gems and a cyan one in the middle."""
    return art.sprite(CROWN, {"G": art.mat((0xe8, 0xb8, 0x40), -0.6, 0.5), "b": art.flat((0x40, 0x60, 0xe8)), "c": art.flat(EYE)},
                      overlay="bc")


def orb_icon():
    return art.sprite(ORB, {"O": art.mat((0x60, 0xd0, 0xff), -0.6, 0.6), "w": art.flat((0xff, 0xff, 0xff))}, overlay="w")


def crown_worn():
    """The crown as worn: a gold band round the top of the head (the 64x32 humanoid layer's head faces), points rising
    from it, gems at the front; the top left open, so it sits on the hair."""
    gold = skin_ramp((0x8a, 0x5a, 0x10), (0xe8, 0xb8, 0x40), (0xff, 0xe8, 0x90))
    img = blank(64, 32)
    for face_x in (0, 8, 16, 24):  # the head's four sides, each 8 wide, rows 8 to 15
        for x in range(face_x, face_x + 8):
            for y in (8, 9, 10):
                if y == 8 and (x - face_x) % 3 != 1:
                    continue  # the points
                img[y][x] = (*gold[5 if y == 8 else 4 if y == 9 else 2], 255)
    for x, c in ((11, (0x40, 0x60, 0xe8)), (12, EYE), (13, (0x40, 0x60, 0xe8))):
        img[9][x] = (*c, 255)  # gems on the front
    return img


def main():
    placed = packed(HEAD)
    write_model("sky_wyrm", HEAD, placed, (4, 3, 0.5), head_animations())
    write_png(ASSETS / "textures" / "entity" / "sky_wyrm.png", paint_model(placed, TEX, head_texel))
    write_png(ASSETS / "textures" / "entity" / "sky_wyrm_glowmask.png", paint_model(placed, TEX, head_glow))

    placed = packed(SEGMENT)
    write_model("sky_wyrm_segment", SEGMENT, placed, (4, 3, 0.5), segment_animations())
    for name, legs, tail in (("sky_wyrm_segment", False, False), ("sky_wyrm_segment_legs", True, False), ("sky_wyrm_tail", False, True)):
        write_png(ASSETS / "textures" / "entity" / f"{name}.png", paint_model(placed, TEX, body_texel(legs, tail)))
        write_png(ASSETS / "textures" / "entity" / f"{name}_glowmask.png", paint_model(placed, TEX, body_glow(legs, tail)))

    # The Storm Altar: lit while the Wyrm sleeps (or wakes), dark once it's been beaten.
    for lit in (True, False):
        suffix = "" if lit else "_dormant"
        for part in ("top", "side"):
            write_png(ASSETS / "textures" / "block" / f"storm_altar_{part}{suffix}.png", altar_texture(part, lit))
        dump(ASSETS / "models" / "block" / f"storm_altar{suffix}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": f"{NS}:block/storm_altar_top{suffix}", "side": f"{NS}:block/storm_altar_side{suffix}",
            "bottom": f"{NS}:block/storm_altar_side_dormant"}})
    write_png(ASSETS / "textures" / "block" / "storm_altar_bottom.png", altar_texture("bottom", False))
    dump(ASSETS / "blockstates" / "storm_altar.json", {"variants": {"lit=true": {"model": f"{NS}:block/storm_altar"},
                                                                    "lit=false": {"model": f"{NS}:block/storm_altar_dormant"}}})
    dump(ASSETS / "items" / "storm_altar.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/storm_altar"}})

    icons = {"wyrm_crown": ("Wyrm Crown", crown_icon()), "wyrm_scale": ("Wyrm Scale", art.scale_icon((0x4a, 0x3e, 0xa8))),
             "storm_orb": ("Storm Orb", orb_icon())}
    for item, (_, icon) in icons.items():
        write_png(ASSETS / "textures" / "item" / f"{item}.png", icon)
        dump(ASSETS / "models" / "item" / f"{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{item}"}})
        dump(ASSETS / "items" / f"{item}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{item}"}})
    write_png(ASSETS / "textures" / "entity" / "equipment" / "humanoid" / "wyrm_crown.png", crown_worn())
    dump(ASSETS / "equipment" / "wyrm_crown.json", {"layers": {"humanoid": [{"texture": f"{NS}:wyrm_crown"}]}})
    dump(DATA / "tags" / "item" / "repairs_wyrm_crown.json", {"values": [f"{NS}:wyrm_scale"]})

    lang_path = ASSETS / "lang" / "en_us.json"
    lang = json.loads(lang_path.read_text())
    lang.update({f"entity.{NS}.sky_wyrm": "Sky Wyrm", f"entity.{NS}.sky_wyrm_segment": "Sky Wyrm",
                 f"entity.{NS}.storm_orb": "Storm Orb", f"block.{NS}.storm_altar": "Storm Altar",
                 **{f"item.{NS}.{item}": name for item, (name, _) in icons.items()}})
    lang_path.write_text(json.dumps(dict(sorted(lang.items())), indent=2) + "\n")
    print("Wrote the Sky Wyrm (2 models, animations, 4 skins and glowmasks), the Storm Altar and 3 items")


if __name__ == "__main__":
    main()
