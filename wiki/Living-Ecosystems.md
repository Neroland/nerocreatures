# Living Ecosystems

The wild has a life of its own. Hunt too much in one place and it goes quiet for a while. Creatures
build nests, raise their young there and guard the ground around them. Herds walk from one grazing
ground to the next, whether you are there or not. Your Field Scanner tells you how things stand.

## The wild balance

Every region of **8 x 8 chunks** keeps two levels from 0 to 100, one for its **grazers** and one for its
**predators**. Ordinary country sits at 50.

- When a wild creature dies, its side falls: 2 points for a grazer, 3 for a predator, and **twice as much
  when a player killed it**. Creatures that belong to somebody, or carry a name, never count.
- Taking an egg from a wild nest costs its side 1 point, destroying the nest 8.
- Each Minecraft day a region moves 8 points back towards 50.
- The two sides need each other. With few predators about, the grazers climb to 75. With few grazers, the
  predators turn bold first: they show up more often and notice prey from further away. Then they
  starve and grow fewer.
- A scarce side spawns less, a plentiful one more: from a quarter of the usual to twice as much.

So a region recovers by itself in about a week, and moving your hunting ground around is worth it.

A **healthy grove** of living trees, from a mod that has them, is good for the country around it: day by day both
levels climb, up to 70. The region goes back to ordinary when the grove is gone or ails.

## Wild nests

Now and then a group that has just appeared settles down and builds a **wild nest**. A nest has up to three eggs
and a few residents. While a player is within 64 blocks it lays or hatches one egg about every five
minutes, until it has three residents (four once it is four days old).

| Creature | Nest | Guards its ground |
| --- | --- | --- |
| Lunar Stalker | burrow | yes |
| Lumen Moth | moss | no |
| Lode Tortoise | burrow | no |
| Strata Hound | burrow | yes |
| Slag Beetle | ember | yes |
| Magma Wader | ember | yes |
| Frost Lurker | ice | yes |
| Glacite Wisp | ice | no |
| Spore Drifter | moss | no |
| Shardback | crystal | yes |
| Xertz Forager | crystal | no |
| Magnet Crab | crystal | yes |

**Taking an egg.** Use the nest with an empty hand. On protected ground only people allowed there may take one. You get an egg with traits of its own, or, from a
creature that has no egg item, one of its drops. Now and then it is a rare egg instead. The residents
see it, and those that fight come after you.

**Breaking a nest.** It falls apart into what it was built of (sticks, moss, amethyst, snowballs or
charcoal) and drops the eggs that were in it. With **Silk Touch** you get the empty nest as a
decoration instead: it belongs to no creature. Sneak and use it with an empty hand to change its look.
You also find it in the creative tab.

Nests keep away from people. They are only built on natural ground, at least 96 blocks from the next
nest and 64 from the world spawn, never on claimed land, never close to things players build, and
never where players have lived for a long time. There are at most 24 in a dimension. A creature that is
not allowed to change the world (`mobGriefing`) builds none.

**In old trees.** Where another mod grows living trees, a Lumen Moth or a Spore Drifter may nest on the bough of an old one, in
the country it lives in; in the overworld it is always a Lumen Moth. People may live close to such a nest. All other rules
above still count.

![Two Lunar Stalkers guarding their wild nest](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/wild_nest.png)

## Territories

The ground within **28 blocks** of a nest belongs to its residents. A line above your hotbar tells you
when you walk into it. Passing through is fine.

- Stay close to a guarded nest for more than **12 seconds** and the residents attack.
- Take an egg or break the nest and they attack at once, for about 45 seconds.
- They also drive off wild predators of other kinds.
- They chase you to the edge of their ground, then walk back home.

Gentle creatures defend nothing. In creative and on Peaceful nobody attacks you.

## Migrating herds

Herds of grazers walk a round of three to five grazing grounds and rest about four minutes at each. They keep
going while nobody is near. Come within about 96 blocks and you see them: grown animals with their
young between them, walking together.

![A herd of Mossbacks grazing in a meadow](https://raw.githubusercontent.com/Neroland/nerocreatures/main/wiki/images/herd.png)

| Animal | Where |
| --- | --- |
| Lode Tortoise | the Moon and moons like it |
| Dune Loper | Mars |
| Rime Yak | Glacira |
| Mossback | Greenxertz |
| Prism Stag | Nyxara |

A new herd can turn up while you explore such country, up to four in a dimension. Herds stay out of the
sea and inside the world border. Where grazing is good, a young one joins a small herd each day.

An animal leaves its herd for good when you tame, feed, leash, name, ride or capture it. From then on it is
yours, or an ordinary animal, and the herd walks on without it. An animal that dies is gone from the herd
too, so a herd that is hunted empty does not come back.

These animals live on the planets of Nerospace. Without a mod that adds such worlds there are no herds.

## The field report

Hold up the [Field Scanner](Field-Scanner-and-Bestiary.md) with no creature in its sights for two
seconds. It tells you how the grazers and predators of the region are doing, the nearest wild nest
within 128 blocks, and which way a herd within 256 blocks is heading. It speaks in words
(plentiful, thin, a short walk to the north-east), never in coordinates.

| Word | Level |
| --- | --- |
| teeming | 80 and more |
| plentiful | 60 to 79 |
| steady | 40 to 59 |
| thin | 20 to 39 |
| scarce | under 20 |

## For server owners

Every part has its own switch and numbers; see [Config](Config.md#living-ecosystems). Operators can look at the
balance and start a nest or a herd with [`/nerocreatures ecosystem`](Commands.md#nerocreatures-ecosystem).

Pack makers can change four block and item tags:

| Tag | What it does |
| --- | --- |
| `nerocreatures:wild_nest_ground` (block) | Ground a wild nest may be built on. |
| `nerocreatures:wild_nest_boughs` (block) | Wood of living trees a wild nest may be built on. |
| `nerocreatures:player_built` (block) | Blocks that keep wild nests away. |
| `nerocreatures:rare_eggs` (item) | The rare eggs a wild nest can hold. |

Mod developers with living trees can call `za.co.neroland.nerocreatures.api.WildGroves` on the server: `goodDay` once a
Minecraft day for each grove, and `offerBough` now and then with the free block on top of a bough.

Two player milestones, `nerocreatures:first_wild_nest` and `nerocreatures:first_herd_seen`, are there for quests to
read. They unlock nothing by themselves.

Nothing on this page stores anything about a player: the game keeps regions, nests and herds, and forgets who
was there ([Data storage](Data-Storage.md#world-data)).

## See also

- [Spawning](Spawning.md): where creatures appear and the caps nests and herds respect
- [Livestock and Breeding](Livestock-and-Breeding.md): what to do with an egg
- [Bestiary](Bestiary.md)
