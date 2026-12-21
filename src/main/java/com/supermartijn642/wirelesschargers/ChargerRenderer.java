package com.supermartijn642.wirelesschargers;

import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.render.RenderUtils;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.Random;

/**
 * Created 7/9/2021 by SuperMartijn642
 */
public class ChargerRenderer implements CustomBlockEntityRenderer<ChargerBlockEntity> {

    @Override
    public void render(ChargerBlockEntity entity, float partialTicks, int combinedOverlay, float alpha){
        IBakedModel model = ClientUtils.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes().getModelManager().getModel(new ModelResourceLocation(entity.type.modelType.ringModel, ""));

        // The item uses a dummy block entity without a world, which renders upright
        EnumFacing facing = EnumFacing.UP;
        if(entity.hasWorld()){
            IBlockState blockState = entity.getWorld().getBlockState(entity.getPos());
            if(blockState.getBlock() instanceof ChargerBlock)
                facing = blockState.getValue(BlockDirectional.FACING);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5, 0.5, 0.5);
        switch(facing){
            case DOWN:
                GlStateManager.rotate(180, 1, 0, 0);
                break;
            case NORTH:
                GlStateManager.rotate(-90, 1, 0, 0);
                break;
            case SOUTH:
                GlStateManager.rotate(90, 1, 0, 0);
                break;
            case EAST:
                GlStateManager.rotate(-90, 0, 0, 1);
                break;
            case WEST:
                GlStateManager.rotate(90, 0, 0, 1);
                break;
            default:
                break;
        }
        GlStateManager.translate(-0.5, -0.5, -0.5);
        GlStateManager.translate(0.5, 0.05 * Math.sin((entity.renderingTickCount + partialTicks) % 100 / 100d * 2 * Math.PI), 0.5);
        GlStateManager.rotate((float)Math.toDegrees((entity.renderingRotation + entity.renderingRotationSpeed * partialTicks) / 3), 0, 1, 0);
        GlStateManager.translate(-0.5, 0, -0.5);

        ClientUtils.getBlockRenderer().getBlockModelRenderer().renderModelBrightnessColor(
            model, alpha, 1, 1, 1
        );

        GlStateManager.translate(0, entity.type.modelType.ringYOffset, 0);

        ClientUtils.getBlockRenderer().getBlockModelRenderer().renderModelBrightnessColor(
            model, alpha, 1, 1, 1
        );

        GlStateManager.popMatrix();

        if(entity.isAreaHighlighted()){
            AxisAlignedBB area = entity.getOperatingArea().offset(-entity.getPos().getX(), -entity.getPos().getY(), -entity.getPos().getZ()).grow(0.05);

            Random random = new Random(entity.getPos().hashCode());

            float red = random.nextFloat();
            float green = random.nextFloat();
            float blue = random.nextFloat();
            alpha *= 0.2f;

            RenderUtils.renderBox(area, red, green, blue, true);
            RenderUtils.renderBoxSides(area, red, green, blue, alpha, true);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ChargerBlockEntity entity){
        return true;
    }
}
