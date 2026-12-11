#!/usr/bin/env python3
"""Generate NeroCreatures' colony building for NeroColonies: the Menagerie (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0+) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroCreatures ships one chain there, the Menagerie, levels I to III, and a building morale file
(``data/nerocreatures/nerocolonies/morale/menagerie.json``) that raises the morale target of a colony with a
finished Menagerie a little, more for each level. Both are data only: NeroCreatures never depends on NeroColonies,
and nothing here gates a NeroCreatures block, item, creature or recipe.

What it is: a keeper's lodge where the colony's Beastkeepers tend their animals. A starsteel-floored barn with a
three-wide aisle from the south door, a plasma-glass skylight along the aisle, and stalls either side, each stall a
Nest against the wall with a Feeding Trough before it. Level I has two stalls, level II six, level III sixteen
(outer stall rows along both side walls). It opens places in the Beastkeeper and Rancher trades
(``nerocolonies:beastkeeper``, ``nerocolonies:rancher``). A Beastkeeper's building owns an animal pen work site,
so the colony fences and keeps a pen beside the Menagerie that grows with its level (7 x 7, 9 x 9, 11 x 11 in
NeroColonies 1.0.0). The pen holds the kinds in NeroColonies' ``nerocolonies:penned`` tag; NeroCreatures adds its
four livestock species to it (``data/nerocolonies/tags/entity_type/penned.json``, hand-written, not generated
here). NeroColonies' pen keeps an untamed, ownerless tamable animal of a penned kind and never tames it or gives it
an owner (see ``wiki/Colony-Menagerie.md``).

The colony never tames, owns, deploys or tracks a creature here, and nothing here writes player data:

- the Nest has no block entity and binds only a player's own pet or mount, when that player uses it;
- the Feeding Trough is placed empty; an empty trough does nothing, and a filled one feeds only husbanded
  NeroCreatures livestock, with no player cause. It never holds anything about a player.

Never placed: the Incubator (an egg in it is an ownership row), the Terrarium and Creature Plaque (they hold a
captured creature or a trophy), the Lure Beacon and Sonic Ward (they move creatures about), the Apex Altar
(it summons a boss) and the Ephemeral Crust.

The rules checked (``check``): the mod-building purity rule NeroColonies applies (only ``nerocreatures:``,
``nerolandcore:`` and ``nerocolonies:`` blocks plus air, only those namespaces as materials, at least one
material, never ``"stage": "founding"``, ``upgrade_to`` only inside ``nerocreatures``); every NeroCreatures block a
registered block with an item and on the safe list, every NeroCreatures material a registered item; NeroColonies'
default size limits; a full floor; a south entrance; a walkable way to every stall; block light of at least 1 on
every roofed cell a mob could stand on; no floating block; upgrades never shrink; the stalls of a level standing on
the same plot cell in every higher level (an upgrade never replaces a trough); more stalls per level; a bill that
rises per level; the two trades on every level; display names in ``en_us``; and the building morale file, one entry
per level with a rising ``bonus`` of 1 to 10. ``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands
centred on X and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "nerocreatures", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
MORALE_FILE = os.path.join(DATA, "morale", "menagerie.json")
LANG = os.path.join(RES, "assets", "nerocreatures", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "nerocreatures", "blockstates")
ITEMS = os.path.join(RES, "assets", "nerocreatures", "items")

OWN = "nerocreatures"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
TRADES = ["nerocolonies:beastkeeper", "nerocolonies:rancher"]


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


# --------------------------------------------------------------------------- blocks

# Building blocks: Neroland Core's plain full cubes, no block entity, nothing that moves, spreads or ticks.
FLOOR = core("starsteel_block")
WALL = core("nero_alloy_block")
TRIM = core("starsteel_block")          # corner posts and the eaves
WINDOW = core("plasma_glass_block")     # a steady block light of 4
SKYLIGHT = core("plasma_glass_block")   # the roof over the aisle
ROOF = core("nero_alloy_block")
LIGHT = core("void_crystal_block")      # a steady block light of 6, set into the floor

# The fittings: NeroCreatures' Nest (no block entity) and Feeding Trough (placed empty).
NEST = ns("nest")
TROUGH = ns("feeding_trough")
SAFE_FITTINGS = {NEST, TROUGH}
FIXTURES = SAFE_FITTINGS       # priced one for one, never move between levels, and reachable on foot

# NeroCreatures goods on the bill beyond the fittings: Lumen Dust for the lamps (level II up) and Lode Scute for
# the stall plating (level III). Both drop from creatures that also live in the Overworld (Lumen Moth, Lode
# Tortoise), so the bill can be paid without a planet mod.
EXTRAS = {
    1: [],
    2: [(ns("lumen_dust"), 4)],
    3: [(ns("lumen_dust"), 8), (ns("lode_scute"), 6)],
}

# --------------------------------------------------------------------------- the chain

H = 6                          # floor, three layers of room, roof, finials
PLOT = (15, 13)
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge (z = 12).
FOOTPRINTS = {1: (3, 6, 11, 12), 2: (2, 3, 12, 12), 3: (0, 0, 14, 12)}
AISLE = (6, 8)                 # plot x range of the aisle and the south door
RIDGE = 7                      # plot x of the skylight


def stalls(nest_x, trough_x, rows):
    return [(nest_x, z, trough_x) for z in rows]


# (level first placed, [(nest plot x, plot z, trough plot x)]). Troughs face the aisle side of their nest.
STALLS = [
    (1, stalls(4, 5, (9,)) + stalls(10, 9, (9,))),
    (2, stalls(4, 5, (5, 7)) + stalls(10, 9, (5, 7))),
    (3, stalls(4, 5, (3,)) + stalls(10, 9, (3,))
        + stalls(1, 2, (3, 5, 7, 9)) + stalls(13, 12, (3, 5, 7, 9))),
]

NAMES = {1: "Menagerie I", 2: "Menagerie II", 3: "Menagerie III"}
STAGE = {1: "settled", 2: "growing", 3: "growing"}
MORALE = {1: 1, 2: 2, 3: 3}
MAX_PER_COLONY = 2


def bid_of(level):
    return "menagerie_%d" % level


class B:
    """A voxel grid of a fixed footprint. Unset cells at or below CLEAR_UP_TO are air, above are holes."""

    def __init__(self, w, d):
        self.w = w
        self.d = d
        self.c = {}

    def inside(self, x, z):
        return 0 <= x < self.w and 0 <= z < self.d

    def set(self, x, y, z, s):
        if not self.inside(x, z) or y < 0 or y >= H:
            raise SystemExit("cell (%d,%d,%d) outside %dx%dx%d" % (x, y, z, self.w, H, self.d))
        self.c[(x, y, z)] = s

    def get(self, x, y, z):
        return self.c.get((x, y, z))

    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in rng(x0, x1):
            for y in rng(y0, y1):
                for z in rng(z0, z1):
                    self.set(x, y, z, s)


def menagerie(level):
    """One level of the Menagerie, in its own coordinates."""
    x0, z0, x1, z1 = FOOTPRINTS[level]
    w, d = x1 - x0 + 1, z1 - z0 + 1
    b = B(w, d)
    b.fill(0, 0, 0, w - 1, 0, d - 1, FLOOR)
    b.fill(0, 1, 0, w - 1, 3, d - 1, AIR)
    for x in range(w):
        for z in range(d):
            edge = x in (0, w - 1) or z in (0, d - 1)
            corner = x in (0, w - 1) and z in (0, d - 1)
            if edge:
                for y in (1, 2, 3):
                    b.set(x, y, z, TRIM if corner else WALL)
                side = x in (0, w - 1)
                # Windows: every other cell of the side walls and the north wall, never beside a corner.
                if not corner and ((side and 2 <= z <= d - 3 and z % 2 == 0)
                                   or (z == 0 and 2 <= x <= w - 3 and (x + x0) % 2 == 1)):
                    b.set(x, 2, z, WINDOW)
                b.set(x, 4, z, TRIM)
                b.set(x, 5, z, TRIM if corner else AIR)
            else:
                b.set(x, 4, z, SKYLIGHT if x + x0 == RIDGE else ROOF)
                # Air above the roof, so an upgrade clears the finials of the smaller level below.
                b.set(x, 5, z, AIR)
    # The door: the aisle's width, two high, through the south wall.
    for px in rng(*AISLE):
        for y in (1, 2):
            b.set(px - x0, y, d - 1, AIR)
        b.set(px - x0, 3, d - 1, TRIM)          # a starsteel lintel over the door
    for px in (AISLE[0] - 1, AISLE[1] + 1):
        b.set(px - x0, 2, d - 1, LIGHT)         # a lamp either side of the door
    for tier, placed in STALLS:
        if tier > level:
            continue
        for nx, pz, tx in placed:
            for px, state in ((nx, NEST), (tx, TROUGH)):
                if not (x0 < px < x1 and z0 < pz < z1):
                    raise SystemExit("level %d: %s at plot %d,%d is not inside the room" % (level, state, px, pz))
                if AISLE[0] <= px <= AISLE[1]:
                    raise SystemExit("level %d: %s at plot %d stands in the aisle" % (level, state, px))
                b.set(px - x0, 1, pz - z0, state)
    return b


# --------------------------------------------------------------------------- materials

def materials_for(level, states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one for one: the standing
    ones are kept, never re-laid. Lights and glass one for one; bulk building blocks at 45 % (rounded up), as
    NeroColonies prices its own; then the level's NeroCreatures goods. Largest first."""
    counts = {}
    for s in states:
        bid = block_id(s)
        if bid != AIR:
            counts[bid] = counts.get(bid, 0) + 1
    before = {}
    for s in lower_states:
        bid = block_id(s)
        if bid in FIXTURES:
            before[bid] = before.get(bid, 0) + 1
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in (LIGHT, WINDOW):
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.extend(EXTRAS[level])
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(H):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.nerocreatures.%s" % bid_of(level), "category": "farm", "stage": STAGE[level],
           "priority": 60 + level, "max": MAX_PER_COLONY, "level": level}
    if level < 3:
        doc["upgrade_to"] = "nerocreatures:%s" % bid_of(level + 1)
    doc["unlocks"] = list(TRADES)
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": 3}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(level, grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def morale_text():
    lines = ["{", '  "buildings": [']
    for i, level in enumerate(LEVELS):
        lines.append('    {"building": "nerocreatures:%s", "bonus": %d}%s'
                     % (bid_of(level), MORALE[level], "," if i < len(LEVELS) - 1 else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block"}
LIGHTS = {core("void_crystal_block"): 6, core("plasma_glass_block"): 4}
STAGES = ("settled", "growing", "thriving")


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def walk(doc):
    """Cells a walker reaches from the south edge: standing cells with ground below and two clear cells, stepping
    up or down one block."""
    g = grid_of(doc)
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; the room is
    open)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light (hostile mobs
    spawn only at block light 0)."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.get(fx, 1, fz) == AIR and b.get(fx, 0, fz) == FLOOR]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.set(fx, 0, fz, LIGHT)
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("unlocks") != TRADES:
        problems.append("unlocks %r, not the Beastkeeper and Rancher trades" % doc.get("unlocks"))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN and not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                                 and os.path.exists(os.path.join(ITEMS, name + ".json"))):
            problems.append("unknown NeroCreatures block or block without an item: %s" % b)
        elif nsp == OWN and b not in SAFE_FITTINGS:
            problems.append("NeroCreatures block %s is not safe for a colony to place" % b)
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies":
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no NeroCreatures material on the bill")
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    for (x, y, z), s in g.items():
        if block_id(s) not in FIXTURES:
            continue
        near = any((x + dx, y + dy, z + dz) in seen for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                   for dy in (-1, 0, 1))
        if not near:
            problems.append("%s at %d,%d,%d cannot be reached on foot" % (block_id(s), x, y, z))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fitted_cells(doc, plot_w, plot_d):
    """Every fitted cell as (state, plot x, y, plot z): the level centred on X, flush with the south edge."""
    W, D, _ = dims(doc)
    x0, z0 = (plot_w - W) // 2, plot_d - D
    return {(s, x + x0, y, z + z0) for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def count(doc, blocks):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in blocks)


def check_chain(docs):
    """A lower level's stalls stand, in the same state, in every higher level; each level adds stalls; the bill
    rises."""
    problems = []
    top = docs[bid_of(3)]
    pw, pd, _ = dims(top)
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for lower in LEVELS:
        for upper in LEVELS:
            if upper <= lower:
                continue
            a = fitted_cells(docs[bid_of(lower)], pw, pd)
            b = fitted_cells(docs[bid_of(upper)], pw, pd)
            if not a <= b:
                problems.append("%s: stalls move in %s: %s" % (bid_of(lower), bid_of(upper), sorted(a - b)))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if count(doc, FIXTURES) <= count(below, FIXTURES):
            problems.append("%s: no more stalls than the level below" % bid_of(level))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
    return problems


def check_morale(text):
    problems = []
    doc = json.loads(text)
    entries = doc.get("buildings", [])
    if [e.get("building") for e in entries] != ["nerocreatures:%s" % bid_of(level) for level in LEVELS]:
        problems.append("morale: names %r, not each level once in order" % [e.get("building") for e in entries])
    bonuses = [e.get("bonus") for e in entries]
    if any(not isinstance(v, int) or not 1 <= v <= 10 for v in bonuses):
        problems.append("morale: bonus outside 1 to 10: %r" % bonuses)
    elif any(b2 <= b1 for b1, b2 in zip(bonuses, bonuses[1:])):
        problems.append("morale: bonus does not rise per level: %r" % bonuses)
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-12s %-8s %-8s %-7s %5s %s" % ("id", "category", "stage", "WxDxH", "bill", "stalls"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-12s %-8s %-8s %-7s %5d %d nests, %d troughs" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            count(d, {NEST}), count(d, {TROUGH})))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, menagerie(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    morale = morale_text()
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + [(MORALE_FILE, morale)]):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        os.makedirs(os.path.dirname(MORALE_FILE), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + [(MORALE_FILE, morale)]:
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and the building morale file" % len(docs))
    for path in list(texts) + [MORALE_FILE]:
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.nerocreatures.%s" % bid_of(level): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s" % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale(morale):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
