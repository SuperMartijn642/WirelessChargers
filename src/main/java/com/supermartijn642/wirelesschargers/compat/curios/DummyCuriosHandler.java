package com.supermartijn642.wirelesschargers.compat.curios;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Created 04/02/2022 by SuperMartijn642
 */
public class DummyCuriosHandler implements ICuriosHandler {

    @Override
    public ResourceHandler<ItemResource> getCuriosStacks(Player player){
        return EmptyResourceHandler.instance();
    }
}
