package com.supermartijn642.wirelesschargers.packets;

import com.supermartijn642.core.network.BlockEntityBasePacket;
import com.supermartijn642.core.network.PacketContext;
import com.supermartijn642.wirelesschargers.ChargerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Created 7/31/2021 by SuperMartijn642
 */
public class ToggleHighlightAreaPacket extends BlockEntityBasePacket<BlockEntity> {

    public ToggleHighlightAreaPacket(){
        super();
    }

    public ToggleHighlightAreaPacket(BlockPos pos){
        super(pos);
    }

    @Override
    protected void handle(BlockEntity entity, PacketContext context){
        Player player = context.getSendingPlayer();
        if(entity instanceof ChargerBlockEntity && entity.getLevel() == player.level() && player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64)
            ((ChargerBlockEntity)entity).toggleHighlightArea();
    }
}
