package com.valorcns.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Mechanical Workbench: 2 blocks wide (32x16), turned to face the player when placed.
 *
 * <p>Two block states work together, like a bed: the MAIN part is the block that was placed and draws the whole
 * model (which goes one block to the side); the EXTRA part, the block next to it, draws nothing and only gives the
 * second block of hitbox (its model is a transparent cube, so the break cracks show on it too). Breaking either part removes both; the item drops once. Right click opens the assemble screen.
 */
public class MechanicalWorkbenchBlock extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public enum Part implements StringRepresentable {
        MAIN("main"), EXTRA("extra");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public MechanicalWorkbenchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.MAIN));
    }

    /** Where the second block is, seen from the main block: the model (facing north) goes to the west of it. */
    private static BlockPos extraPos(BlockPos mainPos, Direction facing) {
        return mainPos.relative(facing.getCounterClockWise());
    }

    private static BlockPos partnerPos(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == Part.MAIN ? extraPos(pos, facing) : pos.relative(facing.getClockWise());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos extra = extraPos(context.getClickedPos(), facing);
        Level level = context.getLevel();
        if (!level.getWorldBorder().isWithinBounds(extra) || !level.getBlockState(extra).canBeReplaced(context)
                || extra.getY() >= level.getMaxBuildHeight()) {
            return null; // no room for the second block
        }
        return defaultBlockState().setValue(FACING, facing).setValue(PART, Part.MAIN);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            level.setBlock(extraPos(pos, state.getValue(FACING)), state.setValue(PART, Part.EXTRA), Block.UPDATE_ALL);
            level.blockUpdated(pos, Blocks.AIR);
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
        }
    }

    /** Without its other half a part cannot stay. */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (neighborPos.equals(partnerPos(pos, state))) {
            if (!neighborState.is(this) || neighborState.getValue(PART) == state.getValue(PART)) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** Breaking one part removes the other one too; in survival the item drops once, whichever part was broken. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos partner = partnerPos(pos, state);
            BlockState partnerState = level.getBlockState(partner);
            if (partnerState.is(this) && partnerState.getValue(PART) != state.getValue(PART)) {
                if (!player.isCreative() && state.getValue(PART) == Part.EXTRA) {
                    Block.dropResources(partnerState, level, partner, null, player, player.getMainHandItem());
                }
                // no neighbour reactions (UPDATE_KNOWN_SHAPE): otherwise the block being broken would be removed by
                // updateShape with drops, and the item would fall in creative
                level.setBlock(partner, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, partner, Block.getId(partnerState));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    /** Right click on either part: opens the assemble screen (the screen is only on the client; the server checks the assembling). */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.valorcns.client.gui.MechanicalWorkbenchScreen.open(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Neither part darkens the light of its neighbours (the model of the main part goes through the extra block). */
    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }
}
