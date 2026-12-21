package com.supermartijn642.wirelesschargers;

import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.core.block.BaseBlockEntity;
import com.supermartijn642.core.block.TickableBlockEntity;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketComponent;
import dev.emi.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import team.reborn.energy.api.EnergyStorage;

import java.util.*;

/**
 * Created 7/8/2021 by SuperMartijn642
 */
public class ChargerBlockEntity extends BaseBlockEntity implements TickableBlockEntity {

    private static final int SEARCH_BLOCKS_PER_TICK = 5;
    private static final Set<Direction> CAPABILITY_DIRECTIONS = EnumSet.allOf(Direction.class);

    public final ChargerType type;
    private int energy;
    private boolean highlightArea;
    private RedstoneMode redstoneMode = RedstoneMode.DISABLED;
    private boolean isRedstonePowered;
    private int blockSearchX, blockSearchY, blockSearchZ;
    private final Map<BlockPos,List<Direction>> chargeableBlocks = new LinkedHashMap<>();
    public int renderingTickCount = 0;
    public float renderingRotationSpeed, renderingRotation;

    public ChargerBlockEntity(ChargerType type, BlockPos pos, BlockState state){
        super(type.getBlockEntityType(), pos, state);
        this.type = type;
    }

    @SuppressWarnings("UnstableApiUsage")
    @Override
    public void update(){
        if(this.level.isClientSide){
            this.renderingTickCount++;
            if(!this.redstoneMode.canOperate(this.isRedstonePowered)){
                this.renderingRotationSpeed = Math.max(0, this.renderingRotationSpeed - 0.02f);
                this.renderingRotation += this.renderingRotationSpeed;
                return;
            }
            this.renderingRotationSpeed = Math.min(this.renderingRotationSpeed + 0.02f, this.getEnergyFillPercentage());
            this.renderingRotation += this.renderingRotationSpeed;
        }else{
            int loss = this.type.energyLoss.get();
            boolean spawnParticles = false;
            if(this.type.canChargeBlocks){
                List<Direction> chargeableDirections = new ArrayList<>(CAPABILITY_DIRECTIONS.size());
                // find blocks with the energy capability
                for(int i = 0; i < SEARCH_BLOCKS_PER_TICK; i++){
                    BlockPos offset = new BlockPos(this.blockSearchX, this.blockSearchY, this.blockSearchZ);
                    BlockPos pos = this.worldPosition.offset(offset);

                    if(!pos.equals(this.worldPosition)){
                        BlockEntity entity = this.level.getBlockEntity(pos);
                        if(entity != null && !(entity instanceof ChargerBlockEntity)){
                            for(Direction direction : CAPABILITY_DIRECTIONS){
                                EnergyStorage storage = EnergyStorage.SIDED.find(this.level, pos, entity.getBlockState(), entity, direction);
                                if(storage != null && storage.supportsInsertion())
                                    chargeableDirections.add(direction);
                            }
                            if(chargeableDirections.isEmpty())
                                this.chargeableBlocks.remove(offset);
                            else{
                                if(!chargeableDirections.equals(this.chargeableBlocks.get(offset)))
                                    this.chargeableBlocks.put(offset, new ArrayList<>(chargeableDirections));
                                chargeableDirections.clear();
                            }
                        }
                    }

                    int range = this.type.range.get();
                    this.blockSearchX++;
                    if(this.blockSearchX > range){
                        this.blockSearchX = -range;
                        this.blockSearchZ++;
                        if(this.blockSearchZ > range){
                            this.blockSearchZ = -range;
                            this.blockSearchY++;
                            if(this.blockSearchY > range)
                                this.blockSearchY = -range;
                        }
                    }
                }

                // charge block in the list
                if(this.energy > 0 && this.redstoneMode.canOperate(this.isRedstonePowered)){
                    Set<BlockPos> toRemove = new HashSet<>();
                    for(Map.Entry<BlockPos,List<Direction>> entry : this.chargeableBlocks.entrySet()){
                        BlockEntity entity = this.level.getBlockEntity(this.worldPosition.offset(entry.getKey()));
                        if(entity != null && !(entity instanceof ChargerBlockEntity)){
                            int toTransfer = Math.min(getMaxDelivered(this.energy, loss), this.type.transferRate.get());
                            if(toTransfer <= 0)
                                break;
                            int transferred = 0;
                            for(Direction direction : entry.getValue()){
                                EnergyStorage storage = EnergyStorage.SIDED.find(this.level, entity.getBlockPos(), entity.getBlockState(), entity, direction);
                                if(storage != null && storage.supportsInsertion()){
                                    try(Transaction transaction = Transaction.openOuter()){
                                        transferred += (int)storage.insert(toTransfer - transferred, transaction);
                                        transaction.commit();
                                    }
                                    if(transferred >= toTransfer)
                                        break;
                                }else{
                                    toRemove.add(entry.getKey());
                                    break;
                                }
                            }
                            if(transferred > 0){
                                spawnParticles = true;
                                this.energy -= getEnergyCost(transferred, loss);
                                this.dataChanged();
                                if(this.energy <= 0)
                                    break;
                            }
                        }else
                            toRemove.add(entry.getKey());
                    }
                    toRemove.forEach(this.chargeableBlocks::remove);
                }
            }

            // Charge players' items
            if(this.type.canChargePlayers && this.energy > 0 && this.redstoneMode.canOperate(this.isRedstonePowered)){
                List<Player> players = this.level.getEntitiesOfClass(Player.class, this.getOperatingArea());
                loop:
                for(Player player : players){
                    int toTransfer = Math.min(getMaxDelivered(this.energy, loss), this.type.transferRate.get());
                    if(toTransfer <= 0)
                        break;
                    // Check Curios/Baubles slots
                    if(CommonUtils.isModLoaded("trinkets")){
                        Optional<TrinketComponent> component = TrinketsApi.getTrinketComponent(player);
                        if(component.isPresent()){
                            for(Tuple<SlotReference,ItemStack> slot : component.get().getAllEquipped()){
                                ItemStack stack = slot.getB();
                                if(stack.isEmpty())
                                    continue;
                                EnergyStorage storage;
                                if(!stack.isEmpty() && (storage = EnergyStorage.ITEM.find(stack, ContainerItemContext.ofSingleSlot(new TrinketsSlotStorage(slot.getA(), stack)))) != null){
                                    try(Transaction transaction = Transaction.openOuter()){
                                        int transferred = (int)storage.insert(toTransfer, transaction);
                                        if(transferred > 0){
                                            spawnParticles = true;
                                            this.energy -= getEnergyCost(transferred, loss);
                                            this.dataChanged();
                                            transaction.commit();
                                            if(this.energy <= 0)
                                                break loop;
                                            toTransfer = Math.min(toTransfer - transferred, getMaxDelivered(this.energy, loss));
                                            if(toTransfer <= 0)
                                                continue loop;
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Check player inventory
                    Inventory inventory = player.getInventory();
                    PlayerInventoryStorage inventoryStorage = PlayerInventoryStorage.of(player);
                    for(int i = 0; i < inventory.getContainerSize(); i++){
                        ItemStack stack = inventory.getItem(i);
                        if(!stack.isEmpty()){
                            EnergyStorage storage = EnergyStorage.ITEM.find(stack, ContainerItemContext.ofPlayerSlot(player, inventoryStorage.getSlot(i)));
                            if(storage != null && storage.supportsInsertion()){
                                try(Transaction transaction = Transaction.openOuter()){
                                    final int max = toTransfer;
                                    int transferred = (int)storage.insert(toTransfer, transaction);
                                    if(transferred > 0){
                                        spawnParticles = true;
                                        this.energy -= getEnergyCost(transferred, loss);
                                        this.dataChanged();
                                        transaction.commit();
                                        if(this.energy <= 0)
                                            break loop;
                                        toTransfer = Math.min(toTransfer - transferred, getMaxDelivered(this.energy, loss));
                                        if(toTransfer <= 0)
                                            continue loop;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if(spawnParticles && this.level instanceof ServerLevel && this.level.getRandom().nextDouble() <= this.getEnergyFillPercentage()){
                Direction facing = this.getBlockState().getValue(BlockStateProperties.FACING);
                double x = this.worldPosition.getX() + 0.5 + facing.getStepX() * 0.2 + this.level.getRandom().nextFloat() * 0.8 - 0.4;
                double y = this.worldPosition.getY() + 0.5 + facing.getStepY() * 0.2 + this.level.getRandom().nextFloat() * 0.8 - 0.4;
                double z = this.worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.2 + this.level.getRandom().nextFloat() * 0.8 - 0.4;
                ((ServerLevel)this.level).sendParticles(DustParticleOptions.REDSTONE, x, y, z, 1, 0, 0, 0, 0);
            }
        }
    }

    private static int getMaxDelivered(int energy, int loss){
        return loss == 0 ? energy : (int)((long)energy * (100 - loss) / 100);
    }

    private static int getEnergyCost(int delivered, int loss){
        return loss == 0 ? delivered : (int)(((long)delivered * 100 + 99 - loss) / (100 - loss));
    }

    public float getEnergyFillPercentage(){
        return Math.min(1, Math.max(0, (float)this.energy / this.type.capacity.get()));
    }

    public AABB getOperatingArea(){
        return new AABB(this.worldPosition).inflate(this.type.range.get());
    }

    public void setRedstonePowered(boolean powered){
        if(this.isRedstonePowered != powered){
            this.isRedstonePowered = powered;
            this.dataChanged();
        }
    }

    public RedstoneMode getRedstoneMode(){
        return this.redstoneMode;
    }

    public void cycleRedstoneMode(){
        this.redstoneMode = RedstoneMode.fromIndex((this.redstoneMode.index + 1) % RedstoneMode.values().length);
        this.dataChanged();
    }

    public boolean isAreaHighlighted(){
        return this.highlightArea;
    }

    public void toggleHighlightArea(){
        this.highlightArea = !this.highlightArea;
        this.dataChanged();
    }

    @Override
    protected CompoundTag writeData(){
        CompoundTag compound = new CompoundTag();
        compound.putInt("energy", this.energy);
        compound.putBoolean("highlightArea", this.highlightArea);
        compound.putInt("redstoneMode", this.redstoneMode.index);
        compound.putBoolean("isRedstonePowered", this.isRedstonePowered);
        if(this.type.canChargeBlocks){
            compound.putInt("blockSearchX", this.blockSearchX);
            compound.putInt("blockSearchY", this.blockSearchY);
            compound.putInt("blockSearchZ", this.blockSearchZ);
            int[] arr = new int[this.chargeableBlocks.size() * 4];
            int index = 0;
            for(Map.Entry<BlockPos,List<Direction>> entry : this.chargeableBlocks.entrySet()){
                arr[index] = entry.getKey().getX();
                arr[index + 1] = entry.getKey().getY();
                arr[index + 2] = entry.getKey().getZ();
                int sides = entry.getValue().contains(null) ? 1 : 0;
                for(Direction side : entry.getValue())
                    sides |= 1 << (side == null ? 0 : side.ordinal() + 1);
                arr[index + 3] = sides;
                index += 4;
            }
            compound.putIntArray("chargeableBlocks", arr);
        }
        return compound;
    }

    @Override
    public CompoundTag writeItemStackData(){
        CompoundTag compound = this.writeData();
        if(compound.getInt("energy") <= 0 && compound.getInt("redstoneMode") == 2)
            return null;

        compound.remove("highlightArea");
        compound.remove("isRedstonePowered");
        if(this.type.canChargeBlocks){
            compound.remove("blockSearchX");
            compound.remove("blockSearchY");
            compound.remove("blockSearchZ");
            compound.remove("chargeableBlocks");
        }
        return compound;
    }

    @Override
    protected void readData(CompoundTag compound){
        this.energy = compound.getInt("energy");
        this.highlightArea = compound.getBoolean("highlightArea");
        this.redstoneMode = RedstoneMode.fromIndex(compound.getInt("redstoneMode"));
        this.isRedstonePowered = compound.getBoolean("isRedstonePowered");
        if(this.type.canChargeBlocks && compound.contains("chargeableBlocks")){
            this.blockSearchX = compound.getInt("blockSearchX");
            this.blockSearchY = compound.getInt("blockSearchY");
            this.blockSearchZ = compound.getInt("blockSearchZ");
            this.chargeableBlocks.clear();
            int[] arr = compound.getIntArray("chargeableBlocks");
            List<Direction> directions = new ArrayList<>(CAPABILITY_DIRECTIONS.size());
            for(int i = 0; i < arr.length / 4; i++){
                BlockPos pos = new BlockPos(arr[i * 4], arr[i * 4 + 1], arr[i * 4 + 2]);
                int sides = arr[i * 4 + 3];
                for(Direction side : CAPABILITY_DIRECTIONS){
                    if(((sides >> (side == null ? 0 : side.ordinal() + 1)) & 1) == 1)
                        directions.add(side);
                }
                this.chargeableBlocks.put(pos, new ArrayList<>(directions));
                directions.clear();
            }
        }
    }

    public int receiveEnergy(int maxReceive, boolean simulate){
        int received = Math.max(0, Math.min(maxReceive, Math.min(this.type.capacity.get() - this.energy, this.type.transferRate.get() * 100)));
        if(!simulate){
            this.energy += received;
            this.dataChanged();
        }
        return received;
    }

    public int getEnergyStored(){
        return this.energy;
    }

    public int getMaxEnergyStored(){
        return this.type.capacity.get();
    }

    public void setEnergyStored(int energy){
        this.energy = energy;
    }

    public enum RedstoneMode {
        HIGH(0), LOW(1), DISABLED(2);

        public final int index;

        RedstoneMode(int index){
            this.index = index;
        }

        public boolean canOperate(boolean isPowered){
            return this == DISABLED || (isPowered ? this == HIGH : this == LOW);
        }

        public static RedstoneMode fromIndex(int index){
            for(RedstoneMode mode : values())
                if(mode.index == index)
                    return mode;
            return DISABLED;
        }
    }
}
