package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.menu.TransmutationGeneratorMenu;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import com.skallistey.equivalentintegrations.network.ToggleGeneratorPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.entity.player.Inventory;

public final class TransmutationGeneratorScreen extends AbstractContainerScreen<TransmutationGeneratorMenu> {
    public TransmutationGeneratorScreen(TransmutationGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos + 8;
        int y = topPos + 58;
        addRenderableWidget(new Button(x, y, 160, 20, new TranslatableComponent(
                menu.getGenerator().isGenerationEnabled() ? "gui.equivalentintegrations.generator.disable" : "gui.equivalentintegrations.generator.enable"),
                button -> {
                    boolean next = !menu.getGenerator().isGenerationEnabled();
                    ModNetwork.CHANNEL.sendToServer(new ToggleGeneratorPacket(
                            menu.getGenerator().getBlockPos(), next));
                    button.setMessage(new TranslatableComponent(next ? "gui.equivalentintegrations.generator.disable" : "gui.equivalentintegrations.generator.enable"));
                }));
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        fill(pose, x, y, x + imageWidth, y + imageHeight, 0xFF343434);
        fill(pose, x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        fill(pose, x + 7, y + 7, x + imageWidth - 7, y + 54, 0xFF777777);
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, 8, 6, 0x404040);
        font.draw(pose, new TranslatableComponent("gui.equivalentintegrations.generator.energy", menu.getGenerator().getStoredEnergy(), Math.max(2000, menu.getGenerator().getPowerPerTick() * 200)), 8, 20, 0x202020);
        font.draw(pose, new TranslatableComponent("gui.equivalentintegrations.generator.rate", menu.getGenerator().getPowerPerTick()), 8, 33, 0x202020);
        font.draw(pose, new TranslatableComponent("container.inventory"), 8, imageHeight - 94, 0x404040);
    }
}