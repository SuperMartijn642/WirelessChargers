package com.supermartijn642.wirelesschargers.compat;

import com.supermartijn642.wirelesschargers.compat.curios.DummyCuriosHandler;
import com.supermartijn642.wirelesschargers.compat.curios.ICuriosHandler;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Created 04/02/2022 by SuperMartijn642
 */
public class ModCompatibility {

    public static ICuriosHandler curios;

    public static void init(FMLCommonSetupEvent e){
        // CuriosHandler is excluded from the build until there is a Curios build for Minecraft 26.4
        curios = new DummyCuriosHandler();
    }
}
