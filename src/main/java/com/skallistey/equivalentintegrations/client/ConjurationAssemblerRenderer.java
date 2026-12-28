package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.block.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.RenderProperties;

import javax.annotation.Nullable;

/**
 * Renders the assembler as a 3D frame containing its actual filter item.
 * The frame is a separately baked cube model so the nested item keeps its
 * own model, transforms, animation and tint instead of being flattened into
 * the assembler's inventory icon.
 */
public final class ConjurationAssemblerRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ModelResourceLocation FRAME_MODEL = new ModelResourceLocation(
            "equivalentintegrations:conjuration_assembler_frame_3d", "inventory");
    private static final ModelResourceLocation EMPTY_MODEL = new ModelResourceLocation(
            "equivalentintegrations:conjuration_assembler_plain", "inventory");

    public ConjurationAssemblerRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack assembler, ItemTransforms.TransformType transformType,
                             PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        Minecraft minecraft = Minecraft.getInstance();
        var itemRenderer = minecraft.getItemRenderer();
        ItemStack filter = ConjurationAssemblerItem.getFilter(assembler);

        if (filter.isEmpty()) {
            BakedModel emptyModel = minecraft.getModelManager().getModel(EMPTY_MODEL);
            itemRenderer.render(assembler, transformType, false, poseStack, buffer,
                    packedLight, packedOverlay, emptyModel);
            return;
        }

        ItemStack renderedFilter = filter.copy();
        renderedFilter.setCount(1);

        // The original model nests each contained item at 87.5% scale.
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.scale(0.875F, 0.875F, 0.875F);
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        itemRenderer.renderStatic(renderedFilter, transformType, packedLight,
                packedOverlay, poseStack, buffer, 0);
        poseStack.popPose();

        // Draw the transparent, textured 3D casing last, around the filter.
        BakedModel frameModel = minecraft.getModelManager().getModel(FRAME_MODEL);
        itemRenderer.render(assembler, transformType, false, poseStack, buffer,
                packedLight, packedOverlay, frameModel);
    }
}
