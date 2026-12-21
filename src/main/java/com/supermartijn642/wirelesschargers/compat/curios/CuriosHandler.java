package com.supermartijn642.wirelesschargers.compat.curios;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import top.theillusivec4.curios.api.CuriosCapability;

/**
 * Created 04/02/2022 by SuperMartijn642
 */
public class CuriosHandler implements ICuriosHandler {

    @Override
    public ResourceHandler<ItemResource> getCuriosStacks(Player player){
        ResourceHandler<ItemResource> handler = player.getCapability(CuriosCapability.ITEM_HANDLER);
        return handler == null ? EmptyResourceHandler.instance() : handler;
    }
}
