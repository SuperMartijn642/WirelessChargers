package com.supermartijn642.wirelesschargers.packets;

import com.supermartijn642.core.network.BlockEntityBasePacket;
import com.supermartijn642.core.network.PacketContext;
import com.supermartijn642.wirelesschargers.ChargerBlockEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

/**
 * Created 7/31/2021 by SuperMartijn642
 */
public class ToggleHighlightAreaPacket extends BlockEntityBasePacket<TileEntity> {

    public ToggleHighlightAreaPacket(){
        super();
    }

    public ToggleHighlightAreaPacket(BlockPos pos){
        super(pos);
    }

    @Override
    protected void handle(TileEntity entity, PacketContext context){
        EntityPlayer player = context.getSendingPlayer();
        if(entity instanceof ChargerBlockEntity && entity.getWorld() == player.world && player.getDistanceSqToCenter(this.pos) <= 64)
            ((ChargerBlockEntity)entity).toggleHighlightArea();
    }
}
