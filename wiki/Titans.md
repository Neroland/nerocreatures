# Titans

A titan is a creature as big as a house that wanders the open land. Every world can have one. It
minds its own business, it never breaks a block, and it fights back only when somebody attacks it. A
group with a **Hunt Horn** can bring one down for materials no other creature drops.

| Titan | Health | Lives in | Weak points | Special drop |
| --- | --- | --- | --- | --- |
| **Mountainback** | 500 | Greenxertz, Nyxara; overworld plains, hills and woods | 6 back crystals | |
| **Stiltstrider** | 450 | Mars, Cindara, Luna; overworld deserts, savannas, badlands and swamps | 4 knees | |
| **Skyrafter** | 400 | Glacira, Luna; overworld snow, peaks and jungles | 4 sails | Sky Sail |

![A Mountainback walking across a plain](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/mountainback.png)

![A Stiltstrider on its four long legs](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/stiltstrider.png)

![A Skyrafter in the air with its sails spread](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/skyrafter.png)

You don't need any other mod to meet one: the overworld has its own habitats for all three.

## Finding one

- The first titan comes to a world about half a day (10 minutes of play) after the first player does,
  a few hundred blocks away from somebody. It then roams, also while nobody is near.
- There is never more than one in a world. It is remembered with its health and its broken parts, so
  you can leave and come back to the same titan.
- Within 600 blocks the [Field Scanner](Field-Scanner-and-Bestiary.md)'s field report tells you which
  way its footprints lead, or which way its shadow passed.
- Blow a **Hunt Horn**: a titan within 1,000 blocks answers with a direction and a rough distance.
- Titans keep out of oceans and protected land, and never cross the world border.

## The Hunt Horn

| Item | Recipe |
| --- | --- |
| Hunt Horn | 3 Copper Ingots, 2 Lode Scutes and 1 Lumen Dust |

Lode Tortoises and Lumen Moths drop what you need, and both also live in the overworld.

Blow it within **64 blocks** of a titan to **call the hunt**. Everybody within 96 blocks sees the
titan's health bar, and from then on every hit you land counts towards your share. The horn does not
wear out. A hunt is given up after three minutes with nobody near.

Attacking a titan without calling the hunt works too, but then it drops only its small loot.

![A called hunt: the health bar of a Mountainback at the top of the screen](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/titan_hunt.png)

## The fight

**Weak points first.** While any weak point holds, a hit on the body does only 20% of its damage. Hit
the glowing places instead. When the last one breaks, the titan **staggers** for 15 seconds and takes
full damage. After that its body takes 60%.

![A staggered Mountainback lying on the ground](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/titan_staggered.png)

**Three phases.** At 60% and 25% health it staggers for a moment, then attacks more often.

**Every big attack warns you** for more than a second, and the titan stays low after its heaviest
ones. That is when a sword reaches its weak points. Arrows reach them any time.

| Titan | Attack | What you see | What to do |
| --- | --- | --- | --- |
| Mountainback | Stomp | it rears, dust rings the ground | jump over the shock ring |
| Mountainback | Boulder shed | stones patter down, sparks at your feet | move away from where you stand |
| Stiltstrider | Leg sweep | a leg draws back, dust along the arc | step back, or run in under its belly |
| Stiltstrider | Dust curtain | dust all around its feet | leave the cloud, or use the time: it kneels |
| Skyrafter | Gust | wind streams towards it | get beside it |
| Skyrafter | Ice shards | frost under its belly | keep moving sideways |

A Skyrafter with all four sails torn comes down and does not fly again in that fight.

- **More hunters make it tougher**, but always by less than they add; pets do not count as hunters. The count stops at eight.
- It only goes for those who fight it. People, pets and villagers who just watch are not hurt.
- Left alone for a minute it starts to heal, about 4% of its health a minute. Broken parts grow back ten
  minutes after the last hit, but not during a hunt.
- Only players, and things that belong to players, can hurt it. Lava, falling and other mobs do nothing.

## What a hunt pays

Every titan drops 1–2 Titan Plates and 1–2 Titan Sinew where it fell. A Skyrafter drops a Sky Sail
half the time.

A **called hunt** pays each hunter on top, with the same rules as a
[summoned boss fight](Bosses.md#the-contribution-reward-rule). Your share is your damage divided by
everybody's.

| Your share | You get |
| --- | --- |
| any | 2 Titan Plates, 2 Titan Sinew, 2 Refined Crystal; from a Skyrafter also 1 Sky Sail |
| 5% or more | plus your share of 10 Titan Plates, 8 Titan Sinew, 12 Refined Crystal; from a Skyrafter also of 4 Sky Sails |
| 25% or more | plus 1 more Titan Plate |

`dropRateMultiplier` scales the hunt's pay. All three materials can hang on a
[Creature Plaque](Habitat-Blocks.md#creature-plaque) as trophies.

After a titan falls, the next one comes to that world five days later (`titanReturnDays`).

## What to make of it

| Item | Recipe | What it does |
| --- | --- | --- |
| Titan Harness | 6 Titan Plates, 2 Titan Sinew | Chest piece as strong as diamond, tougher, and a quarter of all knockback is gone. |
| Sky Sail Glider | 3 Sky Sails, 1 Titan Plate, 2 Titan Sinew | Opens by itself after a two-block fall and carries you where you look, sinking slowly. Sneak to fold it. |

Both are worn on the chest. On Minecraft 1.21.1 and older you hold them in the off hand instead. See
[Gear](Gear.md).

![A Titan Harness, a Sky Sail Glider worn, and the same glider in the air](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/titan_gear.png)

## Milestones

Taking part in a called hunt that is won opens `nerocreatures:first_titan_hunt` and
`nerocreatures:titan/mountainback`, `titan/stiltstrider` or `titan/skyrafter`, and completes that
titan's **Studied** entry in the Bestiary. Quest packs can read them; they never lock anything.

The Bestiary scan works from 48 blocks away for titans, so you don't have to stand under one.

## Settings

| Key | Default | Range | What it does |
| --- | --- | --- | --- |
| `titansEnabled` | true | | Titans roam. false = none comes, and one that is there stays out of sight until this is on again. |
| `titanReturnDays` | 5 | 1-100 | Minecraft days until the next titan after one fell. |
| `huntHornCooldownSeconds` | 30 | 1-3600 | Seconds between two calls of the Hunt Horn. |
| `titanGliderSinkPercent` | 12 | 5-60 | How fast the Sky Sail Glider sinks, in hundredths of a block a tick. |

Where a titan arrives is set by the biome tags `nerocreatures:titan/mountainback`,
`nerocreatures:titan/stiltstrider` and `nerocreatures:titan/skyrafter`. A pack can add its own
biomes. Titans don't count towards the population caps.

Operators have [`/nerocreatures titan`](Commands.md#nerocreatures-titan).

## For other mods: `nerocreatures:titan_felled`

Every titan's fall is published once on Neroland Core's threshold event bus:

```text
channel   nerocreatures:titan_felled
scope     the dimension id, as a string (e.g. "minecraft:overworld")
value 1, threshold 1, rising true
```

The scope is a place, never a person.

## What is stored

The titans' own record holds world data only: which titan is in which world, where it is, how it is
doing and when the next one comes. No player is in it. A called hunt uses the same short-lived damage
totals as a summoned boss fight, deleted when the hunt ends. See [Data storage](Data-Storage.md).

## See also

- [Bosses and the Apex Altar](Bosses.md)
- [Drop Map](Drop-Map.md)
- [Gear](Gear.md)
