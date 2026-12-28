package za.co.neroland.nerocreatures.block;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.ecosystem.BalanceRules;
import za.co.neroland.nerocreatures.ecosystem.EcosystemMember;
import za.co.neroland.nerocreatures.ecosystem.EcosystemTie;
import za.co.neroland.nerocreatures.ecosystem.NestSpecies;
import za.co.neroland.nerocreatures.ecosystem.Territories;
import za.co.neroland.nerocreatures.ecosystem.WildBalance;
import za.co.neroland.nerocreatures.ecosystem.WildNestRules;
import za.co.neroland.nerocreatures.ecosystem.WildNests;
import za.co.neroland.nerocreatures.progression.CreatureMilestones;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.spawn.CreatureCensus;
import za.co.neroland.nerolandcore.protection.ClaimChecks;

/**
 * The living half of a {@link WildNestBlock}: whose nest it is, since when, and how far the next young one is.
 * The eggs are in the block state, so everybody sees them. A nest without a species (a silk-touched or
 * creative one) is a decoration and does nothing.
 *
 * <p>Saved: species, founding time and progress. Nothing about a player, ever; the residents are found again
 * by looking round after a restart.
 *
 * <p>Cost: one time check a tick; every {@value WildNestRules#WORK_TICKS} ticks, with a player within
 * {@value WildNestRules#ACTIVE_RANGE} blocks, one bounded entity search.
 */
public class WildNestBlockEntity extends HabitatBlockEntity {

    /** Eggs a nest holds once in a while besides its own. Empty is fine. */
    public static final TagKey<Item> RARE_EGGS = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "rare_eggs"));

    private static final int MAX_RESIDENTS = 9;
    private static final int HATCH_TRIES = 8;

    @Nullable
    private NestSpecies species;
    private long founded;
    private int raising;

    /** Creatures that call this nest home. Session only. */
    private final List<Mob> residents = new ArrayList<>();

    public WildNestBlockEntity(BlockPos pos, BlockState state) {
        super(lookup(WildNestBlock.ID), pos, state);
    }

    /** Whose nest this is, or null for a decoration. */
    @Nullable
    public NestSpecies species() {
        return this.species;
    }

    /** Makes this a living nest of {@code owner}. */
    public void found(NestSpecies owner, long gameTime) {
        this.species = owner;
        this.founded = gameTime;
        this.raising = 0;
        this.changed();
    }

    // --- raising ---------------------------------------------------------------------------

    @Override
    void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.species == null
                || Math.floorMod(level.getGameTime() + pos.hashCode(), (long) WildNestRules.WORK_TICKS) != 0L
                || !NeroCreaturesConfig.WILD_NESTS.get() || !level.hasNearbyAlivePlayer(pos.getX() + 0.5D,
                        pos.getY() + 0.5D, pos.getZ() + 0.5D, WildNestRules.ACTIVE_RANGE)) {
            return;
        }
        EntityType<?> type = this.species.type();
        if (type == null) {
            return;
        }
        this.gatherResidents(level, pos, type);
        this.raising += WildNestRules.WORK_TICKS;
        if (this.raising < NeroCreaturesConfig.WILD_NEST_RAISE_SECONDS.get() * 20) {
            this.setChanged();
            return;
        }
        int eggs = state.getValue(WildNestBlock.EGGS);
        int cap = WildNestRules.residentCap(NeroCreaturesConfig.WILD_NEST_RESIDENTS.get(),
                level.getGameTime() - this.founded);
        switch (WildNestRules.work(eggs, this.residents.size(), cap, mayHatch(level, pos, type))) {
            case HATCH -> {
                if (this.hatch(level, pos, type)) {
                    this.raising = 0;
                    setEggs(level, pos, state, eggs - 1);
                }
            }
            case LAY -> {
                this.raising = 0;
                setEggs(level, pos, state, eggs + 1);
            }
            // Full nest, full house: the time stays up, so a lost resident is soon replaced.
            case WAIT -> this.raising = NeroCreaturesConfig.WILD_NEST_RAISE_SECONDS.get() * 20;
        }
        this.setChanged();
    }

    private void gatherResidents(ServerLevel level, BlockPos pos, EntityType<?> type) {
        this.residents.removeIf(mob -> !isResident(mob, level, pos));
        if (this.residents.size() >= MAX_RESIDENTS) {
            return;
        }
        List<Mob> strays = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(Mob.class), new AABB(pos).inflate(16.0D, 8.0D, 16.0D),
                mob -> mob.getType() == type && EcosystemTie.wild(mob) && mob instanceof EcosystemMember member
                        && member.ecosystemTie().home() == null && !EcosystemTie.walksWithHerd(mob),
                strays, MAX_RESIDENTS - this.residents.size());
        for (Mob mob : strays) {
            this.settle(mob, pos);
        }
    }

    private void settle(Mob mob, BlockPos pos) {
        if (mob instanceof EcosystemMember member) {
            member.ecosystemTie().setHome(pos);
            this.residents.add(mob);
        }
    }

    private static boolean isResident(Mob mob, ServerLevel level, BlockPos pos) {
        if (mob.level() == level && EcosystemTie.wild(mob) && !mob.isRemoved()
                && mob instanceof EcosystemMember member && pos.equals(member.ecosystemTie().home())) {
            return true;
        }
        if (mob instanceof EcosystemMember member && pos.equals(member.ecosystemTie().home())) {
            member.ecosystemTie().setHome(null);
        }
        return false;
    }

    private static boolean mayHatch(ServerLevel level, BlockPos pos, EntityType<?> type) {
        return NeroCreaturesConfig.SPAWNS_ENABLED.get() && CreatureCensus.dimensionHasRoom(level)
                && CreatureCensus.chunkHasRoom(level, pos)
                && (level.dimension() != Level.OVERWORLD || CreatureCensus.overworldHasRoom(level))
                && !HabitatFields.blocksHostile(level, pos, type);
    }

    private boolean hatch(ServerLevel level, BlockPos pos, EntityType<?> type) {
        if (!(type.create(level, EntitySpawnReason.BREEDING) instanceof Mob young)
                || young instanceof Enemy && level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < HATCH_TRIES; i++) {
            BlockPos at = pos.offset(random.nextInt(5) - 2, random.nextInt(2), random.nextInt(5) - 2);
            if (at.equals(pos) || !level.isLoaded(at) || !SpawnPlacements.isSpawnPositionOk(type, level, at)
                    || !level.noCollision(type.getSpawnAABB(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D))) {
                continue;
            }
            young.snapTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            young.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.BREEDING, null);
            if (young instanceof AgeableMob ageable) {
                ageable.setBaby(true);
            }
            if (!level.addFreshEntity(young)) {
                return false;
            }
            CreatureCensus.noteSpawned(level, level.dimension() == Level.OVERWORLD);
            this.settle(young, pos);
            return true;
        }
        return false;
    }

    private static void setEggs(ServerLevel level, BlockPos pos, BlockState state, int eggs) {
        level.setBlock(pos, state.setValue(WildNestBlock.EGGS, Math.max(0, Math.min(WildNestRules.MAX_EGGS, eggs))),
                Block.UPDATE_ALL);
    }

    // --- visitors --------------------------------------------------------------------------

    void use(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (this.species == null) {
            if (player.isShiftKeyDown()) {
                level.setBlock(pos, state.setValue(WildNestBlock.LOOK, state.getValue(WildNestBlock.LOOK).next()),
                        Block.UPDATE_ALL);
            } else {
                HabitatBlock.tell(player, Component.translatable("message.nerocreatures.wild_nest.decoration"));
            }
            return;
        }
        this.met(player);
        int eggs = state.getValue(WildNestBlock.EGGS);
        if (eggs <= 0) {
            HabitatBlock.tell(player, Component.translatable("message.nerocreatures.wild_nest.empty", this.creature()));
            return;
        }
        if (player instanceof ServerPlayer visitor && !ClaimChecks.mayInteract(visitor, level, pos)) {
            HabitatBlock.tell(player, Component.translatable("message.nerocreatures.wild_nest.protected"));
            return;
        }
        setEggs(level, pos, state, eggs - 1);
        ItemStack rare = level.getRandom().nextDouble() < NeroCreaturesConfig.RARE_EGG_CHANCE.get()
                ? rareEgg(level.getRandom()) : ItemStack.EMPTY;
        ItemStack taken = rare.isEmpty() ? this.species.egg(level.getRandom()) : rare;
        Component name = taken.getHoverName();
        HabitatBlock.give(player, taken);
        WildBalance.lower(level, pos, this.species.side(), BalanceRules.EGG_TAKEN);
        ModSounds.WILD_NEST_ALARM.play(level, pos, SoundSource.NEUTRAL);
        Territories.anger(level, pos, player);
        HabitatBlock.tell(player, Component.translatable(rare.isEmpty() ? "message.nerocreatures.wild_nest.taken"
                : "message.nerocreatures.wild_nest.rare", name));
    }

    void brokenBy(ServerLevel level, BlockPos pos, Player player) {
        if (this.species != null) {
            this.met(player);
            Territories.anger(level, pos, player);
        }
    }

    private void met(Player player) {
        if (player instanceof net.minecraft.server.level.ServerPlayer visitor) {
            CreatureMilestones.record(visitor, CreatureMilestones.FIRST_WILD_NEST);
        }
    }

    private Component creature() {
        EntityType<?> type = this.species == null ? null : this.species.type();
        return type == null ? Component.empty() : type.getDescription();
    }

    /** One of the rare eggs, or nothing when the tag is empty. */
    private static ItemStack rareEgg(RandomSource random) {
        List<Item> eggs = new ArrayList<>();
        for (Holder<Item> egg : BuiltInRegistries.ITEM.getTagOrEmpty(RARE_EGGS)) {
            eggs.add(egg.value());
        }
        if (eggs.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(eggs.get(random.nextInt(eggs.size())));
        EggLaying.resolve(stack, random).ifPresent(data -> data.write(stack));
        return stack;
    }

    // --- the end of it ---------------------------------------------------------------------

    @Override
    protected void onBlockRemoved(ServerLevel level, BlockPos pos) {
        if (this.species == null) {
            return;
        }
        int eggs = this.getBlockState().getValue(WildNestBlock.EGGS);
        for (int i = 0; i < eggs; i++) {
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.3D, pos.getZ() + 0.5D,
                    this.species.egg(level.getRandom()));
        }
        ModSounds.WILD_NEST_ALARM.play(level, pos, SoundSource.NEUTRAL);
        // The residents keep the place as their home until their chunk is loaded anew.
        this.residents.clear();
        WildNests.destroyed(level, pos, this.species);
    }

    @Override
    public void emptyForGallery() {
        this.species = null;
        this.residents.clear();
    }

    // --- persistence -----------------------------------------------------------------------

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
        if (this.species != null) {
            output.putString("Species", this.species.id());
            output.putLong("Founded", this.founded);
            output.putInt("Raising", this.raising);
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
        this.species = NestSpecies.of(input.getStringOr("Species", ""));
        this.founded = input.getLongOr("Founded", 0L);
        this.raising = Math.max(0, input.getIntOr("Raising", 0));
    }
}
