package za.co.neroland.nerocreatures.ecosystem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GoalSelector;

import za.co.neroland.nerocreatures.entity.ai.HoldAreaGoal;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;

/**
 * Gives a nesting or migrating creature the goals that go with it, once, on its first server tick. All of them
 * sleep until the creature belongs to a nest or a herd, so an ordinary spawn behaves as it always did.
 */
public final class EcosystemGoals {

    private EcosystemGoals() {
    }

    public static <T extends PathfinderMob & EcosystemMember> void attach(T mob, GoalSelector goals,
            GoalSelector targets) {
        if (GalleryDisplays.isDisplay(mob)) {
            return;
        }
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
        EcosystemTie tie = mob.ecosystemTie();
        NestSpecies nesting = NestSpecies.of(id);
        if (nesting != null) {
            goals.addGoal(6, new HoldAreaGoal(mob, tie::home, WildNestRules.HOME_RADIUS, 1.0D, () -> tie.home() != null));
            if (nesting.fights()) {
                targets.addGoal(2, new TerritoryDefenceGoal(mob, tie));
            }
        }
        if (HerdSpecies.of(id) != null) {
            goals.addGoal(4, new HerdTravelGoal(mob, tie));
        }
    }
}
