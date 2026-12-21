package com.supermartijn642.wirelesschargers.generators;

import com.supermartijn642.core.generator.BlockStateGenerator;
import com.supermartijn642.core.generator.ResourceCache;
import com.supermartijn642.wirelesschargers.ChargerType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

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
            this.blockState(type.getBlock()).variantsForProperty(BlockStateProperties.FACING, (state, builder) -> {
                Direction facing = state.get(BlockStateProperties.FACING);
                int x = facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
                int y = switch(facing){
                    case EAST -> 90;
                    case SOUTH -> 180;
                    case WEST -> 270;
                    default -> 0;
                };
                builder.model(type.modelType.blockModel, x, y);
            });
        }
    }
}
