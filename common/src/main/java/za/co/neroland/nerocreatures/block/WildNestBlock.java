package za.co.neroland.nerocreatures.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.BlockCodecs;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.ecosystem.WildNestRules;

/**
 * A wild nest: built by the creatures themselves ({@code ecosystem/WildNests}), it raises their young and
 * holds up to {@value WildNestRules#MAX_EGGS} eggs. Use it with an empty hand to take one. Breaking it scatters
 * the eggs; silk touch lifts the empty nest, which is a decoration: it belongs to no creature and raises nothing.
 * On such a nest a sneak-use with an empty hand changes the look.
 *
 * <p>Not to be confused with {@link NestBlock}, the home point a player gives a pet.
 */
public class WildNestBlock extends HabitatBlock {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "wild_nest");

    public static final MapCodec<WildNestBlock> CODEC = BlockCodecs.simple(WildNestBlock::new);

    public static final EnumProperty<WildNestLook> LOOK = EnumProperty.create("look", WildNestLook.class);
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, WildNestRules.MAX_EGGS);

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 6.0D, 16.0D);

    public WildNestBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LOOK, WildNestLook.BURROW).setValue(EGGS, 0));
    }

    /** Registration properties without the id (registration adds {@code .setId(key)}). */
    public static BlockBehaviour.Properties wildNestProperties() {
        //? if >=26.4 {
        return BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(1.2F).sound(BlockSoundSets.GRASS)
        //?} else {
        /*return BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(1.2F).sound(SoundType.GRASS)
        *///?}
                .noOcclusion();
    }

    // No @Override: 26.3 removed Block.codec(); older lines still call it.
    protected MapCodec<WildNestBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK, EGGS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean ticks() {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WildNestBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof WildNestBlockEntity nest) {
            nest.use(server, pos, state, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** A player broke it: whoever lived here takes that personally. */
    //? if >=26.3 {
    @Override
    public void playerDestroy(ServerLevel level, net.minecraft.server.level.ServerPlayer player, BlockPos pos,
            BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (blockEntity instanceof WildNestBlockEntity nest) {
            nest.brokenBy(level, pos, player);
        }
    }
    //?} else {
    /*@Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level instanceof ServerLevel server && blockEntity instanceof WildNestBlockEntity nest) {
            nest.brokenBy(server, pos, player);
        }
    }
    *///?}
}
