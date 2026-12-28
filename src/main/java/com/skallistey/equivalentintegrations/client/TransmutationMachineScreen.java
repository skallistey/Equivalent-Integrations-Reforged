package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.menu.TransmutationMachineMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.TranslatableComponent;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import com.skallistey.equivalentintegrations.network.ToggleMachineFilterPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class TransmutationMachineScreen extends AbstractContainerScreen<TransmutationMachineMenu> {
    public TransmutationMachineScreen(TransmutationMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new Button(leftPos + 8, topPos + 58, 78, 20,
                new TranslatableComponent(menu.getMachine().isForbidNbt() ? "gui.equivalentintegrations.nbt_blocked" : "gui.equivalentintegrations.nbt_allowed"),
                button -> {
                    boolean next = !menu.getMachine().isForbidNbt();
                    ModNetwork.CHANNEL.sendToServer(new ToggleMachineFilterPacket(
                            menu.getMachine().getBlockPos(), 0, next));
                    button.setMessage(new TranslatableComponent(next ? "gui.equivalentintegrations.nbt_blocked" : "gui.equivalentintegrations.nbt_allowed"));
                }));
        addRenderableWidget(new Button(leftPos + 90, topPos + 58, 78, 20,
                new TranslatableComponent(menu.getMachine().isForbidDamaged() ? "gui.equivalentintegrations.damage_blocked" : "gui.equivalentintegrations.damage_allowed"),
                button -> {
                    boolean next = !menu.getMachine().isForbidDamaged();
                    ModNetwork.CHANNEL.sendToServer(new ToggleMachineFilterPacket(
                            menu.getMachine().getBlockPos(), 1, next));
                    button.setMessage(new TranslatableComponent(next ? "gui.equivalentintegrations.damage_blocked" : "gui.equivalentintegrations.damage_allowed"));
                }));
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        fill(pose, x, y, x + imageWidth, y + imageHeight, 0xFF343434);
        fill(pose, x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        fill(pose, x + 7, y + 7, x + imageWidth - 7, y + 72, 0xFF777777);
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, 8, 6, 0x404040);
        font.draw(pose, new TranslatableComponent("container.inventory"), 8, imageHeight - 94, 0x404040);
    }
}