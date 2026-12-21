package com.supermartijn642.wirelesschargers;

import com.supermartijn642.core.EnergyFormat;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.block.BaseBlock;
import com.supermartijn642.core.block.BlockProperties;
import com.supermartijn642.core.block.EntityHoldingBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Created 7/8/2021 by SuperMartijn642
 */
public class ChargerBlock extends BaseBlock implements EntityHoldingBlock, SimpleWaterloggedBlock {

    public final ChargerType type;

    public ChargerBlock(ChargerType type){
        super(true, BlockProperties.create(Material.METAL, DyeColor.GRAY).destroyTime(2).explosionResistance(2));
        this.type = type;

        this.registerDefaultState(this.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP).setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context){
        return this.type.modelType.outlineShapes[state.getValue(BlockStateProperties.FACING).ordinal()].getUnderlying();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter p_220071_2_, BlockPos p_220071_3_, CollisionContext p_220071_4_){
        return this.type.modelType.collisionShapes[state.getValue(BlockStateProperties.FACING).ordinal()].getUnderlying();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context){
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        return this.defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace()).setValue(BlockStateProperties.WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation){
        return state.setValue(BlockStateProperties.FACING, rotation.rotate(state.getValue(BlockStateProperties.FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror){
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.FACING)));
    }

    @Override
    public FluidState getFluidState(BlockState state){
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos){
        if(state.getValue(BlockStateProperties.WATERLOGGED))
            level.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack){
        super.setPlacedBy(level, pos, state, placer, stack);
        if(!level.isClientSide()){
            BlockEntity entity = level.getBlockEntity(pos);
            if(entity instanceof ChargerBlockEntity)
                ((ChargerBlockEntity)entity).setRedstonePowered(level.hasNeighborSignal(pos));
        }
    }

    @Override
    public BlockEntity createNewBlockEntity(BlockPos pos, BlockState state){
        return this.type.createBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        builder.add(BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
    }

    @Override
    protected InteractionFeedback interact(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, Direction hitSide, Vec3 hitLocation){
        if(level.isClientSide)
            WirelessChargersClient.openChargerScreen(TextComponents.block(this).get(), level, pos);
        return InteractionFeedback.SUCCESS;
    }

    @Override
    protected void appendItemInformation(ItemStack stack, BlockGetter level, Consumer<Component> info, boolean advanced){
        Component range = TextComponents.number(this.type.range.get() * 2 + 1).color(ChatFormatting.GOLD).get();
        int loss = this.type.energyLoss.get();

        // blocks
        if(this.type.canChargeBlocks){
            info.accept(TextComponents.translation("wirelesschargers.charger.info.blocks", range).color(ChatFormatting.YELLOW).get());

            Component transferRate = TextComponents.string(EnergyFormat.formatEnergy(this.type.transferRate.get())).color(ChatFormatting.GOLD).string(" " + EnergyFormat.formatUnitPerTick()).color(ChatFormatting.GRAY).get();
            info.accept(TextComponents.translation("wirelesschargers.charger.info.transfer_rate_blocks", transferRate).color(ChatFormatting.GRAY).get());
            if(loss > 0)
                info.accept(TextComponents.translation("wirelesschargers.charger.info.energy_loss", TextComponents.string(loss + "%").color(ChatFormatting.GOLD).get()).color(ChatFormatting.GRAY).get());
        }

        // players
        if(this.type.canChargePlayers){
            info.accept(TextComponents.translation("wirelesschargers.charger.info.players", range).color(ChatFormatting.YELLOW).get());

            Component transferRate = TextComponents.string(EnergyFormat.formatEnergy(this.type.transferRate.get())).color(ChatFormatting.GOLD).string(" " + EnergyFormat.formatUnitPerTick()).color(ChatFormatting.GRAY).get();
            info.accept(TextComponents.translation("wirelesschargers.charger.info.transfer_rate_players", transferRate).color(ChatFormatting.GRAY).get());
            if(loss > 0)
                info.accept(TextComponents.translation("wirelesschargers.charger.info.energy_loss", TextComponents.string(loss + "%").color(ChatFormatting.GOLD).get()).color(ChatFormatting.GRAY).get());
        }

        // stored energy
        int energy = stack.getTag() == null ? 0 : stack.getTag().getCompound("tileData").getInt("energy");
        if(energy > 0){
            Component energyText = TextComponents.string(EnergyFormat.formatEnergy(energy)).color(ChatFormatting.GOLD).get();
            Component capacity = TextComponents.string(EnergyFormat.formatEnergy(this.type.capacity.get())).color(ChatFormatting.GOLD).string(" " + EnergyFormat.formatUnit()).color(ChatFormatting.GRAY).get();
            info.accept(TextComponents.translation("wirelesschargers.charger.info.stored_energy", energyText, capacity).color(ChatFormatting.GRAY).get());
        }

        // redstone mode
        int redstoneMode = stack.getTag() == null ? 2 : stack.getTag().getCompound("tileData").contains("redstoneMode") ? stack.getTag().getCompound("tileData").getInt("redstoneMode") : 2;
        if(redstoneMode != 2){
            ChargerBlockEntity.RedstoneMode mode = ChargerBlockEntity.RedstoneMode.fromIndex(redstoneMode);
            Component value = TextComponents.translation("wirelesschargers.screen.redstone_" + mode.name().toLowerCase(Locale.ROOT)).color(ChatFormatting.GOLD).get();
            info.accept(TextComponents.translation("wirelesschargers.charger.info.redstone_mode", value).color(ChatFormatting.GRAY).get());
        }
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction direction){
        return direction != state.getValue(BlockStateProperties.FACING).getOpposite();
    }

    @Override
    public void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, BlockPos neighborPos, boolean p_220069_6_){
        BlockEntity entity = world.getBlockEntity(pos);
        if(entity instanceof ChargerBlockEntity)
            ((ChargerBlockEntity)entity).setRedstonePowered(world.hasNeighborSignal(pos));
    }
}
