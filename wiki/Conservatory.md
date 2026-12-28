# Conservatory

A conservatory is a glass house for your animals. Build any closed room with a good share of glass in the roof,
put a **Conservatory Heart** in it, and make the animals inside comfortable. The young grow faster, eggs hatch
faster, traits come out better, and in a really good one a pair may lay the egg of a
[rare species](Rare-Species.md) that lives nowhere else.

![A conservatory of glass and wood seen from outside](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/conservatory.png)

## The Conservatory Heart

Craft it from three glass, two amethyst shards, one Lumen Dust, two copper ingots and one moss block. Place it
anywhere inside the room and use it: it measures the room and shows you what it found. It lights up while the room
counts.

![Inside a conservatory, with plants, water and three rare animals](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/conservatory_inside.png)

## What counts as a room

The room can have any shape, with corners, pillars and more than one floor. It needs:

- **Walls, a floor and a roof all round.** Any full block will do, and so do slabs, stairs, walls and glass panes.
  Doors, trapdoors and fence gates count as closed even while they stand open.
- **Light from above.** At least 40% of the roof must let the light in. Glass does; tinted glass and leaves do not.
- **Room to move.** At least 9 blocks of floor, and at most 4,096 blocks of space.

Something wrong? The heart tells you what, and for a gap it says where ("There is a gap 5 up, 3 north of the heart")
and shows glints in it for a few seconds.

The heart measures again every ten seconds, so you can build while it watches. One room needs one heart; if there
are more, the lowest one works.

## Comfort

Comfort runs from 0 to 100 and is made of six parts. The heart's screen shows every part and what would raise it.

| Part | Points | Full marks for |
| --- | --- | --- |
| Space | 25 | 12 blocks of floor for each animal |
| Light | 15 | a bright room: glass overhead, or lamps inside |
| Plants | 20 | one plant for every 5 blocks of floor (at least 4) |
| Water | 10 | 4 blocks of open water |
| Food | 15 | a [Feeding Trough](Habitat-Blocks.md#feeding-trough) with food in it |
| Variety | 15 | 3 kinds of animals and 3 kinds of plants |

Night does not lower the light. Flowers, crops, saplings, leaves, vines, mushrooms and water plants all count as
plants (block tag `nerocreatures:conservatory_plants`). Up to 24 pets, mounts and livestock of this mod count as
residents.

![The screen of a Conservatory Heart, with the six parts of the comfort](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/conservatory_screen.png)

## What comfort does

- **Growth.** The young grow faster, parents rest for a shorter time, and eggs in an
  [Incubator](Habitat-Blocks.md#incubator) inside the room hatch faster: up to twice as fast at comfort 100.
- **Power.** Connect Nero energy to the heart (20 a tick) and it adds half as much growth again. A conservatory
  works without power too.
- **Traits.** Every young animal has a chance of a second [trait](Traits.md) roll, up to 35% at comfort 100, and
  keeps the better of the two.
- **Home.** Livestock inside counts as kept, so it never despawns.
- **Comfort 60:** rare species breed.
- **Comfort 70:** two matching species may lay a [rare egg](Rare-Species.md#how-to-get-one).

## Settings

| Key | Default | Range | What it does |
| --- | --- | --- | --- |
| `conservatoryEnabled` | true | | false = hearts do nothing. |
| `conservatoryMaxCells` | 4096 | 256-4096 | The largest room one heart can tend, in blocks of space. |
| `conservatoryGrowthFactor` | 2.0 | 1-4 | Growth speed at comfort 100 without power. 1 = no bonus. |
| `conservatoryRareChance` | 0.15 | 0-1 | The chance of a rare egg for each matching pair. 0 = never. |
| `conservatoryEnergyPerTick` | 20 | 0-10000 | Energy a powered heart uses each tick. 0 = power ignored. |

A heart stores nothing about you or your animals, and it never loads a part of the world.

## See also

- [Rare Species](Rare-Species.md)
- [Livestock and Breeding](Livestock-and-Breeding.md)
- [Habitat Blocks](Habitat-Blocks.md)
