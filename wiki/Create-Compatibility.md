# Create Compatibility

NeroCreatures ships a small amount of optional data for the [Create](https://github.com/Creators-of-Create/Create)
mod. It is plain data: NeroCreatures does not depend on Create, and nothing here loads unless Create is installed.
Without Create the files are skipped silently.

Create itself is available for **Forge 1.20.1**, **Fabric 1.20.1** (Create Fabric) and **NeoForge 1.21.1**, so this
works on those three versions of NeroCreatures. On every other Minecraft version it simply never loads.

## Millstone

| Input | Output |
| --- | --- |
| Prism Antler | 2 Refined Crystal |

This is the same yield as the crafting recipe, so a Millstone line can refine antlers on its own.

## Contraptions

The **Apex Altar** is tagged `create:non_movable`, so a Create contraption leaves it in place. While its boss fight
runs the altar is locked and cannot be broken ([Bosses and the Apex Altar](Bosses.md)); a contraption would
otherwise carry a locked altar away from the fight it started.

Every other NeroCreatures block (Nest, Feeding Trough, Incubator, Lure Beacon, Sonic Ward, Terrarium and Trophy
Plaque) can ride a contraption as usual.
