package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.menu.TransmutationGeneratorMenu;
import com.skallistey.equivalentintegrations.network.AdjustGeneratorPowerPacket;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import com.skallistey.equivalentintegrations.network.ToggleGeneratorPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class TransmutationGeneratorScreen extends AbstractContainerScreen<TransmutationGeneratorMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            "equivalentintegrations", "textures/gui/transmutation_generator_gui.png");
    private Button decreaseButton;
    private Button increaseButton;

    public TransmutationGeneratorScreen(TransmutationGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 182;
        imageHeight = 154;
    }

    private int delta() {
        int amount = 10;
        if (Screen.hasShiftDown()) amount *= 10;
        if (Screen.hasControlDown()) amount *= 5;
        if (Screen.hasAltDown()) amount = Math.max(1, amount / 2);
        return amount;
    }

    @Override
    protected void init() {
        super.init();
        decreaseButton = addRenderableWidget(new Button(leftPos + 83, topPos + 25, 30, 20,
                new TextComponent("-10"), button -> ModNetwork.CHANNEL.sendToServer(
                new AdjustGeneratorPowerPacket(menu.getGenerator().getBlockPos(), -delta()))));
        addRenderableWidget(new PowerButton(leftPos + 118, topPos + 25, 20, 20,
                new TextComponent(""), button -> ModNetwork.CHANNEL.sendToServer(new ToggleGeneratorPacket(
                menu.getGenerator().getBlockPos(), !menu.getGenerator().isGenerationEnabled()))));
        increaseButton = addRenderableWidget(new Button(leftPos + 143, topPos + 25, 30, 20,
                new TextComponent("+10"), button -> ModNetwork.CHANNEL.sendToServer(
                new AdjustGeneratorPowerPacket(menu.getGenerator().getBlockPos(), delta()))));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int amount = delta();
        decreaseButton.setMessage(new TextComponent("-" + amount));
        increaseButton.setMessage(new TextComponent("+" + amount));
        decreaseButton.active = menu.getGenerator().getPowerPerTick() - amount > 0;
        increaseButton.active = menu.getGenerator().getPowerPerTick() + amount < 50000;
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        blit(pose, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, new TranslatableComponent("container.equivalentintegrations.transmutation_generator"), 8, 6, 0x404040);
        String power = Integer.toString(menu.getGenerator().getPowerPerTick());
        font.draw(pose, power, 128 - font.width(power) / 2, 53, 0x404040);
    }

    private final class PowerButton extends Button {
        PowerButton(int x, int y, int width, int height, Component message, OnPress press) {
            super(x, y, width, height, message, press);
        }

        @Override
        public void renderButton(PoseStack pose, int mouseX, int mouseY, float partialTick) {
            super.renderButton(pose, mouseX, mouseY, partialTick);
            RenderSystem.setShaderTexture(0, TEXTURE);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            TransmutationGeneratorScreen.this.blit(pose, x + 2, y + 2, 192, menu.getGenerator().isGenerationEnabled() ? 0 : 16, 16, 16);
        }
    }
}
