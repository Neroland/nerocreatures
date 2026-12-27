package za.co.neroland.nerocreatures.ecosystem;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;

/**
 * What the Field Scanner says about the country round its user: how its grazers and predators are doing, where the
 * next wild nest is and where a herd is heading. In words; never a number, a coordinate or a player.
 */
final class EcosystemReport {

    private static final int NEST_RANGE = 128;
    private static final double HERD_RANGE = 256.0D;

    private EcosystemReport() {
    }

    static void append(ServerLevel level, BlockPos pos, Consumer<Component> out) {
        if (WildBalance.enabled()) {
            BalanceRules.Levels levels = WildBalance.levelsAt(level, pos);
            out.accept(Component.translatable("report.nerocreatures.grazers", word(levels.grazers())));
            out.accept(Component.translatable("report.nerocreatures.predators", word(levels.predators())));
            if (BalanceRules.predatorsBold(levels)) {
                out.accept(Component.translatable("report.nerocreatures.bold"));
            }
        }
        if (NeroCreaturesConfig.WILD_NESTS.get()) {
            out.accept(nest(level, pos));
        }
        if (NeroCreaturesConfig.MIGRATING_HERDS.get()) {
            MigratingHerds.Sighting herd = MigratingHerds.nearest(level, pos.getX(), pos.getZ(), HERD_RANGE);
            if (herd != null && herd.species().type() != null) {
                double dx = herd.x() - pos.getX();
                double dz = herd.z() - pos.getZ();
                Component name = herd.species().type().getDescription();
                Bearings.Reach reach = Bearings.reach(Math.hypot(dx, dz));
                out.accept(herd.grazing()
                        ? Component.translatable("report.nerocreatures.herd.grazing", name, reach.text(),
                                Bearings.wind(dx, dz).text())
                        : Component.translatable("report.nerocreatures.herd.moving", name, reach.text(),
                                Bearings.wind(dx, dz).text(), herd.heading().text()));
            }
        }
    }

    private static Component nest(ServerLevel level, BlockPos pos) {
        WildBalance.NestEntry nest = WildNests.nearestEntry(level, pos, NEST_RANGE);
        NestSpecies species = nest == null ? null : NestSpecies.of(nest.species());
        if (species == null || species.type() == null) {
            return Component.translatable("report.nerocreatures.nest.none");
        }
        double dx = nest.pos().getX() - pos.getX();
        double dz = nest.pos().getZ() - pos.getZ();
        Bearings.Reach reach = Bearings.reach(Math.hypot(dx, dz));
        return reach == Bearings.Reach.HERE
                ? Component.translatable("report.nerocreatures.nest.here", species.type().getDescription())
                : Component.translatable("report.nerocreatures.nest", species.type().getDescription(), reach.text(),
                        Bearings.wind(dx, dz).text());
    }

    private static MutableComponent word(double level) {
        return Component.translatable(BalanceRules.word(level).key());
    }
}
