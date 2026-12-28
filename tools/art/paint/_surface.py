"""Shared surface brushes for the large painters (titans, conservatory species).

Every brush takes a ``Face`` and draws only ramp steps through it, so baked light and the palette
rules still hold. The patterns are seeded from the face's place on the sheet: the same spec always
paints the same texels, and two faces of one cube never repeat each other.
"""

from __future__ import annotations


def rnd(x: int, y: int, seed: int = 0) -> float:
    """A fixed pseudo-random 0..1 for a texel (integer hash; no ``random`` module, no float drift)."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n ^= n >> 16
    return (n & 0xFFFF) / 65536.0


def _key(face) -> int:
    return face.x0 * 31 + face.y0 * 17


def blot(face, ramp: str, base: int, cluster: int = 3, seed: int = 0, light: float = 0.22,
         dark: float = 0.25, y0: int = 0, y1: int = None) -> None:
    """Mottled mass: staggered clusters, most at ``base``, some one step up or down."""
    key = _key(face) + seed
    y1 = face.h if y1 is None else y1
    for y in range(y0, y1):
        row = y // cluster
        shift = (row % 2) * (cluster // 2 + 1)
        for x in range(face.w):
            r = rnd((x + shift) // (cluster + (row % 3 == 0)), row, key)
            step = base + (1 if r > 1 - light else -1 if r < dark else 0)
            face.px(x, y, ramp, step)


def rim(face, ramp: str, top: int = None, bottom: int = None, left: int = None, right: int = None) -> None:
    if top is not None:
        face.row(0, ramp, top)
    if bottom is not None:
        face.row(-1, ramp, bottom)
    if left is not None:
        face.col(0, ramp, left)
    if right is not None:
        face.col(-1, ramp, right)


def cracks(face, ramp: str, step: int, count: int, seed: int = 0, length: int = 8) -> None:
    """Dark fissures: short walks that run mostly down and wander sideways."""
    key = _key(face) + seed
    for i in range(count):
        x = int(rnd(i, 1, key) * face.w)
        y = int(rnd(i, 2, key) * max(1, face.h - 2))
        run = 3 + int(rnd(i, 3, key) * length)
        for j in range(run):
            face.px(x, y, ramp, step)
            turn = rnd(i, 10 + j, key)
            if turn < 0.3:
                x -= 1
            elif turn > 0.7:
                x += 1
            else:
                y += 1
            if turn < 0.3 or turn > 0.7:
                face.px(x, y, ramp, step)
                y += 1 if rnd(i, 40 + j, key) > 0.5 else 0
            if not (0 <= x < face.w and 0 <= y < face.h):
                break


def strata(face, ramp: str, steps, thick: int = 3, seed: int = 0, y0: int = 0, y1: int = None,
           fault: int = 0) -> None:
    """Layered rock: bands of uneven thickness; ``fault`` shifts them at a few columns."""
    key = _key(face) + seed
    y1 = face.h if y1 is None else y1
    edges = []
    y = y0
    band = 0
    while y < y1:
        t = max(1, thick + int(rnd(band, 5, key) * 3) - 1)
        edges.append((y, min(y1, y + t), steps[int(rnd(band, 6, key) * len(steps)) if band % 2 else band % len(steps)]))
        y += t
        band += 1
    offsets = [0] * face.w
    if fault:
        off = 0
        for x in range(face.w):
            if rnd(x // 7, 9, key) > 0.72 and x % 7 == 0:
                off = int(rnd(x, 8, key) * (fault * 2 + 1)) - fault
            offsets[x] = off
    face.rect(0, y0, face.w, y1 - y0, ramp, steps[0])
    for a, b, step in edges:
        for yy in range(a, b):
            for x in range(face.w):
                yt = yy + offsets[x]
                if y0 <= yt < y1:
                    face.px(x, yt, ramp, step)
        if b - a >= 2:
            for x in range(face.w):
                yt = a + offsets[x]
                if y0 <= yt < y1 and rnd(x // 4, a, key) > 0.35:
                    face.px(x, yt, ramp, step + 1)


def cap(face, ramp: str, step: int, depth: int = 2, drip: int = 5, seed: int = 0, shade: bool = True) -> None:
    """A growth spilling over the top edge: a solid band and 2-texel drips of uneven length."""
    key = _key(face) + seed
    face.rect(0, 0, face.w, depth, ramp, step)
    face.row(0, ramp, step + 1)
    for x in range(0, face.w, 2):
        run = int(rnd(x // 2, 1, key) * (drip + 1))
        if rnd(x // 6, 2, key) > 0.6:
            run = min(drip, run + 2)
        if run:
            face.rect(x, depth, 2, run, ramp, step if rnd(x, 3, key) > 0.4 else step - 1)
            if shade:
                face.rect(x, depth + run, 2, 1, ramp, step - 2)


def turf(face, ramp: str, base: int, seed: int = 0, dirt: str = None, flower: str = None) -> None:
    """A grown-over top: mottled green, blade flecks in pairs, optional bare patches and blossoms."""
    key = _key(face) + seed
    blot(face, ramp, base, 3, seed, light=0.3, dark=0.25)
    for i in range(max(1, face.w * face.h // 40)):
        x = int(rnd(i, 21, key) * (face.w - 1))
        y = int(rnd(i, 22, key) * (face.h - 1))
        face.rect(x, y, 1, 2, ramp, base + 2)
    if dirt:
        for i in range(max(1, face.w * face.h // 420)):
            x = int(rnd(i, 31, key) * max(1, face.w - 5))
            y = int(rnd(i, 32, key) * max(1, face.h - 4))
            face.rect(x + 1, y, 3, 1, dirt, 2)
            face.rect(x, y + 1, 5, 2, dirt, 2)
            face.rect(x + 1, y + 3, 3, 1, dirt, 1)
            face.rect(x + 2, y + 1, 2, 1, dirt, 3)
    if flower:
        for i in range(max(1, face.w * face.h // 260)):
            x = int(rnd(i, 41, key) * max(1, face.w - 2))
            y = int(rnd(i, 42, key) * max(1, face.h - 2))
            face.rect(x, y, 2, 2, flower, 4)
    rim(face, ramp, top=base + 1, bottom=base - 1, left=base + 1, right=base - 1)


def plates(face, ramp: str, base: int, pw: int, ph: int, seed: int = 0, rivet: bool = True, stagger: bool = True) -> None:
    """Shell or armour plates: lit upper-left edges, a shadowed seam, a rivet in each corner."""
    key = _key(face) + seed
    for y in range(face.h):
        row = y // ph
        shift = (pw // 2) * (row % 2) if stagger else 0
        for x in range(face.w):
            col = (x + shift) // pw
            lx, ly = (x + shift) % pw, y % ph
            step = base + (1 if rnd(col, row, key) > 0.7 else 0)
            if ly == ph - 1 or lx == pw - 1:
                step = base - 2
            elif ly == 0 or lx == 0:
                step = base + 1
            elif rivet and lx == 1 and ly == 1 and pw >= 5 and ph >= 4:
                step = base + 2
            face.px(x, y, ramp, step)


def strands(face, ramp: str, steps, y0: int = 0, y1: int = None, width: int = 2, seed: int = 0, ragged: int = 0) -> None:
    """Hanging fibre: columns of ``width`` texels cycling through ``steps``; ``ragged`` frays the hem
    (the gaps are painted in the darkest step, since a cutout face may not have holes)."""
    key = _key(face) + seed
    y1 = face.h if y1 is None else y1
    for x in range(0, face.w, width):
        step = steps[int(rnd(x // width, 4, key) * len(steps))]
        end = y1 - (int(rnd(x // width, 5, key) * (ragged + 1)) if ragged else 0)
        face.rect(x, y0, width, max(0, end - y0), ramp, step)
        face.rect(x, end, width, y1 - end, ramp, min(steps) - 2)


def ribs(face, ramp: str, base: int, period: int, vertical: bool = True, lit: int = 1, dark: int = -1) -> None:
    """Regular ribbing: a lit line, the body, then a dark line every ``period`` texels."""
    for y in range(face.h):
        for x in range(face.w):
            i = (x if vertical else y) % period
            face.px(x, y, ramp, base + (lit if i == 0 else dark if i == period - 1 else 0))


def shade_down(face, ramp: str, top: int, bottom: int, seed: int = 0) -> None:
    """A soft vertical falloff from ``top`` to ``bottom`` with broken (2-texel) band edges."""
    key = _key(face) + seed
    span = abs(top - bottom) + 1
    sign = 1 if bottom > top else -1
    for y in range(face.h):
        for x in range(face.w):
            f = y * span / float(face.h) + (rnd(x // 2, y // 2, key) - 0.5) * 0.9
            face.px(x, y, ramp, top + sign * max(0, min(span - 1, int(f))))


def gem(face, accent: str = None, seed: int = 0) -> None:
    """A glowing crystal facet: a bright edge, a lit half and a deep half, with a few inner glints."""
    key = _key(face) + seed
    half = (face.w + 1) // 2
    for y in range(face.h):
        for x in range(face.w):
            step = 3 if x < half else 2
            if x == 0 or y == 0:
                step = 4
            elif x == face.w - 1 or y == face.h - 1:
                step = 1
            elif rnd(x // 2, y // 3, key) > 0.8:
                step = 4 if x < half else 3
            face.glow(x, y, 1, 1, step=step, under=max(0, step - 2), accent=accent)
