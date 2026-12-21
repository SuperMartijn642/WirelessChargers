package com.supermartijn642.wirelesschargers.generators;

import com.supermartijn642.core.generator.BlockStateGenerator;
import com.supermartijn642.core.generator.ResourceCache;
import com.supermartijn642.wirelesschargers.ChargerType;
import net.minecraft.block.BlockDirectional;
import net.minecraft.util.EnumFacing;

/**
 * Created 02/09/2022 by SuperMartijn642
 */
public class ChargerBlockStateGenerator extends BlockStateGenerator {

    public ChargerBlockStateGenerator(ResourceCache cache){
        super("wirelesschargers", cache);
    }

    @Override
    public void generate(){
        for(ChargerType type : ChargerType.values()){
            this.blockState(type.getBlock()).variantsForProperty(BlockDirectional.FACING, (state, builder) -> {
                EnumFacing facing = state.get(BlockDirectional.FACING);
                int x = facing == EnumFacing.UP ? 0 : facing == EnumFacing.DOWN ? 180 : 90;
                int y = 0;
                if(facing == EnumFacing.EAST)
                    y = 90;
                else if(facing == EnumFacing.SOUTH)
                    y = 180;
                else if(facing == EnumFacing.WEST)
                    y = 270;
                builder.model(type.modelType.blockModel, x, y);
            });
        }
    }
}
