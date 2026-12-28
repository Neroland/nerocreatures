# Colony Menagerie

Since 0.9.0 NeroCreatures ships a building for NeroColonies: the **Menagerie**, a keeper's lodge where the
colony's Beastkeepers tend their animals. A colony can build it in three levels, from a small lodge with two
stalls to a long hall of sixteen. (This is a colony building; the creative showcase that `/nerocreatures gallery`
builds is a different thing, see [Menagerie](Menagerie.md).)

The Menagerie is **data only**. It adds no new block, item, creature or recipe to NeroCreatures, and NeroCreatures
does not depend on NeroColonies: without NeroColonies 1.0.0 or later the files are simply never read. The same holds
for the livestock entries NeroCreatures adds to NeroColonies' pen tag (since 0.10.0).

## The building

| Level | Size (W x D x H) | Stage | Stalls |
| --- | --- | --- | --- |
| Menagerie I | 9 x 7 x 6 | Settled | 2: one either side of the aisle |
| Menagerie II | 11 x 10 x 6 | Growing | 6: two more rows either side |
| Menagerie III | 15 x 13 x 6 | Growing | 16: an outer row of four stalls along each side wall, and one more pair at the north end |

The lodge has a Starsteel floor, Nero Alloy walls with Starsteel corner posts and eaves, Plasma Glass windows, a
Plasma Glass skylight along the length of its three-wide aisle, and Void Crystal lamps set into the floor and either
side of the south door, all from Neroland Core. Each stall is a [Nest](Habitat-Blocks.md#nest) against the wall
with a [Feeding Trough](Habitat-Blocks.md#feeding-trough) before it, facing the aisle.

Each level is an upgrade of the one before: every nest and trough already standing stays where it is, and the
colony only adds what is new. The colony builds it like any other mod building: it starts only when the whole bill
is in colony storage. A colony may have two Menageries.

### The bill

| Level | Neroland Core | NeroCreatures |
| --- | --- | --- |
| Menagerie I | 50 Starsteel Blocks, 38 Nero Alloy Blocks, 12 Plasma Glass Blocks, 3 Void Crystal Blocks | 2 Nests, 2 Feeding Troughs |
| Menagerie II | 74 Starsteel Blocks, 66 Nero Alloy Blocks, 17 Plasma Glass Blocks, 5 Void Crystal Blocks | 4 Nests, 4 Feeding Troughs, 4 Lumen Dust |
| Menagerie III | 117 Starsteel Blocks, 113 Nero Alloy Blocks, 26 Plasma Glass Blocks, 9 Void Crystal Blocks | 10 Nests, 10 Feeding Troughs, 8 Lumen Dust, 6 Lode Scutes |

Nests and Feeding Troughs are crafted from vanilla items. Lumen Dust and Lode Scutes drop from the Lumen Moth and
the Lode Tortoise, which also live in the Overworld (see [Spawning](Spawning.md#overworld-spawns)), so the
Menagerie can be built without a planet mod.

## What it does for the colony

- Every level opens places in NeroColonies' **Beastkeeper** and **Rancher** trades, the same as the Kennel. How
  many of each a colony may have is set by those trades, not by the Menagerie.
- Like any Beastkeeper's building, it **owns an animal pen**: the colony finds ground near it, fences it with one
  gate, and its Beastkeepers herd, breed and (if the server allows) cull the animals in it while the Rancher
  gathers, shears and milks. The pen grows with the Menagerie's level. Which animals a pen keeps is NeroColonies'
  `nerocolonies:penned` tag (cows, sheep, pigs and chickens, plus NeroCreatures' livestock, see below); see
  NeroColonies' own wiki for the pen.
- It **raises the colony's morale** a little: **+1** for level I, **+2** for level II and **+3** for level III, in
  morale points on NeroColonies' 0 to 100 scale. Only the best morale building counts, never a sum, and a server
  can lower or turn off the bonus with NeroColonies' `moraleBuildingBonusCap` and `moraleBuildingBonus` settings.

## NeroCreatures' creatures and the pen

NeroCreatures adds its **livestock** species to NeroColonies' `nerocolonies:penned` tag, so a
colony pen (the one beside a Menagerie, or any other Beastkeeper's pen) keeps them alongside the cows and sheep:

| Species | What the pen does with it |
| --- | --- |
| Lode Tortoise | Herded, kept and culled. A pair fed its Moss Block lays a Lode Tortoise egg, which the colony gathers into storage; it hatches only in your own [Incubator](Habitat-Blocks.md#incubator). |
| Mossback | Herded, bred on Fern or Short Grass, culled; its drops are gathered. |
| Prism Stag | Herded, bred on Amethyst Shards, culled; shed antlers lying in the pen are gathered. |
| Rime Yak | Herded, bred on Sweet Berries, culled. The colony's Rancher shears and milks only vanilla sheep and cows, so the yak's wool and milk are still yours to take. |
| Opal Strutter, Nimbus Calf | Herded and kept. These [rare species](Rare-Species.md) breed only in a [Conservatory](Conservatory.md), so a pen never breeds them. |

The pens need NeroColonies 1.0.0 or later. Pets (Glacite Wisp, Xertz Forager and the other tameable species),
mounts, hostile and neutral creatures and bosses are not in the tag and a colony pen leaves them alone.

The colony stays entirely out of NeroCreatures' ownership. A colony pen keeps only an untamed animal with no owner,
and always leaves a tame or owned one alone. It never tames a creature, never gives it an owner, never spends
anyone's pet cap and writes no ownership row: it breeds a pair with no player behind it, so the young are born wild
(husbanded only if a parent was). Penned livestock still count against the
[population caps](Spawning.md). An animal inside a colony pen is marked as kept by the colony, the same flag a name
tag sets, so it does not despawn out of the pen.

You can keep your own livestock at a Menagerie yourself. Its Feeding Troughs work as anywhere else: fill one with a
species' breeding food and it pairs up **husbanded** livestock within 6 blocks (see
[Livestock and Breeding](Livestock-and-Breeding.md)). Its Nests home your own pet or mount when you use them.

## What is not in it, and why

- **No Incubator.** An egg in an incubator is held in its owner's ownership row.
- **No Terrarium or Creature Plaque.** They hold a captured creature or a trophy someone put in.
- **No Lure Beacon or Sonic Ward.** They draw creatures in or drive them off.
- **No Apex Altar.** It summons a boss.

You can still place any of them in a colony yourself: they work there exactly as anywhere else.

## Privacy

The Menagerie stores nothing about anyone. A Nest placed by a colony builder has no owner and binds only the
creature of the player who uses it; a Feeding Trough is placed empty and never records who fills it. See
[Privacy](Privacy.md).

## For pack makers

The blueprints are under `data/nerocreatures/nerocolonies/blueprints/menagerie_{1,2,3}.json`, and the morale bonus
is in `data/nerocreatures/nerocolonies/morale/menagerie.json`:

```json
{
  "buildings": [
    {"building": "nerocreatures:menagerie_1", "bonus": 1},
    {"building": "nerocreatures:menagerie_2", "bonus": 2},
    {"building": "nerocreatures:menagerie_3", "bonus": 3}
  ]
}
```

The livestock entries are in `data/nerocolonies/tags/entity_type/penned.json` (`"replace": false`); a data pack
can add to or override that tag like any other.

A data pack can replace the blueprints and the morale file; NeroColonies checks them when it loads them and drops a file that breaks its rules,
with the reason in its log.

## See also

- [Habitat Blocks](Habitat-Blocks.md) — the Nest and the Feeding Trough
- [Livestock and Breeding](Livestock-and-Breeding.md) — husbanded livestock and breeding foods
- [Menagerie](Menagerie.md) — the creative showcase, a different thing with the same name
