package za.co.neroland.nerocreatures.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thick mat of cloud fleece: whoever lands on it takes no fall damage at all, from any height. */
public class FleeceMatBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D);

    public FleeceMatBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** Registration properties without the id (registration adds {@code .setId(key)}). */
    public static BlockBehaviour.Properties matProperties() {
        //? if >=26.4 {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4F)
                .sound(net.minecraft.world.level.block.sounds.BlockSoundSets.WOOL).noOcclusion();
        //?} else {
        /*return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4F)
                .sound(net.minecraft.world.level.block.SoundType.WOOL).noOcclusion();
        *///?}
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    //? if >=1.21.5 {
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    //?} else {
    /*@Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
    *///?}
        entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
    }
}
