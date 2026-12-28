#!/usr/bin/env python3
"""Conservatory painters: Glimmer Hare, Opal Strutter, Nimbus Calf (the three rare species).

    python tools/art/paint/conservatory.py            # paint and write
    python tools/art/paint/conservatory.py --check    # prove the committed PNGs match

These three live on grass, so every body leads with a pale ramp (lilac, pearl, cloud) that stands
off the green; the darker ramps only shape it. Their glow is small and soft: speckles, eye spots and
horn buds, never a whole limb, so a rare one found at dusk looks like a few drifting lights.
"""

from __future__ import annotations

import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from pixelkit import run_painters  # noqa: E402
from _surface import blot, rim, rnd  # noqa: E402

SIDES = ("north", "south", "east", "west")
ALL = SIDES + ("up", "down")


def _fur(p, key: str, ramp: str, base: int, belly: str = None, seed: int = 0) -> None:
    """Soft coat: light along the back, mottled flanks, an optional pale underside."""
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        blot(face, ramp, base, 2, seed + i, light=0.25, dark=0.2)
        face.row(0, ramp, base + 1)
        if belly:
            face.row(-1, belly, 2)
    blot(p.face(key, "up"), ramp, base + 1, 2, seed, dark=0.15)
    p.face(key, "down").fill(belly or ramp, 1 if belly else base - 1)


def glimmer_hare(p) -> None:
    """Main mass lilac; cream on the bib, cheeks, tail and ear vanes. Accent: the speckles over the
    haunches and back, one eye spot in each ear plume, the eyes."""
    _fur(p, "body.torso", "lilac", 2, "cream", 1)
    _fur(p, "body.haunch", "lilac", 2, "cream", 2)
    for face in p.flanks("body.haunch"):
        face.rect(1, 2, 3, 3, "lilac", 3)                                # the round of the thigh
        face.rect(1, 5, 4, 1, "lilac", 1)
        for x, y in ((1, 1), (3, 3), (4, 1)):
            face.glow(x, y, 1, 1, step=3, under=2)
    top = p.top("body.haunch")
    for x, y in ((1, 1), (4, 2), (2, 3)):
        top.glow(x, y, 1, 1, step=3, under=2)
    top = p.top("body.torso")
    top.rect(1, 0, 2, 6, "lilac", 1)                                     # dorsal stripe
    top.glow(0, 2, 1, 1, step=3, under=2)
    top.glow(3, 4, 1, 1, step=3, under=2)
    back = p.face("body.haunch", "south")
    back.rect(2, 1, 2, 3, "cream", 3)
    p.box("body.bib", "cream", 2)
    p.face("body.bib", "north").row(0, "cream", 4)
    p.face("body.bib", "north").row(-1, "cream", 1)
    # Head.
    _fur(p, "head.skull", "lilac", 2, None, 5)
    front = p.face("head.skull", "north")
    front.rect(2, 0, 1, 4, "cream", 3)                                   # blaze
    front.rect(1, 3, 3, 1, "cream", 3)
    for face in p.flanks("head.skull"):
        face.rect(1, 1, 2, 2, "lilac", 0)
        face.glow(1, 1, 1, 2, step=4, under=3)
        face.px(2, 1, "cream", 4)
    p.box("head.muzzle", "cream", 3)
    nose = p.face("head.muzzle", "north")
    nose.px(1, 0, "lilac", 0)
    nose.px(1, 1, "lilac", 1)
    p.box("head.cheeks", "cream", 2)
    for name in ("east", "west"):
        face = p.face("head.cheeks", name)
        face.fill("cream", 3)
        face.px(0 if name == "west" else 1, 1, "cream", 1)
    # Ears: a bare shaft, then a feather vane with barbs and one glowing eye spot.
    key = "ear_l.shaft"
    for name in ALL:
        face = p.face(key, name)
        face.fill("lilac", 1)
    p.face(key, "north").col(0, "lilac", 3)
    key = "ear_l.plume"
    for name in ("north", "south"):
        face = p.face(key, name)
        for y in range(face.h):
            face.px(0, y, "cream", 3 if y % 2 else 1)
            face.px(1, y, "lilac", 1)
            face.px(2, y, "cream", 3 if y % 2 == 0 else 1)
        face.px(0, face.h - 1, "lilac", 1)
        face.px(2, face.h - 1, "lilac", 1)
        face.glow(1, 1, 1, 2, step=3, under=2)
    for name in ("east", "west", "up", "down"):
        p.face(key, name).fill("cream", 2)
    key = "ear_l.tip"
    for name in ALL:
        p.face(key, name).fill("cream", 4)
    p.face(key, "north").px(0, 0, "lilac", 3)
    p.face(key, "south").px(1, 0, "lilac", 3)
    # Tail.
    key = "tail.puff"
    for i, name in enumerate(ALL):
        face = p.face(key, name)
        face.fill("cream", 3)
        face.px(1, 1, "cream", 4)
        face.px((i * 2) % 3, 2, "cream", 1)
    key = "tail.feather"
    for name in ALL:
        face = p.face(key, name)
        face.fill("cream", 3)
        face.col(0, "lilac", 2)
    # Legs.
    key = "leg_fl.leg"
    for name in ALL:
        face = p.face(key, name)
        face.fill("lilac", 1)
        face.row(-1, "cream", 3)
    key = "leg_rl.thigh"
    _fur(p, key, "lilac", 2, None, 9)
    key = "leg_rl.foot"
    for name in ALL:
        p.face(key, name).fill("lilac", 1)
    for face in p.flanks(key):
        face.rect(0, 0, 2, 2, "cream", 3)
        face.row(-1, "lilac", 0)
    p.top(key).rect(0, 0, 2, 2, "cream", 3)
    p.face(key, "north").fill("cream", 3)


def _scales(face, ramp: str, base: int, seed: int = 0, edge: str = None, edge_step: int = 1) -> None:
    """Overlapping feather scallops, two texels wide, rows offset by one."""
    for y in range(face.h):
        for x in range(face.w):
            lx = (x + (y // 2)) % 2
            ly = y % 2
            step = base + (1 if ly == 0 and lx == 0 else 0)
            if ly == 1 and lx == 1:
                face.px(x, y, edge or ramp, edge_step if edge else base - 1)
            else:
                face.px(x, y, ramp, step)


def _eye_feather(p, key_shaft: str, key_eye: str) -> None:
    """One fan plume: a pearl quill with teal barbs, and the eyed disc at its end."""
    for name in ("north", "south"):
        face = p.face(key_shaft, name)
        for y in range(face.h):
            face.px(0, y, "teal", 1 if y % 2 else 2)
            face.px(1, y, "pearl", 2)
        face.row(-1, "pearl", 0)
        face = p.face(key_eye, name)
        face.fill("teal", 2)
        rim(face, "teal", top=3, bottom=1, left=1, right=1)
        face.px(0, 0, "pearl", 2)
        face.px(4, 0, "pearl", 2)
        face.rect(1, 1, 3, 4, "rosegold", 2)
        face.rect(1, 1, 3, 1, "rosegold", 3)
        face.glow(2, 2, 1, 2, step=4, under=3)
        face.glow(1, 3, 3, 1, step=2, under=2)
        face.px(2, 5, "pearl", 2)
    for name in ("east", "west", "up", "down"):
        p.face(key_shaft, name).fill("pearl", 1)
        p.face(key_eye, name).fill("teal", 1)


def opal_strutter(p) -> None:
    """Main mass pearl in overlapping scallops. Teal on the neck, crest and plume barbs; rose gold
    on the breast, beak and legs. Accent: the eye spots of the fan and train, the crest bobble, the eyes."""
    key = "body.torso"
    for i, name in enumerate(SIDES):
        _scales(p.face(key, name), "pearl", 2, i)
    for face in p.flanks(key):
        face.row(-1, "pearl", 0)
        face.rect(0, 4, 3, 3, "rosegold", 3)                             # blush carried round from the breast
    _scales(p.face(key, "up"), "pearl", 3, 4)
    p.face(key, "down").fill("pearl", 0)
    key = "body.breast"
    for name in ALL:
        face = p.face(key, name)
        face.fill("rosegold", 3)
    front = p.face(key, "north")
    _scales(front, "rosegold", 3, 5)
    front.row(0, "pearl", 3)
    front.row(-1, "rosegold", 1)
    key = "body.rump"
    for i, name in enumerate(SIDES):
        _scales(p.face(key, name), "pearl", 2, i + 3, edge="teal", edge_step=2)
    _scales(p.face(key, "up"), "pearl", 2, 6, edge="teal", edge_step=3)
    p.face(key, "down").fill("pearl", 0)
    # Neck and head.
    key = "neck.neck"
    for i, name in enumerate(SIDES):
        face = p.face(key, name)
        _scales(face, "teal", 2, i)
        face.rect(0, 0, face.w, 2, "pearl", 2)
        face.row(2, "teal", 3)
    p.face(key, "up").fill("pearl", 2)
    p.face(key, "down").fill("teal", 0)
    key = "neck.ruff"
    for name in ALL:
        face = p.face(key, name)
        face.fill("rosegold", 2)
        face.row(0, "rosegold", 3)
    key = "head.skull"
    for name in ALL:
        p.face(key, name).fill("pearl", 2)
    p.face(key, "up").fill("pearl", 3)
    p.face(key, "up").rect(1, 1, 2, 3, "teal", 2)
    for face in p.flanks(key):
        face.rect(0, 1, 4, 1, "teal", 2)                                 # eye stripe
        face.glow(1, 1, 1, 1, step=4, under=3)
        face.row(-1, "pearl", 1)
    front = p.face(key, "north")
    front.rect(1, 0, 2, 1, "teal", 2)
    front.row(-1, "pearl", 1)
    key = "head.beak"
    for name in ALL:
        p.face(key, name).fill("rosegold", 1)
    p.face(key, "up").fill("rosegold", 2)
    p.face(key, "north").fill("rosegold", 0)
    key = "head.crest"
    for name in ALL:
        face = p.face(key, name)
        for y in range(face.h):
            face.row(y, "teal", 3 if y % 2 else 1)
    key = "head.bobble"
    for name in ALL:
        face = p.face(key, name)
        face.fill("teal", 2)
        face.glow(max(0, face.w // 2 - 1) if face.w > 2 else 0, 0, 1 if face.w < 3 else 2, 1, step=4, under=3)
    # Wings.
    key = "wing_l.wing"
    for name in ("east", "west"):
        face = p.face(key, name)
        _scales(face, "pearl", 2, 7)
        face.row(0, "pearl", 3)
    for face in p.flanks(key):
        face.rect(5, 2, 4, 1, "teal", 2)                                 # two bars across the flight feathers
        face.rect(4, 4, 5, 1, "teal", 1)
        face.rect(7, 0, 2, 5, "rosegold", 2)
        face.rect(8, 1, 1, 3, "rosegold", 3)
    for name in ("north", "south", "up", "down"):
        p.face(key, name).fill("pearl", 1)
    # Train (folded) and fan (display).
    key = "train.train"
    top = p.top(key)
    for y in range(top.h):
        for x in range(top.w):
            top.px(x, y, "teal", 2 if x in (0, 4) else 1 if (x + y) % 2 else 2)
    top.col(2, "pearl", 2)
    for y in (2, 6, 9):
        top.rect(1, y, 3, 2, "rosegold", 2)
        top.glow(2, y, 1, 1, step=4, under=3)
    for face in p.flanks(key):
        for x in range(face.w):
            face.px(x, 0, "teal", 2 if x % 2 else 3)
            face.px(x, 1, "teal", 1 if x % 2 else 0)
    p.under(key).fill("teal", 0)
    p.face(key, "north").fill("teal", 1)
    p.face(key, "south").fill("teal", 1)
    key = "train.end"
    for name in ALL:
        p.face(key, name).fill("teal", 1)
    top = p.top(key)
    top.fill("teal", 2)
    top.col(1, "pearl", 2)
    top.rect(0, 2, 3, 2, "rosegold", 2)
    top.glow(1, 2, 1, 1, step=4, under=3)
    top.row(-1, "pearl", 3)
    _eye_feather(p, "fan.shaft", "fan.eye")
    _eye_feather(p, "fan_l1.shaft", "fan_l1.eye")
    # Legs.
    key = "leg_l.thigh"
    for i, name in enumerate(ALL):
        face = p.face(key, name)
        face.fill("pearl", 2)
        face.row(-1, "pearl", 0)
    for cube, step in (("shank", 2), ("foot", 1)):
        key = "leg_l." + cube
        for name in ALL:
            p.face(key, name).fill("rosegold", step)
    for name in SIDES:
        face = p.face("leg_l.shank", name)
        for y in range(1, face.h, 2):
            face.px(0, y, "rosegold", 0)                                 # scutes
    top = p.face("leg_l.foot", "up")
    top.px(1, 1, "rosegold", 0)


def _curls(face, base: int = 2, seed: int = 0, bottom: bool = True) -> None:
    """Cloud fleece: bright ground with small hooked shadows, like the curl of a cumulus."""
    face.fill("cloud", base)
    key = seed + face.x0 * 7 + face.y0 * 13
    for cy in range(0, face.h, 3):
        for cx in range((cy // 3) % 2 * 2, face.w, 4):
            turn = rnd(cx, cy, key)
            x = cx + (1 if turn > 0.5 else 0)
            face.px(x, cy + 1, "cloud", base - 1)
            face.px(x + 1, cy + 2, "cloud", base - 1)
            face.px(x + 2, cy + 1, "cloud", base - 2 if turn > 0.75 else base - 1)
            face.px(x + 1, cy, "cloud", base + 1)
    if bottom:
        for x in range(0, face.w, 2):
            if rnd(x, 7, key) > 0.4:
                face.px(x, face.h - 1, "cloud", base - 2)
                face.px(x + 1, face.h - 1, "cloud", base - 1)


def nimbus_calf(p) -> None:
    """Main mass the white cloud fleece (stages 1-3), with storm grey only as shadow curls, face and
    legs. Shorn (stage 0) it is a slim storm-grey calf with clipper lines. Dark hooves and nose.
    Accent: the horn buds and eyes."""
    key = "body.barrel"
    for name in ("east", "west"):
        face = p.face(key, name)
        for y in range(face.h):
            for x in range(face.w):
                step = 3 if y == 0 else 2 if x % 3 else 1                # clipper lines
                if y >= face.h - 2:
                    step = 4
                face.px(x, y, "storm", step)
    top = p.top(key)
    top.fill("storm", 3)
    top.rect(2, 0, 2, top.h, "storm", 2)
    for y in range(1, top.h, 3):
        top.rect(0, y, 6, 1, "storm", 2)
    p.under(key).fill("storm", 4)
    p.face(key, "north").fill("storm", 2)
    back = p.face(key, "south")
    back.fill("storm", 2)
    back.rect(2, 1, 2, 2, "storm", 4)
    key = "body.dewlap"
    for name in ALL:
        p.face(key, name).fill("storm", 4)
    p.face(key, "down").fill("storm", 2)
    # Fleece.
    for i, cube in enumerate(("heap", "crown", "curl_l", "curl_r", "bustle", "bib")):
        key = "fleece." + cube
        for j, name in enumerate(SIDES):
            _curls(p.face(key, name), 2, i * 5 + j)
        top = p.face(key, "up")
        _curls(top, 3, i * 5 + 4, bottom=False)
        face = p.face(key, "down")
        face.fill("cloud", 0)
        for x in range(0, face.w, 3):
            face.rect(x, 0, 1, face.h, "storm", 3)
    for face in p.flanks("fleece.heap"):
        face.rect(0, face.h - 1, face.w, 1, "cloud", 0)                  # the flat grey base of a cloud
        face.rect(2, face.h - 2, face.w - 4, 1, "cloud", 1)
    for name in ("north", "south"):
        face = p.face("fleece.heap", name)
        face.rect(0, face.h - 1, face.w, 1, "cloud", 0)
    # Head.
    key = "head.skull"
    for name in ALL:
        p.face(key, name).fill("storm", 3)
    front = p.face(key, "north")
    front.rect(2, 0, 2, 4, "cloud", 2)                                   # blaze
    front.rect(0, 2, 1, 2, "hoof", 1)
    front.rect(5, 2, 1, 2, "hoof", 1)
    front.glow(0, 2, 1, 1, step=3, under=2)
    front.glow(5, 2, 1, 1, step=3, under=2)
    front.row(-1, "storm", 2)
    for face in p.flanks(key):
        face.rect(0, 2, 2, 2, "hoof", 1)
        face.glow(0, 2, 1, 1, step=3, under=2)
        face.rect(2, 4, 3, 2, "storm", 2)
        face.row(0, "storm", 4)
    p.face(key, "up").fill("storm", 4)
    p.face(key, "down").fill("storm", 1)
    key = "head.muzzle"
    for name in ALL:
        p.face(key, name).fill("storm", 4)
    nose = p.face(key, "north")
    nose.rect(0, 0, 4, 1, "cloud", 2)
    nose.px(0, 1, "hoof", 2)
    nose.px(3, 1, "hoof", 2)
    nose.rect(1, 2, 2, 1, "hoof", 3)
    for ear in ("ear_l", "ear_r"):
        key = "head." + ear
        for name in ALL:
            p.face(key, name).fill("storm", 1)
        front = p.face(key, "north")
        front.rect(1 if ear == "ear_r" else 0, 0, 2, 1, "storm", 4)
        front.px(0 if ear == "ear_r" else 2, 1, "hoof", 3)
    for bud in ("bud_l", "bud_r"):
        key = "head." + bud
        for name in ALL:
            p.face(key, name).glow(0, 0, 1, 1, step=3, under=2)
    for cube in ("knot", "fringe"):
        key = "topknot." + cube
        for j, name in enumerate(SIDES):
            _curls(p.face(key, name), 2, 40 + j, bottom=False)
        _curls(p.face(key, "up"), 3, 44, bottom=False)
        p.face(key, "down").fill("cloud", 0)
    # Tail, legs, hooves, cuffs.
    key = "tail.tail"
    for name in ALL:
        p.face(key, name).fill("storm", 2)
    key = "tail.puff"
    for j, name in enumerate(ALL):
        _curls(p.face(key, name), 2, 50 + j, bottom=False)
    key = "leg_fl.leg"
    for name in SIDES:
        face = p.face(key, name)
        face.fill("storm", 2)
        face.col(0, "storm", 3)
        face.rect(0, 3, 2, 1, "storm", 1)                                # knee
        face.row(-1, "storm", 1)
    p.face(key, "up").fill("storm", 2)
    p.face(key, "down").fill("storm", 0)
    key = "leg_fl.hoof"
    for name in ALL:
        p.face(key, name).fill("hoof", 1)
    p.face(key, "north").px(0, 0, "hoof", 3)
    p.face(key, "up").fill("hoof", 2)
    key = "cuff_fl.cuff"
    for j, name in enumerate(SIDES):
        _curls(p.face(key, name), 2, 60 + j)
    _curls(p.face(key, "up"), 3, 64, bottom=False)
    p.face(key, "down").fill("cloud", 0)


PAINTERS = {
    "glimmer_hare": glimmer_hare,
    "opal_strutter": opal_strutter,
    "nimbus_calf": nimbus_calf,
}

if __name__ == "__main__":
    sys.exit(run_painters(PAINTERS, sys.argv[1:]))
