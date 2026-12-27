package za.co.neroland.nerocreatures.conservatory;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.block.EggLaying;
import za.co.neroland.nerocreatures.entity.tame.LivestockCreature;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;
import za.co.neroland.nerocreatures.trait.Inheritance;
import za.co.neroland.nerocreatures.trait.TraitPool;
import za.co.neroland.nerocreatures.trait.TraitSet;

/**
 * What living in a conservatory does for an animal: the young grow and parents rest faster, livestock
 * counts as kept (so it never despawns), eggs get a second look at their traits, and two ordinary species
 * may lay a rare egg. Server thread only; nothing is stored.
 */
public final class ConservatoryResidents {

    /** Vanilla's rest after breeding, which a rare pair takes too, whether or not an egg came of it. */
    private static final int REST_TICKS = 6000;
    /** How close a pair has to be, squared. */
    private static final double PAIR_DISTANCE_SQR = 9.0D;

    private ConservatoryResidents() {
    }

    /** One pulse of a working heart over the animals it counts. */
    public static void tend(ServerLevel level, List<TameableCreature> animals, int comfort, double extraGrowth,
            int pulseTicks, double rareChance) {
        int extra = (int) Math.round(extraGrowth * pulseTicks);
        for (TameableCreature animal : animals) {
            if (animal instanceof LivestockCreature livestock) {
                livestock.markHusbanded();
            }
            int age = animal.getAge();
            int next = ComfortRules.ageAfter(age, extra);
            if (next != age) {
                animal.setAge(next);
            }
        }
        if (comfort >= ComfortRules.RARE_PAIR_COMFORT) {
            pairUp(level, animals, rareChance);
        }
    }

    /** At most one mixed pair a pulse: they walk to each other, then try for a rare egg once. */
    private static void pairUp(ServerLevel level, List<TameableCreature> animals, double rareChance) {
        for (int i = 0; i < animals.size(); i++) {
            TameableCreature first = animals.get(i);
            if (!courting(first)) {
                continue;
            }
            for (int j = i + 1; j < animals.size(); j++) {
                TameableCreature second = animals.get(j);
                if (second.getType() == first.getType() || !courting(second)) {
                    continue;
                }
                Optional<String> rare = RarePairs.get().rareOf(path(first), path(second));
                if (rare.isEmpty()) {
                    continue;
                }
                if (first.distanceToSqr(second) > PAIR_DISTANCE_SQR) {
                    first.getNavigation().moveTo(second, 1.0D);
                    second.getNavigation().moveTo(first, 1.0D);
                } else {
                    tryRareEgg(level, first, second, rare.get(), rareChance);
                }
                return;
            }
        }
    }

    private static boolean courting(TameableCreature animal) {
        return animal.isInLove() && !animal.isBaby() && !animal.isOrderedToSit();
    }

    private static String path(TameableCreature animal) {
        return EntityType.getKey(animal.getType()).getPath();
    }

    private static void tryRareEgg(ServerLevel level, TameableCreature first, TameableCreature second, String rare,
            double chance) {
        boolean laid = level.getRandom().nextDouble() < chance
                && EggLaying.layEggOf(level, Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, rare), first,
                        second, inherit(first, first.traits(), second.traits(), first.isGroomed() || second.isGroomed()));
        for (TameableCreature parent : List.of(first, second)) {
            parent.setAge(REST_TICKS);
            parent.resetLove();
            if (laid) {
                parent.setGroomed(false);
            }
            // Vanilla's hearts or smoke, so whoever fed them sees how it went.
            level.broadcastEntityEvent(parent, laid ? (byte) 18 : (byte) 6);
        }
    }

    /**
     * Traits for a young animal: the usual inheritance, and with comfort (or a groomed parent) a chance of
     * a second roll, of which the better one stays.
     */
    public static TraitSet inherit(LivingEntity mother, @Nullable TraitSet first, @Nullable TraitSet second,
            boolean groomed) {
        TraitSet traits = Inheritance.inherit(TraitPool.get(), first, second, mother.getRandom());
        double chance = ComfortRules.traitRerollChance(ConservatoryRooms.comfortOf(mother), groomed);
        if (chance <= 0.0D || mother.getRandom().nextDouble() >= chance) {
            return traits;
        }
        return ComfortRules.better(traits, Inheritance.inherit(TraitPool.get(), first, second, mother.getRandom()));
    }

    /** Rare species breed only where they are comfortable. */
    public static boolean rareMayBreed(TameableCreature animal) {
        return ConservatoryRooms.comfortOf(animal) >= ComfortRules.RARE_BREEDING_COMFORT;
    }
}
