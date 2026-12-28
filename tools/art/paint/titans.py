#!/usr/bin/env python3
"""Titan painters: Mountainback, Stiltstrider, Skyrafter.

    python tools/art/paint/titans.py            # paint and write
    python tools/art/paint/titans.py --check    # prove the committed PNGs match

A titan is a place as much as a creature, so each one is painted as terrain first: layered rock under
turf, banded sandstone under bronze, a dark hull under frost. The only glow is the weak points (and
the eyes, so the head still reads at night): crystal clusters, knee lanterns, sail veins. A broken
weak point is painted with no glow at all, so the swap is visible from the far side of a valley.
The model draws at ``renderer.scale`` 2: one texel is 1/8 block.
"""

from __future__ import annotations

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from pixelkit import run_painters  # noqa: E402
from _surface import blot, cap, cracks, gem, plates, ribs, rim, rnd, shade_down, strands, strata, turf  # noqa: E402,F401

SIDES = ("north", "south", "east", "west")


def _rock(p, key: str, base: int = 2, moss: int = 0, drip: int = 5, seed: int = 0, top: str = "rock",
          under: str = "earth") -> None:
    """One boulder-like cube: layered rock sides with fissures, an optional moss lip, a grown or bare top."""
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        strata(face, "stone", (base, base - 1, base, base + 1), thick=3, seed=seed + i, fault=1)
        cracks(face, "stone", base - 2, max(1, face.w * face.h // 220), seed + i)
        rim(face, "stone", bottom=base - 2)
        if moss:
            cap(face, "moss", 2, moss, drip, seed + i)
    face = p.face(key, "up")
    if top == "turf":
        turf(face, "moss", 2, seed, dirt="earth", flower="stone")
    elif top == "moss":
        blot(face, "moss", 2, 3, seed)
        rim(face, "moss", top=3, bottom=1)
    else:
        blot(face, "stone", base + 1, 3, seed)
        cracks(face, "stone", base - 1, max(1, face.w * face.h // 160), seed)
        rim(face, "stone", top=base + 2, left=base + 2, bottom=base, right=base)
    face = p.face(key, "down")
    blot(face, under, 1, 3, seed)


def mountainback(p) -> None:
    """Light mass: grey layered rock. Dark mass: the turf on every terrace and its drips, the brows
    and beard. Earth shows only underneath, on trunks, horns and nails. Accent: six crystal clusters
    and the eyes."""
    # The hill.
    for i, (name, moss, drip) in enumerate((("tier_a", 3, 6), ("tier_b", 2, 5), ("tier_c", 2, 4), ("summit", 2, 3))):
        _rock(p, "body." + name, 2, moss, drip, seed=i * 7, top="turf")
    for i, name in enumerate(("hump_fl", "hump_fr", "hump_rl", "hump_rr")):
        _rock(p, "body." + name, 2, 2, 5, seed=40 + i, top="turf")
    for i, name in enumerate(("ledge_l", "ledge_r")):
        _rock(p, "body." + name, 1, 1, 3, seed=50 + i, top="moss")
    for i, name in enumerate(("boulder_a", "boulder_b", "boulder_c", "boulder_d", "boulder_e")):
        _rock(p, "body." + name, 3, 0, seed=60 + i)
        if i % 2 == 0:
            cap(p.face("body." + name, "north"), "moss", 2, 1, 2, i)
    # Underside: darker rock skirts, an earth belly with root ends.
    key = "body.core"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        strata(face, "stone", (1, 0, 1, 2), thick=4, seed=70 + i, fault=1)
        cracks(face, "stone", 0, face.w // 10, 70 + i, 10)
        strands(face, "earth", (1, 2, 0), y0=face.h - 4, width=2, seed=i)
        face.row(0, "stone", 0)
    blot(p.face(key, "up"), "earth", 1)
    blot(p.face(key, "down"), "earth", 1, 4)
    key = "body.keel"
    for name in SIDES:
        strands(p.face(key, name), "earth", (1, 2, 1, 0), width=2, seed=3, ragged=1)
    blot(p.face(key, "up"), "earth", 1)
    face = p.face(key, "down")
    blot(face, "earth", 2, 4, 5)
    cracks(face, "earth", 0, 14, 5, 12)
    for name in ("root_a", "root_b", "root_c", "root_d"):
        for side in SIDES:
            f = p.face("body." + name, side)
            f.fill("earth", 2)
            f.col(0, "earth", 3)
            f.row(-1, "earth", 0)
        p.face("body." + name, "up").fill("earth", 1)
        p.face("body." + name, "down").fill("earth", 0)
    # Neck and collar.
    key = "body.neck"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        ribs(face, "stone", 1, 5, vertical=name in ("north", "south"))
        cracks(face, "stone", 0, 3, 80 + i)
    for i, face in enumerate(p.flanks(key)):
        for y in range(face.h):
            for x in range(face.w):
                fold = (x + (y // 3)) % 5                       # skin folds raking back and down
                face.px(x, y, "stone", 2 if fold == 0 else 0 if fold == 4 else 1)
        face.rect(0, 0, face.w, 2, "stone", 2)
    blot(p.face(key, "up"), "stone", 2)
    blot(p.face(key, "down"), "stone", 0)
    key = "body.collar"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        blot(face, "moss", 2, 2, i)
        strands(face, "moss", (1, 2, 3), y0=face.h - 2, width=2, seed=i, ragged=1)
        face.row(0, "moss", 3)
    turf(p.face(key, "up"), "moss", 2, 9)
    blot(p.face(key, "down"), "moss", 0)

    # Head: a broad stone wedge, mossed over the crown, eyes set wide under the brows.
    key = "head.skull"
    for name in SIDES + ("up", "down"):
        blot(p.face(key, name), "stone", 2, 4, 90)
    front = p.face(key, "north")
    front.rect(10, 6, 6, 9, "stone", 1)                          # nose bridge shadow
    front.rect(11, 5, 4, 8, "stone", 3)
    cracks(front, "stone", 0, 3, 91)
    for face in p.flanks(key):
        cracks(face, "stone", 0, 2, 92)
        face.rect(2, 3, 7, 6, "stone", 0)                        # eye socket
        face.rect(3, 4, 5, 4, "earth", 0)
        face.glow(4, 5, 3, 2, step=4, under=2)
        face.glow(3, 5, 1, 2, step=2, under=1)
        face.rect(2, 9, 8, 1, "stone", 3)                        # lower lid
        for x in range(11, face.w - 1, 3):
            face.rect(x, 5 + (x % 2), 1, 8, "stone", 1)          # cheek wrinkles
        face.row(-1, "stone", 0)
    key = "head.snout"
    for name in SIDES + ("up", "down"):
        blot(p.face(key, name), "stone", 2, 3, 95)
    front = p.face(key, "north")
    front.rect(0, 0, front.w, 2, "stone", 3)
    front.rect(3, 3, 4, 3, "stone", 0)
    front.rect(13, 3, 4, 3, "stone", 0)
    front.rect(4, 4, 2, 2, "earth", 0)
    front.rect(14, 4, 2, 2, "earth", 0)
    front.row(-1, "stone", 0)
    for face in p.flanks(key):
        face.rect(0, face.h - 2, face.w, 2, "stone", 0)          # lip line
        face.rect(0, 0, face.w, 1, "stone", 3)
    top = p.top(key)
    top.rect(8, 0, 4, top.h, "stone", 3)
    key = "head.beak"
    for name in SIDES + ("up", "down"):
        p.face(key, name).fill("earth", 3)
    p.face(key, "north").row(0, "earth", 4)
    p.face(key, "north").rect(0, 3, 12, 2, "earth", 1)
    p.face(key, "north").rect(5, 0, 2, 5, "earth", 2)
    for name in ("cap", "brow_l", "brow_r"):
        key = "head." + name
        for i, side in enumerate(SIDES):
            face = p.face(key, side)
            blot(face, "moss", 2, 2, i + 3)
            face.row(0, "moss", 3)
            face.row(-1, "moss", 0)
        turf(p.face(key, "up"), "moss", 2, 11)
        p.face(key, "down").fill("moss", 0)
    for name in ("cheek_l", "cheek_r"):
        key = "head." + name
        for side in SIDES + ("up", "down"):
            plates(p.face(key, side), "stone", 1, 5, 4, 2, rivet=False)
    # Horns: earth-brown keratin, ringed, pale at the tip.
    for cube, steps in (("base", (1, 2)), ("bend", (2, 3)), ("tip", (3, 4))):
        key = "horn_l." + cube
        for name in SIDES + ("up", "down"):
            face = p.face(key, name)
            vertical = cube == "base"
            for y in range(face.h):
                for x in range(face.w):
                    i = x if vertical else y
                    face.px(x, y, "earth", steps[0] if i % 3 == 2 else steps[1])
        p.face(key, "up").fill("earth", steps[1])
    # Jaw and beard.
    key = "jaw.jaw"
    for name in SIDES + ("up", "down"):
        blot(p.face(key, name), "stone", 1, 3, 97)
    for face in p.flanks(key) + [p.face(key, "north")]:
        for x in range(1, face.w - 1, 4):
            face.rect(x, 0, 2, 2, "stone", 4)                    # flat grinding teeth
        face.row(-1, "stone", 0)
    blot(p.face(key, "up"), "earth", 1)
    key = "jaw.beard"
    for i, name in enumerate(SIDES):
        strands(p.face(key, name), "moss", (1, 2, 3, 2), width=2, seed=i, ragged=2)
        p.face(key, name).row(0, "moss", 3)
    p.face(key, "up").fill("moss", 2)
    p.face(key, "down").fill("moss", 0)
    # Tail.
    _rock(p, "tail.base", 2, 2, 4, seed=110, top="turf")
    _rock(p, "tail.tip", 1, 1, 2, seed=111, top="moss")
    key = "tail.tuft"
    for i, name in enumerate(SIDES):
        strands(p.face(key, name), "moss", (1, 2, 3), width=2, seed=i + 7)
    turf(p.face(key, "up"), "moss", 2, 12)
    p.face(key, "down").fill("moss", 0)

    # Legs: columns of jointed rock; a moss garter at the knee, bark-brown nails.
    key = "leg_fl.thigh"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        strata(face, "stone", (2, 1, 2, 1, 3), thick=3, seed=120 + i, fault=1)
        cracks(face, "stone", 0, 4, 120 + i, 10)
        face.col(0, "stone", 3)
        face.col(-1, "stone", 0)
        face.rect(0, 0, face.w, 2, "stone", 0)                   # in the hill's shadow
    blot(p.face(key, "up"), "stone", 1)
    blot(p.face(key, "down"), "stone", 0)
    key = "leg_fl.knee"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        blot(face, "moss", 2, 2, i)
        face.row(0, "moss", 3)
        face.row(-1, "moss", 0)
    turf(p.face(key, "up"), "moss", 2, 13)
    p.face(key, "down").fill("moss", 0)
    key = "leg_fl.shin"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        plates(face, "stone", 2, 6, 5, 130 + i, rivet=False)
        cracks(face, "stone", 0, 2, 130 + i)
    blot(p.face(key, "up"), "stone", 1)
    blot(p.face(key, "down"), "stone", 0)
    key = "leg_fl.foot"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        face.fill("stone", 1)
        face.row(0, "stone", 3)
        face.row(-1, "stone", 0)
        for x in range(3, face.w, 5):
            face.rect(x, 1, 1, face.h - 1, "stone", 0)
    blot(p.face(key, "up"), "stone", 2)
    blot(p.face(key, "down"), "earth", 0, 4)
    key = "leg_fl.nails"
    for name in SIDES + ("up", "down"):
        face = p.face(key, name)
        face.fill("earth", 3)
    front = p.face(key, "north")
    for x in range(0, front.w, 4):
        front.rect(x, 0, 3, 3, "earth", 4)
        front.rect(x + 3, 0, 1, 3, "earth", 0)
        front.rect(x, 2, 3, 1, "earth", 2)

    # Trees.
    for tree, base in (("tree_a", 2),):
        for name in SIDES:
            face = p.face(tree + ".trunk", name)
            face.fill("earth", 2)
            face.col(0, "earth", 3)
            for y in range(1, face.h, 3):
                face.px(1, y, "earth", 0)
        p.face(tree + ".trunk", "up").fill("earth", 2)
        p.face(tree + ".trunk", "down").fill("earth", 0)
        for cube, lift in (("canopy", 0), ("crown", 1), ("bough", 0)):
            key = tree + "." + cube
            for i, name in enumerate(SIDES):
                face = p.face(key, name)
                blot(face, "moss", base + lift, 2, i + lift, light=0.35, dark=0.3)
                face.row(0, "moss", 3 + lift)
                face.row(-1, "moss", 0)
                for x in range(0, face.w, 4):
                    face.rect(x + (i % 2), face.h - 2, 2, 1, "moss", 0)   # leaf-shadow scallops
            blot(p.face(key, "up"), "moss", 3 + lift, 2, 5, light=0.35)
            p.face(key, "down").fill("moss", 0)
    for name in SIDES:
        face = p.face("pine.trunk", name)
        face.fill("earth", 1)
        face.col(0, "earth", 2)
    p.face("pine.trunk", "up").fill("earth", 1)
    p.face("pine.trunk", "down").fill("earth", 0)
    for cube, base in (("skirt", 1), ("mid", 1), ("top", 2)):
        key = "pine." + cube
        for i, name in enumerate(SIDES):
            face = p.face(key, name)
            strands(face, "moss", (base, base - 1, base + 1), width=2, seed=i, ragged=1)
            face.row(0, "moss", base + 2)
        blot(p.face(key, "up"), "moss", base + 1, 2, 3)
        p.face(key, "down").fill("moss", 0)

    # Weak points: the crystal cluster, and the dead stump that replaces it.
    for part in ("crystal_0", "crystal_0_broken"):
        key = part + ".socket"
        for i, name in enumerate(SIDES):
            face = p.face(key, name)
            face.fill("stone", 1)
            face.row(0, "stone", 3)
            face.row(-1, "stone", 0)
            for x in range(1, face.w, 3):
                face.px(x, 1, "stone", 0)
        blot(p.face(key, "up"), "stone", 1, 2, 4)
        p.face(key, "down").fill("earth", 0)
    for i, cube in enumerate(("spire", "shard_a", "shard_b", "nub")):
        key = "crystal_0." + cube
        for j, name in enumerate(SIDES):
            gem(p.face(key, name), seed=i * 4 + j)
        top = p.face(key, "up")
        top.glow(0, 0, top.w, top.h, step=4, under=3)
        p.face(key, "down").fill("accent", 0, raw=True)
    top = p.face("crystal_0.socket", "up")
    top.glow(2, 2, 4, 4, step=1, under=0)                        # light pooled round the roots
    for cube in ("stump", "splinter"):
        key = "crystal_0_broken." + cube
        for name in SIDES:
            face = p.face(key, name)
            face.fill("accent", 0, raw=True)
            for x in range(0, face.w, 2):
                face.px(x, 0, "stone", 3)                        # frosted fracture edge
            face.col(-1, "stone", 0)
        top = p.face(key, "up")
        top.fill("accent", 0, raw=True)
        top.rect(1, 1, max(1, top.w - 2), max(1, top.h - 2), "stone", 0)
        top.px(1, 1, "accent", 1, raw=True)
        p.face(key, "down").fill("stone", 0)
    top = p.face("crystal_0_broken.socket", "up")
    cracks(top, "stone", 0, 4, 9, 4)


def _metal(p, key: str, base: int = 2, pw: int = 6, ph: int = 5, seed: int = 0, rivet: bool = True) -> None:
    for i, name in enumerate(SIDES + ("up",)):
        plates(p.face(key, name), "bronze", base, pw, ph, seed + i, rivet=rivet)
    p.face(key, "down").fill("bronze", 0)


def _banded(p, key: str, steps=(3, 2, 3, 1, 4, 2), thick: int = 2, seed: int = 0) -> None:
    """Wind-cut sandstone: thin level strata on the sides, a scoured top."""
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        strata(face, "sandstone", steps, thick=thick, seed=seed + i, fault=1)
        cracks(face, "sandstone", 0, max(1, face.w * face.h // 300), seed + i, 6)
    blot(p.face(key, "up"), "sandstone", 3, 3, seed)
    blot(p.face(key, "down"), "sandstone", 1, 3, seed)


def _cloth(face, seed: int = 0, ragged: int = 3, trim: bool = True) -> None:
    """Sun-bleached teal cloth: hanging folds, a bronze-thread hem band, a frayed end."""
    strands(face, "cloth", (2, 1, 2, 3), width=2, seed=seed, ragged=ragged)
    if trim:
        face.rect(0, 0, face.w, 1, "bronze", 3)
        face.rect(0, 1, face.w, 1, "cloth", 4)
        y = max(3, face.h * 2 // 3)
        for x in range(face.w):
            face.px(x, y + (1 if (x // 2) % 2 else 0), "cloth", 4)      # woven zigzag
            face.px(x, y + 2 + (1 if (x // 2) % 2 else 0), "bronze", 3)


def stiltstrider(p) -> None:
    """Light mass: banded sandstone hull, neck and stilts. Dark mass: the bronze shell, joints and
    lantern frame. Teal cloth only as hanging fringe. Accent: four knee lanterns and the head's panes."""
    _banded(p, "body.hull", seed=1)
    for face in p.flanks("body.hull"):
        face.rect(0, 5, face.w, 3, "cloth", 1)                           # painted waist band
        face.row(5, "cloth", 3)
        for x in range(2, face.w - 2, 6):
            face.rect(x, 6, 2, 1, "bronze", 3)
        face.rect(0, 0, face.w, 2, "sandstone", 0)                       # shadow under the shell
    _banded(p, "body.prow", seed=2)
    front = p.face("body.prow", "north")
    front.rect(5, 2, 6, 6, "bronze", 1)
    front.rect(6, 3, 4, 4, "bronze", 3)
    front.rect(7, 4, 2, 2, "bronze", 4)
    _banded(p, "body.stern", seed=3)
    _banded(p, "body.belly", steps=(1, 0, 1, 2), seed=4)
    _metal(p, "body.shell", 2, 7, 5, 5)
    for name in SIDES:
        face = p.face("body.shell", name)
        face.row(0, "bronze", 4)
        face.row(-1, "bronze", 0)
    _metal(p, "body.ridge", 2, 6, 4, 6)
    _metal(p, "body.spine", 3, 6, 3, 7, rivet=False)
    for fin in ("fin_a", "fin_b", "fin_c"):
        key = "body." + fin
        for face in p.flanks(key):
            ribs(face, "bronze", 2, 3, vertical=True)
            face.row(0, "bronze", 4)
            face.col(0, "bronze", 4)
        for name in ("north", "south", "up"):
            p.face(key, name).fill("bronze", 4)
        p.face(key, "down").fill("bronze", 0)
    for i, pod in enumerate(("pod_fl", "pod_fr", "pod_rl", "pod_rr")):
        key = "body." + pod
        _metal(p, key, 1, 5, 5, 10 + i)
        for name in ("east", "west"):
            face = p.face(key, name)
            face.rect(3, 3, 4, 4, "bronze", 0)                           # hip socket boss
            face.rect(4, 4, 2, 2, "bronze", 3)
    for rail in ("rail_l", "rail_r"):
        for name in SIDES + ("up", "down"):
            face = p.face("body." + rail, name)
            face.fill("bronze", 3)
            face.row(-1, "bronze", 1)
    # Cloth.
    for key in ("fringe_l.cloth", "fringe_f.cloth"):
        for i, name in enumerate(SIDES):
            _cloth(p.face(key, name), i, ragged=4)
        p.face(key, "up").fill("bronze", 3)
        p.face(key, "down").fill("cloth", 0)
    for key in ("streamer_l", "streamer_m"):
        for i, name in enumerate(SIDES):
            face = p.face(key + ".cloth", name)
            _cloth(face, i + 5, ragged=0, trim=False)
            for y in range(4, face.h - 2, 9):
                for x in range(face.w):
                    face.px(x, y + abs(x - face.w // 2), "cloth", 4)     # chevrons
                    face.px(x, y + 1 + abs(x - face.w // 2), "bronze", 3)
        p.face(key + ".cloth", "up").fill("bronze", 3)
        p.face(key + ".cloth", "down").fill("cloth", 0)
        for name in SIDES + ("up", "down"):
            face = p.face(key + ".weight", name)
            face.fill("bronze", 2)
            face.row(0, "bronze", 4)
    # Neck: stacked stone drums between bronze rings.
    key = "neck.neck"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        ribs(face, "sandstone", 3, 4, vertical=False)
        face.col(0, "sandstone", 4)
        face.col(-1, "sandstone", 1)
        cracks(face, "sandstone", 0, 2, i, 5)
    blot(p.face(key, "up"), "sandstone", 3)
    blot(p.face(key, "down"), "sandstone", 1)
    for ring in ("ring_a", "ring_b"):
        _metal(p, "neck." + ring, 2, 5, 3, 3, rivet=False)
    for i, name in enumerate(SIDES):
        _cloth(p.face("neck.scarf", name), i, ragged=1, trim=False)
    p.face("neck.scarf", "up").fill("cloth", 3)
    p.face("neck.scarf", "down").fill("cloth", 0)
    # Head: a hooked bracket and the lantern that hangs from it.
    _banded(p, "head.crook", seed=20)
    _metal(p, "head.hook", 2, 6, 5, 21, rivet=False)
    for face in p.flanks("head.hook"):
        face.row(0, "bronze", 4)
        face.row(-1, "bronze", 0)
    for cube in ("chain", "finial"):
        for name in SIDES + ("up", "down"):
            face = p.face("head." + cube, name)
            for y in range(face.h):
                face.rect(0, y, face.w, 1, "bronze", 3 if y % 2 else 1)
    _metal(p, "head.cap", 2, 7, 3, 22, rivet=False)
    blot(p.face("head.cap", "up"), "bronze", 2, 2, 4)
    p.face("head.cap", "up").rect(5, 5, 4, 4, "bronze", 4)
    for i, name in enumerate(SIDES):
        face = p.face("head.cap", name)
        face.row(0, "bronze", 4)
        for x in range(0, face.w, 2):
            face.px(x, face.h - 1, "bronze", 0)                          # scalloped eave
    key = "head.lantern"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        face.fill("bronze", 1)
        for (x, y, w, h) in ((2, 1, 3, 4), (7, 1, 3, 4), (2, 7, 3, 4), (7, 7, 3, 4)):
            face.glow(x, y, w, h, step=3, under=2)
            face.glow(x, y, w, 1, step=4, under=3)
            face.glow(x + w - 1, y + h - 1, 1, 1, step=1, under=1)
        face.col(0, "bronze", 3)
        face.col(-1, "bronze", 0)
        face.rect(5, 0, 2, face.h, "bronze", 2)
        face.rect(0, 5, face.w, 2, "bronze", 2)
        face.px(5, 5, "bronze", 4)
    p.face(key, "up").fill("bronze", 1)
    face = p.face(key, "down")
    face.fill("bronze", 1)
    face.glow(3, 3, 6, 6, step=2, under=1)
    _metal(p, "head.base", 1, 5, 2, 23, rivet=False)
    for i, name in enumerate(SIDES):
        strands(p.face("head.tassel", name), "cloth", (2, 3), width=1, seed=i)
        p.face("head.tassel", name).row(0, "bronze", 3)
    p.face("head.tassel", "up").fill("bronze", 3)
    p.face("head.tassel", "down").fill("cloth", 0)

    # Stilts.
    key = "leg_fl.thigh"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        strata(face, "sandstone", (3, 2, 3, 1, 4, 2), thick=3, seed=30 + i)
        face.col(0, "sandstone", 4)
        face.col(-1, "sandstone", 1)
        cracks(face, "sandstone", 0, 3, 30 + i, 8)
    p.face(key, "up").fill("sandstone", 2)
    p.face(key, "down").fill("sandstone", 0)
    _metal(p, "leg_fl.pauldron", 2, 5, 4, 31)
    _metal(p, "leg_fl.band", 3, 4, 3, 32, rivet=False)
    key = "shin_fl.shin"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        strata(face, "sandstone", (2, 3, 2, 1, 3), thick=4, seed=40 + i)
        face.col(0, "sandstone", 4)
        face.col(-1, "sandstone", 0)
    p.face(key, "up").fill("sandstone", 2)
    p.face(key, "down").fill("sandstone", 0)
    _metal(p, "shin_fl.greave", 2, 7, 4, 41)
    for face in p.each_face("shin_fl.greave", SIDES):
        face.row(0, "bronze", 4)
        face.rect(face.w // 2, 1, 1, face.h - 1, "bronze", 4)            # centre keel
    _banded(p, "shin_fl.foot", steps=(1, 2, 0), thick=1, seed=42)
    _metal(p, "shin_fl.toe", 3, 5, 4, 43, rivet=False)
    _metal(p, "shin_fl.spur", 3, 3, 3, 44, rivet=False)

    # Weak points: the knee lantern, lit and smashed.
    key = "knee_0.orb"
    for i, name in enumerate(SIDES + ("up", "down")):
        face = p.face(key, name)
        gem(face, seed=i)
        face.glow(3, 3, 4, 4, step=4, under=3)                           # hot core
        for a, b in ((0, 0), (9, 0), (0, 9), (9, 9)):
            face.px(a, b, "bronze", 1)
    for kind in ("knee_0", "knee_0_broken"):
        _metal(p, kind + ".cage", 3 if kind == "knee_0" else 1, 4, 2, 50, rivet=False)
    _metal(p, "knee_0.stud", 3, 4, 4, 51, rivet=False)
    key = "knee_0_broken.husk"
    for i, name in enumerate(SIDES + ("up", "down")):
        face = p.face(key, name)
        blot(face, "bronze", 1, 2, i)
        face.rect(2, 2, 4, 4, "accent", 0, raw=True)                     # dead glass
        face.rect(3, 3, 2, 2, "bronze", 0)
        cracks(face, "bronze", 0, 3, i, 5)
    for name in SIDES + ("up", "down"):
        face = p.face("knee_0_broken.shard", name)
        face.fill("accent", 0, raw=True)
        face.px(0, 0, "accent", 1, raw=True)


def _hide(p, key: str, seed: int = 0, top: int = 2, pleats: bool = False) -> None:
    """Whale hide: a dark back, flanks that pale toward the belly, scattered frost on top."""
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        shade_down(face, "hide", top + 1, top - 1, seed + i)
        for j in range(max(1, face.w * face.h // 180)):
            x = int(rnd(j, 1, seed + i + face.x0) * max(1, face.w - 3))
            y = int(rnd(j, 2, seed + i + face.x0) * max(1, face.h // 2))
            face.rect(x, y, 3, 1, "hide", top + 2)                       # old scars catching light
        if pleats:
            for y in range(face.h - 6, face.h, 2):
                face.row(y, "frost", 1)
    face = p.face(key, "up")
    blot(face, "hide", top, 4, seed)
    for j in range(max(1, face.w * face.h // 140)):
        x = int(rnd(j, 3, seed + face.y0) * max(1, face.w - 3))
        y = int(rnd(j, 4, seed + face.y0) * max(1, face.h - 3))
        face.rect(x, y, 3, 2, "frost", 3)
        face.rect(x + 1, y + 2, 2, 1, "frost", 2)
    blot(p.face(key, "down"), "hide", 1, 4, seed)


def _membrane(face, seed: int = 0, lit: bool = True, along: bool = True) -> None:
    """A sail panel: thin skin paler in the middle of each bay, dark at the rim, gold veins on the battens."""
    span = face.w if along else face.h
    for y in range(face.h):
        for x in range(face.w):
            i = (x if along else y) % 5
            j = (y if along else x)
            depth = face.h if along else face.w
            step = 3 if i in (1, 4) else 4 if i in (2, 3) else 2
            if j < 2 or j >= depth - 2:
                step -= 1
            if rnd(x // 2, y // 3, seed + face.x0) > 0.86:
                step -= 1
            face.px(x, y, "membrane", step, raw=True)
    rim(face, "membrane", top=1, bottom=1, left=1, right=1)
    if lit:
        for a in range(0, span, 5):
            for b_ in range(1, (face.h if along else face.w) - 1):
                x, y = (a, b_) if along else (b_, a)
                face.glow(x, y, 1, 1, step=3 if b_ % 4 else 4, under=1)
        mid = (face.h if along else face.w) // 2
        for a in range(1, span - 1):
            if a % 5:
                x, y = (a, mid) if along else (mid, a)
                face.glow(x, y, 1, 1, step=2, under=1)


def skyrafter(p) -> None:
    """Dark mass: the indigo hull, tail and spars. Light mass: the frosted belly, hoops and ice on
    the back. Rose membrane only on the sails and tendril buds. Accent: the sail veins and the eyes."""
    _hide(p, "body.hull", 1)
    _hide(p, "body.fore", 2)
    _hide(p, "body.aft", 3)
    _hide(p, "body.brow", 4, top=2)
    for face in p.flanks("body.brow"):
        face.rect(0, face.h - 3, face.w, 1, "hide", 0)                   # mouth line
        face.rect(0, face.h - 2, face.w, 2, "frost", 2)
    front = p.face("body.brow", "north")
    front.rect(0, front.h - 3, front.w, 1, "hide", 0)
    front.rect(0, front.h - 2, front.w, 2, "frost", 2)
    front.rect(8, 2, 4, 6, "hide", 4)                                    # blaze
    for face in p.flanks("body.fore"):
        face.rect(3, 9, 6, 5, "hide", 0)                                 # eye pit
        face.rect(4, 10, 4, 3, "frost", 4)
        face.glow(5, 10, 2, 3, step=4, under=2)
        face.rect(3, 8, 6, 1, "hide", 4)                                 # heavy lid
        for y in range(15, face.h, 2):
            face.rect(0, y, face.w, 1, "frost", 1)                       # throat pleats run back
    key = "body.belly"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        for y in range(face.h):
            face.row(y, "frost", 3 if y % 2 == 0 else 1)
        face.row(0, "frost", 4)
    face = p.face(key, "down")
    ribs(face, "frost", 2, 4, vertical=True)
    for j in range(20):
        x = int(rnd(j, 1, 5) * (face.w - 2))
        y = int(rnd(j, 2, 5) * (face.h - 3))
        face.rect(x, y, 2, 3, "frost", 4)                                # rime crust
    blot(p.face(key, "up"), "frost", 2)
    key = "body.throat"
    for name in SIDES + ("up", "down"):
        ribs(p.face(key, name), "frost", 2, 3, vertical=name in ("north", "south", "up", "down"))
    for hoop in ("hoop_a", "hoop_b", "hoop_c", "hoop_d"):
        key = "body." + hoop
        for name in ("north", "south"):
            face = p.face(key, name)
            shade_down(face, "hide", 4, 2, 7)
            rim(face, "hide", top=4, left=4, right=2, bottom=1)
        for face in p.flanks(key):
            shade_down(face, "hide", 4, 2, 8)
            face.col(0, "hide", 4)
            face.col(-1, "hide", 1)
            face.rect(0, 0, face.w, 3, "frost", 3)                       # rime on the crown of each rib
            face.rect(0, 3, 2, 2, "frost", 2)
            for y in range(8, face.h - 2, 6):
                face.rect(1, y, 1, 2, "frost", 4)                        # lashing studs
        face = p.face(key, "up")
        face.fill("frost", 3)
        face.row(0, "frost", 4)
        p.face(key, "down").fill("frost", 1)
    key = "body.ridge"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        face.fill("hide", 1)
        face.row(0, "frost", 3)
        for x in range(0, face.w, 6):
            face.rect(x, 1, 1, face.h - 1, "hide", 3)
    face = p.face(key, "up")
    blot(face, "frost", 3, 2, 3)
    p.face(key, "down").fill("hide", 0)
    for cube in ("dorsal", "dorsal_tip"):
        key = "body." + cube
        for face in p.flanks(key):
            for y in range(face.h):
                for x in range(face.w):
                    face.px(x, y, "hide", 3 if (x + y) % 4 == 0 else 2)  # raked fin rays
            face.col(0, "hide", 4)
            face.row(0, "frost", 3)
        for name in ("north", "south", "up", "down"):
            p.face(key, name).fill("hide", 3)
    key = "body.blowhole"
    for name in SIDES:
        p.face(key, name).fill("hide", 3)
        p.face(key, name).row(-1, "hide", 1)
    face = p.face(key, "up")
    face.fill("hide", 3)
    face.rect(2, 2, 4, 4, "hide", 0)
    face.rect(3, 3, 2, 2, "frost", 1)
    p.face(key, "down").fill("hide", 0)
    for i, mount in enumerate(("mount_fl", "mount_fr", "mount_rl", "mount_rr")):
        key = "body." + mount
        for name in SIDES + ("up", "down"):
            face = p.face(key, name)
            face.fill("hide", 1)
            rim(face, "hide", top=3, left=3, bottom=0, right=0)
            face.rect(2, 2, 2, 2, "frost", 3)                            # socket ring
    for ice in ("ice_a", "ice_b"):
        key = "body." + ice
        for name in SIDES:
            face = p.face(key, name)
            face.fill("frost", 3)
            face.row(0, "frost", 4)
            face.col(-1, "frost", 1)
        p.face(key, "up").fill("frost", 4)
        p.face(key, "down").fill("frost", 1)
    # Jaw and baleen.
    key = "jaw.jaw"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        for y in range(face.h):
            face.row(y, "frost", 3 if y % 2 else 1)
        face.row(0, "hide", 1)
    ribs(p.face(key, "down"), "frost", 2, 3, vertical=True)
    p.face(key, "up").fill("membrane", 1, raw=True)
    key = "jaw.baleen"
    for i, name in enumerate(SIDES):
        strands(p.face(key, name), "frost", (4, 2, 3), width=1, seed=i)
    p.face(key, "up").fill("membrane", 1, raw=True)
    p.face(key, "down").fill("membrane", 0, raw=True)
    # Tail and fluke.
    _hide(p, "tail.stock", 5, pleats=True)
    _hide(p, "tail.taper", 6)
    _hide(p, "fluke.root", 7)
    for cube in ("fluke_l", "fluke_r", "tip_l", "tip_r"):
        key = "fluke." + cube
        for name in ("up", "down"):
            face = p.face(key, name)
            ribs(face, "hide", 2 if name == "up" else 1, 4, vertical=True)
            face.row(-1 if name == "down" else 0, "hide", 3)
            face.rect(0, face.h - 2 if name == "up" else 0, face.w, 2, "frost", 2)   # pale trailing edge
        for name in SIDES:
            p.face(key, name).fill("hide", 1)
    # Weak points: a sail on its spar, and the snapped spar with rags that replaces it.
    for part in ("sail_0", "sail_0_broken"):
        key = part + ".spar"
        for name in SIDES + ("up", "down"):
            face = p.face(key, name)
            for x in range(face.w):
                face.rect(x, 0, 1, face.h, "hide", 3 if x % 6 == 0 else 1)
            if name in ("up", "north"):
                face.row(0, "hide", 3)
    for cube in ("inner", "outer"):
        key = "sail_0." + cube
        _membrane(p.face(key, "up"), 1)
        _membrane(p.face(key, "down"), 2)
        for name in SIDES:
            p.face(key, name).fill("membrane", 1, raw=True)
    for cube in ("batten", "finger"):
        key = "sail_0." + cube
        for name in SIDES + ("up", "down"):
            face = p.face(key, name)
            face.fill("hide", 2)
            if name == "up":
                for y in range(1, face.h - 1, 3):
                    face.glow(0, y, 1, 2, step=3, under=1)
    key = "sail_0_broken.splinter"
    for name in SIDES + ("up", "down"):
        p.face(key, name).fill("frost", 3)
        p.face(key, name).col(-1, "frost", 1)
    for cube in ("rag", "rag_b"):
        key = "sail_0_broken." + cube
        for i, name in enumerate(SIDES + ("up", "down")):
            face = p.face(key, name)
            for y in range(face.h):
                for x in range(face.w):
                    face.px(x, y, "membrane", 0 if rnd(x // 2, y // 2, i) > 0.45 else 1, raw=True)
            for x in range(0, face.w, 3):
                face.rect(x, 0, 1, face.h, "hide", 1)                    # dead veins
    # Tendrils.
    for t in "abcd":
        for cube, top, bottom in (("upper", "frost", "frost"), ("twin", "frost", "membrane"), ("lower", "membrane", "membrane")):
            key = "tendril_%s.%s" % (t, cube)
            for name in SIDES:
                face = p.face(key, name)
                for y in range(face.h):
                    low = y * 2 > face.h
                    face.row(y, bottom if low else top, (2 if y % 3 else 3) if not low or bottom == "frost" else 2, raw=True)
            p.face(key, "up").fill(top, 3, raw=True)
            p.face(key, "down").fill(bottom, 1, raw=True)
        key = "tendril_%s.bud" % t
        for name in SIDES + ("up", "down"):
            face = p.face(key, name)
            face.fill("membrane", 3, raw=True)
            face.px(1, 0, "membrane", 4, raw=True)
            face.row(-1, "membrane", 1, raw=True)


PAINTERS = {
    "skyrafter": skyrafter,
    "mountainback": mountainback,
    "stiltstrider": stiltstrider,
}

if __name__ == "__main__":
    sys.exit(run_painters(PAINTERS, sys.argv[1:]))
