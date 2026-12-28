package za.co.neroland.nerocreatures.block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.conservatory.ComfortRules;
import za.co.neroland.nerocreatures.conservatory.ConservatoryResidents;
import za.co.neroland.nerocreatures.conservatory.ConservatoryRooms;
import za.co.neroland.nerocreatures.conservatory.ConservatoryScan;
import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Cell;
import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Pos;
import za.co.neroland.nerocreatures.conservatory.ConservatoryState;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.network.ConservatoryPayload;
import za.co.neroland.nerocreatures.platform.Services;
import za.co.neroland.nerocreatures.progression.CreatureMilestones;
import za.co.neroland.nerocreatures.registry.ModSounds;

/**
 * Measures the room it stands in and looks after the animals in it. The room is found by
 * {@link ConservatoryScan}, a few hundred cells a tick; every {@link #PULSE_TICKS} the comfort is worked
 * out and {@link ConservatoryResidents} lets the animals have it.
 *
 * <p>Nothing is saved but the mark of an exhibit: a loaded heart measures its room again. The player who used the heart is
 * remembered only until the measurement they are waiting for is done.
 *
 * <p>Cost: about {@link #SCAN_BUDGET} cells a tick while scanning (a full 4096-cell room every ten seconds
 * for less than one), one entity query and at most {@value #LIGHT_SAMPLES} light samples per pulse or scan.
 */
public class ConservatoryHeartBlockEntity extends HabitatBlockEntity {

    public static final Identifier ID = ConservatoryHeartBlock.ID;

    /** What counts as a plant: {@code #nerocreatures:conservatory_plants}. */
    public static final TagKey<Block> PLANTS = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "conservatory_plants"));

    public static final int PULSE_TICKS = 40;
    public static final int RESCAN_TICKS = 200;
    public static final int SCAN_BUDGET = 256;
    private static final int LIGHT_SAMPLES = 64;
    private static final int GAP_SPARKLE_TICKS = 200;
    private static final double VIEW_DISTANCE_SQR = 64.0D;

    private static BooleanSupplier enabled = () -> true;
    private static IntSupplier maxCells = () -> 4096;
    private static DoubleSupplier growthFactor = () -> 2.0D;
    private static DoubleSupplier rareChance = () -> 0.15D;
    private static IntSupplier energyPerTick = () -> 20;

    @Nullable
    private ConservatoryScan scan;
    @Nullable
    private ConservatoryScan.Result room;
    private ConservatoryState state = ConservatoryState.UNLOADED;
    private int light;
    private int plantKinds;
    private int[] parts = new int[ComfortRules.Part.values().length];
    private int comfort;
    private int residents;
    private boolean powered;
    private int pulse;
    private int sinceScan = RESCAN_TICKS;
    private int gapSparkle;
    @Nullable
    private ServerPlayer viewer;
    /** Built by a gallery or an exhibit: it works, but looking at it is nobody's milestone. */
    private boolean exhibit;

    public ConservatoryHeartBlockEntity(BlockPos pos, BlockState state) {
        super(type(), pos, state);
    }

    public static BlockEntityType<ConservatoryHeartBlockEntity> type() {
        return lookup(ID);
    }

    /** Wires the {@code conservatory*} settings. */
    public static void configure(BooleanSupplier on, IntSupplier cells, DoubleSupplier growth, DoubleSupplier rare,
            IntSupplier energy) {
        enabled = on;
        maxCells = cells;
        growthFactor = growth;
        rareChance = rare;
        energyPerTick = energy;
    }

    /** A player used the heart: measure again, then show them what came out. */
    void openFor(ServerPlayer player) {
        this.viewer = player;
        this.scan = null;
        this.sinceScan = RESCAN_TICKS;
    }

    // --- tick -------------------------------------------------------------------------------

    @Override
    void serverTick(ServerLevel level, BlockPos pos, BlockState blockState) {
        if (!enabled.getAsBoolean()) {
            this.scan = null;
            this.sinceScan = RESCAN_TICKS;
            this.become(level, pos, blockState, ConservatoryState.DISABLED);
            this.answer(level, pos);
            return;
        }
        this.sinceScan++;
        if (this.scan == null && this.sinceScan >= RESCAN_TICKS) {
            this.scan = new ConservatoryScan(new Pos(pos.getX(), pos.getY(), pos.getZ()), maxCells.getAsInt());
        }
        if (this.scan != null && this.scan.step(new WorldProbe(level), SCAN_BUDGET)) {
            this.read(level, pos, blockState, this.scan.result());
            this.scan = null;
            this.sinceScan = 0;
            this.answer(level, pos);
        }
        if (++this.pulse >= PULSE_TICKS) {
            this.pulse = 0;
            if (this.state == ConservatoryState.WORKING) {
                this.tend(level, pos);
            }
        }
        if (this.gapSparkle > 0 && --this.gapSparkle % 8 == 0) {
            this.sparkleAtGap(level);
        }
    }

    /** A finished scan. */
    private void read(ServerLevel level, BlockPos pos, BlockState blockState, ConservatoryScan.Result result) {
        this.room = result;
        ConservatoryState next = ConservatoryState.of(result,
                ComfortRules.leads(new Pos(pos.getX(), pos.getY(), pos.getZ()), result.hearts()));
        if (next == ConservatoryState.WORKING) {
            this.light = this.measureLight(level, result);
            Set<Block> kinds = new HashSet<>();
            for (Pos plant : result.plants()) {
                kinds.add(level.getBlockState(new BlockPos(plant.x(), plant.y(), plant.z())).getBlock());
            }
            this.plantKinds = kinds.size();
            this.measureComfort(level, this.animals(level, result));
        } else {
            this.comfort = 0;
            this.residents = 0;
            this.parts = new int[this.parts.length];
            this.powered = false;
        }
        this.become(level, pos, blockState, next);
    }

    private void become(ServerLevel level, BlockPos pos, BlockState blockState, ConservatoryState next) {
        this.state = next;
        boolean working = next == ConservatoryState.WORKING;
        if (working) {
            this.renewRoom(level, pos);
        } else {
            ConservatoryRooms.clear(level, pos);
        }
        if (blockState.getValue(ConservatoryHeartBlock.LIT) != working) {
            level.setBlock(pos, blockState.setValue(ConservatoryHeartBlock.LIT, working), Block.UPDATE_CLIENTS);
            if (working) {
                ModSounds.CONSERVATORY_HEART_AWAKE.play(level, pos, SoundSource.BLOCKS);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 0.9D,
                        pos.getZ() + 0.5D, 12, 0.5D, 0.4D, 0.5D, 0.0D);
            }
        }
    }

    /** One pulse of a working heart. */
    private void tend(ServerLevel level, BlockPos pos) {
        if (this.room == null) {
            return;
        }
        long wanted = (long) PULSE_TICKS * Math.max(0, energyPerTick.getAsInt());
        this.powered = wanted > 0L && IncubatorBlockEntity.pullEnergy(level, pos, wanted) >= wanted;
        List<TameableCreature> animals = this.animals(level, this.room);
        this.measureComfort(level, animals);
        ConservatoryRooms.Room shared = this.renewRoom(level, pos);
        ConservatoryResidents.tend(level, animals, this.comfort, shared.extraGrowth(), PULSE_TICKS,
                rareChance.getAsDouble());
        if (level.getRandom().nextInt(3) == 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.0D,
                    pos.getZ() + 0.5D, 2, 0.3D, 0.1D, 0.3D, 0.0D);
        }
    }

    private ConservatoryRooms.Room renewRoom(ServerLevel level, BlockPos pos) {
        return ConservatoryRooms.renew(level, pos, this.room.cells(), this.comfort,
                ComfortRules.extraGrowth(this.comfort, growthFactor.getAsDouble(), this.powered));
    }

    // --- measuring ----------------------------------------------------------------------------

    /** The mod's livestock, pets and rare species inside, at most {@link ComfortRules#MAX_RESIDENTS}. */
    private List<TameableCreature> animals(ServerLevel level, ConservatoryScan.Result result) {
        ConservatoryRooms.Room room = ConservatoryRooms.Room.of(result.cells(), 0, 0.0D, 0L);
        AABB box = new AABB(room.minX(), room.minY(), room.minZ(), room.maxX() + 1.0D, room.maxY() + 1.0D,
                room.maxZ() + 1.0D);
        List<TameableCreature> found = level.getEntitiesOfClass(TameableCreature.class, box,
                animal -> animal.isAlive() && !GalleryDisplays.isDisplay(animal)
                        && room.contains(animal.getBlockX(), animal.getBlockY(), animal.getBlockZ()));
        return found.size() <= ComfortRules.MAX_RESIDENTS ? found
                : new ArrayList<>(found.subList(0, ComfortRules.MAX_RESIDENTS));
    }

    private void measureComfort(ServerLevel level, List<TameableCreature> animals) {
        boolean food = false;
        for (Pos trough : this.room.troughs()) {
            BlockPos at = new BlockPos(trough.x(), trough.y(), trough.z());
            if (level.isLoaded(at) && level.getBlockEntity(at) instanceof FeedingTroughBlockEntity stocked
                    && stocked.hasFood()) {
                food = true;
                break;
            }
        }
        Set<EntityType<?>> species = new HashSet<>();
        for (TameableCreature animal : animals) {
            species.add(animal.getType());
        }
        this.residents = animals.size();
        this.parts = ComfortRules.parts(this.room.columns(), this.residents, this.light, this.room.plants().size(),
                this.plantKinds, this.room.water(), food, species.size());
        this.comfort = ComfortRules.comfort(this.parts);
    }

    /** The usual light inside, from the sky at noon or from lamps, so night does not change it. */
    private int measureLight(ServerLevel level, ConservatoryScan.Result result) {
        int step = Math.max(1, result.cells().size() / LIGHT_SAMPLES);
        int index = 0;
        int sum = 0;
        int samples = 0;
        for (Pos cell : result.cells()) {
            if (index++ % step != 0) {
                continue;
            }
            BlockPos at = new BlockPos(cell.x(), cell.y(), cell.z());
            sum += Math.max(level.getBrightness(LightLayer.SKY, at), level.getBrightness(LightLayer.BLOCK, at));
            samples++;
        }
        return samples == 0 ? 0 : sum / samples;
    }

    // --- the player who asked -------------------------------------------------------------------

    private void answer(ServerLevel level, BlockPos pos) {
        ServerPlayer player = this.viewer;
        this.viewer = null;
        if (player == null || player.isRemoved() || player.level() != level
                || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > VIEW_DISTANCE_SQR) {
            return;
        }
        Pos gap = this.state == ConservatoryState.OPEN && this.room != null ? this.room.hole() : null;
        this.gapSparkle = gap == null ? 0 : GAP_SPARKLE_TICKS;
        if (this.state == ConservatoryState.WORKING && !this.exhibit) {
            CreatureMilestones.record(player, CreatureMilestones.FIRST_CONSERVATORY);
        }
        Services.NETWORK.sendToPlayer(player, new ConservatoryPayload(this.state.ordinal(), this.comfort, this.parts,
                this.residents, this.room == null ? 0 : this.room.columns(),
                this.room == null ? 0 : this.room.roofPercent(),
                this.state == ConservatoryState.WORKING
                        ? ComfortRules.growthPercent(this.comfort, growthFactor.getAsDouble(), this.powered) : 0,
                this.powered, gap == null ? 0 : gap.x() - pos.getX(), gap == null ? 0 : gap.y() - pos.getY(),
                gap == null ? 0 : gap.z() - pos.getZ()));
    }

    private void sparkleAtGap(ServerLevel level) {
        Pos gap = this.state == ConservatoryState.OPEN && this.room != null ? this.room.hole() : null;
        if (gap == null) {
            this.gapSparkle = 0;
            return;
        }
        level.sendParticles(ParticleTypes.END_ROD, gap.x() + 0.5D, gap.y() + 0.5D, gap.z() + 0.5D,
                4, 0.25D, 0.25D, 0.25D, 0.01D);
    }

    @Override
    protected void onBlockRemoved(ServerLevel level, BlockPos pos) {
        ConservatoryRooms.clear(level, pos);
    }

    // --- gallery ----------------------------------------------------------------------------------

    @Override
    public void showForGallery(ItemStack stack) {
        this.exhibit = true;
        this.changed();
    }

    //? if >=1.21.6 {
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
    //?} else {
    /*@Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ValueOutput output = ValueOutput.of(tag, registries);
    *///?}
        if (this.exhibit) {
            output.putBoolean("Exhibit", true);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ValueInput input = ValueInput.of(tag, registries);
    *///?}
        this.exhibit = input.getBooleanOr("Exhibit", false);
    }

    // --- the world as the scan sees it ----------------------------------------------------------

    /** Reads loaded chunks only, and keeps the last one at hand. */
    private static final class WorldProbe implements ConservatoryScan.Probe {
        private final ServerLevel level;
        private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        @Nullable
        private LevelChunk chunk;
        private int chunkX = Integer.MIN_VALUE;
        private int chunkZ = Integer.MIN_VALUE;

        WorldProbe(ServerLevel level) {
            this.level = level;
        }

        @Override
        public Cell at(int x, int y, int z) {
            if (x >> 4 != this.chunkX || z >> 4 != this.chunkZ) {
                this.chunkX = x >> 4;
                this.chunkZ = z >> 4;
                this.chunk = this.level.getChunkSource().getChunkNow(this.chunkX, this.chunkZ);
            }
            if (this.chunk == null) {
                return Cell.UNLOADED;
            }
            BlockState state = this.chunk.getBlockState(this.at.set(x, y, z));
            if (state.isAir()) {
                return Cell.AIR;
            }
            Block block = state.getBlock();
            boolean full = state.isCollisionShapeFullBlock(this.level, this.at);
            if (block instanceof ConservatoryHeartBlock) {
                return Cell.HEART;
            }
            if (block instanceof FeedingTroughBlock) {
                return Cell.TROUGH;
            }
            if (block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
                return Cell.DOOR;
            }
            if (state.is(PLANTS)) {
                return full ? Cell.HEDGE : Cell.PLANT;
            }
            if (block instanceof IronBarsBlock || full && !state.canOcclude() && !(block instanceof TintedGlassBlock)) {
                return Cell.GLASS;
            }
            if (full || block instanceof SlabBlock || block instanceof StairBlock || block instanceof WallBlock) {
                return Cell.WALL;
            }
            return state.getFluidState().is(FluidTags.WATER) ? Cell.WATER : Cell.AIR;
        }
    }
}
