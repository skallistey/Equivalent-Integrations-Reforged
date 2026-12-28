package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import com.skallistey.equivalentintegrations.network.ClearAssemblerFilterPacket;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import com.skallistey.equivalentintegrations.network.SetAssemblerColorPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.entity.player.Inventory;

public final class ConjurationAssemblerScreen extends AbstractContainerScreen<ConjurationAssemblerMenu> {
    public ConjurationAssemblerScreen(ConjurationAssemblerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 222;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new Button(leftPos + 104, topPos + 56, 64, 20,
                new TranslatableComponent("gui.equivalentintegrations.assembler.clear_filter"), button -> ModNetwork.CHANNEL.sendToServer(
                new ClearAssemblerFilterPacket(menu.getAssemblerSlot()))));

        for (int color = 0; color < 16; color++) {
            final int selectedColor = color;
            int column = color % 4;
            int row = color / 4;
            addRenderableWidget(new Button(leftPos + 8 + column * 20, topPos + 54 + row * 20, 18, 18,
                    new TranslatableComponent("gui.equivalentintegrations.assembler.color_number", Integer.toHexString(color).toUpperCase()),
                    button -> {
                        ModNetwork.CHANNEL.sendToServer(new SetAssemblerColorPacket(
                                menu.getAssemblerSlot(), selectedColor));
                    }));
        }
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        fill(pose, x, y, x + imageWidth, y + imageHeight, 0xFF343434);
        fill(pose, x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        fill(pose, x + 7, y + 7, x + imageWidth - 7, y + 132, 0xFF777777);
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, 8, 6, 0x404040);
        font.draw(pose, new TranslatableComponent("gui.equivalentintegrations.assembler.color"), 8, 40, 0x202020);
        font.draw(pose, new TranslatableComponent("gui.equivalentintegrations.assembler.filter"), 118, 20, 0x202020);
        font.draw(pose, new TranslatableComponent("container.inventory"), 8, imageHeight - 94, 0x404040);
    }
}