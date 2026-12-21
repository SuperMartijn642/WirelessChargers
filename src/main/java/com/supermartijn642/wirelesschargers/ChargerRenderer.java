package com.supermartijn642.wirelesschargers;

import com.mojang.blaze3d.platform.GlStateManager;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.render.RenderUtils;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.Quaternion;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.Random;

/**
 * Created 7/9/2021 by SuperMartijn642
 */
public class ChargerRenderer implements CustomBlockEntityRenderer<ChargerBlockEntity> {

    @Override
    public void render(ChargerBlockEntity entity, float partialTicks, int combinedOverlay){
        IBakedModel model = ClientUtils.getMinecraft().getModelManager().getModel(entity.type.modelType.ringModel);

        // The item renderer uses an entity without a level, which is always upright
        Direction facing = Direction.UP;
        if(entity.hasLevel()){
            BlockState state = entity.getBlockState();
            if(state.getBlock() instanceof ChargerBlock)
                facing = state.getValue(BlockStateProperties.FACING);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translated(0.5, 0.5, 0.5);
        switch(facing){
            case DOWN:
                GlStateManager.rotated(180, 1, 0, 0);
                break;
            case NORTH:
                GlStateManager.rotated(-90, 1, 0, 0);
                break;
            case SOUTH:
                GlStateManager.rotated(90, 1, 0, 0);
                break;
            case EAST:
                GlStateManager.rotated(-90, 0, 0, 1);
                break;
            case WEST:
                GlStateManager.rotated(90, 0, 0, 1);
                break;
            default:
                break;
        }
        GlStateManager.translated(-0.5, -0.5, -0.5);
        GlStateManager.translated(0.5, 0.05 * Math.sin((entity.renderingTickCount + partialTicks) % 100 / 100d * 2 * Math.PI), 0.5);
        Quaternion quaternion = new Quaternion(0, (entity.renderingRotation + entity.renderingRotationSpeed * partialTicks) / 3, 0, false);
        GlStateManager.rotated(quaternion.i(), quaternion.j(), quaternion.k(), quaternion.r());
        GlStateManager.translated(-0.5, 0, -0.5);

        ClientUtils.getBlockRenderer().getModelRenderer().renderModel(
            model, 1, 1, 1, 1
        );

        GlStateManager.translated(0, entity.type.modelType.ringYOffset, 0);

        ClientUtils.getBlockRenderer().getModelRenderer().renderModel(
            model, 1, 1, 1, 1
        );

        GlStateManager.popMatrix();

        if(entity.isAreaHighlighted()){
            AxisAlignedBB area = entity.getOperatingArea().move(-entity.getBlockPos().getX(), -entity.getBlockPos().getY(), -entity.getBlockPos().getZ()).inflate(0.05);

            Random random = new Random(entity.getBlockPos().hashCode());

            float red = random.nextFloat();
            float green = random.nextFloat();
            float blue = random.nextFloat();
            float alpha = 0.2f;

            RenderUtils.renderBox(area, red, green, blue, true);
            RenderUtils.renderBoxSides(area, red, green, blue, alpha, true);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ChargerBlockEntity entity){
        return true;
    }
}
