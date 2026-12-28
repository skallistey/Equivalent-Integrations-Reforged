package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import com.skallistey.equivalentintegrations.network.ClearAssemblerFilterPacket;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import com.skallistey.equivalentintegrations.network.SetAssemblerColorPacket;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class ConjurationAssemblerScreen extends AbstractContainerScreen<ConjurationAssemblerMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            "equivalentintegrations", "textures/gui/conjuration_assembler_gui.png");
    private static final int[] COLOR_REMAP = {0, 1, 2, 3, 8, 9, 10, 11, 4, 5, 6, 7, 12, 13, 14, 15};

    public ConjurationAssemblerScreen(ConjurationAssemblerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 182;
        imageHeight = 154;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < 16; i++) {
            final int color = i;
            int cell = COLOR_REMAP[i];
            int x = leftPos + 9 + (cell % 4) * 12;
            int y = topPos + 20 + (cell / 4) * 12;
            addRenderableWidget(new ColorButton(x, y, color));
        }
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        blit(pose, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, new TranslatableComponent("container.equivalentintegrations.conjuration_assembler"), 8, 6, 0x404040);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        if (button == 1 && x >= 83 && x < 101 && y >= 32 && y < 50) {
            ModNetwork.CHANNEL.sendToServer(new ClearAssemblerFilterPacket(menu.getAssemblerSlot()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private final class ColorButton extends AbstractWidget {
        private final int color;

        ColorButton(int x, int y, int color) {
            super(x, y, 12, 12, new TextComponent(""));
            this.color = color;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            ModNetwork.CHANNEL.sendToServer(new SetAssemblerColorPacket(menu.getAssemblerSlot(), color));
        }

        @Override
        protected void renderButton(PoseStack pose, int mouseX, int mouseY, float partialTick) {
            RenderSystem.setShaderTexture(0, TEXTURE);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            int sourceX = (color % 4) * 24;
            int sourceY = (color / 4) * 24 + 156;
            if (menu.getAssemblerColor() == color) sourceX += 12;
            else if (isHovered) sourceY += 12;
            ConjurationAssemblerScreen.this.blit(pose, x, y, sourceX, sourceY, 12, 12);
        }
    }
}
