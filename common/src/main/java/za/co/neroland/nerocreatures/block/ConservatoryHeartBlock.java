package za.co.neroland.nerocreatures.block;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerolandcore.registry.BlockCodecs;
import za.co.neroland.nerocreatures.NeroCreaturesCommon;

/**
 * The Conservatory Heart: placed in a closed room with a glass roof, it turns the room into a
 * conservatory ({@link ConservatoryHeartBlockEntity} does the work). Using it measures the room again and
 * opens its screen; {@link #LIT} shows from afar that the room counts.
 */
public class ConservatoryHeartBlock extends HabitatBlock {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "conservatory_heart");

    public static final MapCodec<ConservatoryHeartBlock> CODEC = BlockCodecs.simple(ConservatoryHeartBlock::new);

    /** The room counts and this heart tends it. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE = Shapes.or(Block.box(0.0D, 0.0D, 0.0D, 16.0D, 5.0D, 16.0D),
            Block.box(3.0D, 5.0D, 3.0D, 13.0D, 15.0D, 13.0D));

    public ConservatoryHeartBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    /** Registration properties without the id (registration adds {@code .setId(key)}). */
    public static BlockBehaviour.Properties heartProperties() {
        //? if >=26.4 {
        return BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(3.0F, 6.0F).sound(BlockSoundSets.COPPER)
        //?} else {
        /*return BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(3.0F, 6.0F)
                .sound(SoundType.COPPER)
        *///?}
                .requiresCorrectToolForDrops().noOcclusion()
                .lightLevel(state -> state.hasProperty(LIT) && state.getValue(LIT) ? 12 : 3);
    }

    // No @Override: 26.3 removed Block.codec(); older lines still call it.
    protected MapCodec<ConservatoryHeartBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean ticks() {
        return true;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConservatoryHeartBlockEntity(pos, state);
    }

    //? if <1.20.5 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return useWithoutItem(state, level, pos, player, hit);
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
    //?} else {
    /*private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
    *///?}
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof ConservatoryHeartBlockEntity heart) {
            heart.openFor(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }
}
