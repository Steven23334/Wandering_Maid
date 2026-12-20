package com.github.steven23334.tlm_wandering_maid.common.block;

import com.github.steven23334.tlm_wandering_maid.init.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A two-block sleeping bag for maids. It intentionally does not use a block
 * entity: the camp builder places both halves directly, and the wandering-maid
 * routine starts sleep on the head half with the bag's facing direction.
 */
public class MaidSleepingBagBlock extends HorizontalDirectionalBlock {
    /** Height of the bag in blocks; must match the block model's 3px top face. */
    public static final double BAG_HEIGHT = 4.0 / 16.0;
    /**
     * Y offset used when a maid sleeps in the bag. Defaults to the bag's top
     * face, so the maid's feet rest on the bag instead of hovering above it.
     * <p>
     * TLM's {@code EntityMaid#onMaidSleep} pins every sleeping maid to
     * {@code bedY + 0.5625}, which is exactly the top of its own 9/16-high maid
     * bed. The bag is only 3/16 high, so this offset must be the bag's own top
     * face instead of that hard-coded bed height. Tune this value alone (the
     * collision shape is independently fixed at {@link #BAG_HEIGHT}).
     */
    public static final double SLEEPING_BAG_Y_OFFSET = BAG_HEIGHT;
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    public static final BooleanProperty OCCUPIED = BlockStateProperties.OCCUPIED;
    private static final VoxelShape SHAPE = Block.box(
            0.0, 0.0, 0.0, 16.0, BAG_HEIGHT * 16.0, 16.0);

    public MaidSleepingBagBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(DyeColor.YELLOW)
                .sound(SoundType.WOOL)
                .strength(0.1F)
                .noOcclusion()
                .ignitedByLava());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, BedPart.FOOT)
                .setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(properties -> new MaidSleepingBagBlock());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OCCUPIED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The Y coordinate at which a sleeping maid's feet rest on the bag. */
    public static double getSleepY(BlockPos pos) {
        return pos.getY() + SLEEPING_BAG_Y_OFFSET;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection();
        BlockPos headPos = context.getClickedPos().relative(direction);
        return context.getLevel().getBlockState(headPos).canBeReplaced(context)
                ? this.defaultBlockState().setValue(FACING, direction).setValue(PART, BedPart.FOOT)
                : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            BlockPos headPos = pos.relative(state.getValue(FACING));
            level.setBlock(headPos, state.setValue(PART, BedPart.HEAD), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == getNeighbourDirection(state.getValue(PART), state.getValue(FACING))) {
            return neighborState.is(this) && neighborState.getValue(PART) != state.getValue(PART)
                    ? state.setValue(OCCUPIED, neighborState.getValue(OCCUPIED))
                    : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == BedPart.FOOT) {
            BlockPos headPos = pos.relative(state.getValue(FACING));
            BlockState headState = level.getBlockState(headPos);
            if (headState.is(this) && headState.getValue(PART) == BedPart.HEAD) {
                level.setBlock(headPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, headPos, Block.getId(headState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Both halves return one item. When either half is broken the other half is
     * removed by updateShape without drops, so the player still receives exactly
     * one sleeping bag.
     */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(ModItems.MAID_SLEEPING_BAG.get()));
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    @Override
    public boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    private static Direction getNeighbourDirection(BedPart part, Direction facing) {
        return part == BedPart.FOOT ? facing : facing.getOpposite();
    }

    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, @Nullable LivingEntity sleeper) {
        return sleeper instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid
                || super.isBed(state, level, pos, sleeper);
    }
}
