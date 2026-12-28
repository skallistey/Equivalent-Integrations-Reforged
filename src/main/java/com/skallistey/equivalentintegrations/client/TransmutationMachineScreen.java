package com.skallistey.equivalentintegrations.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlock;
import com.skallistey.equivalentintegrations.menu.TransmutationMachineMenu;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.network.ToggleMachineFilterPacket;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class TransmutationMachineScreen extends AbstractContainerScreen<TransmutationMachineMenu> {
    private static final ResourceLocation CHAMBER_TEXTURE =
            new ResourceLocation("equivalentintegrations", "textures/gui/transmutation_chamber_gui.png");
    private static final ResourceLocation DISASSEMBLER_TEXTURE =
            new ResourceLocation("equivalentintegrations", "textures/gui/transmutation_disassembler_gui.png");

    private static final int FILTER_X = 148;
    private static final int NBT_Y = 21;
    private static final int DAMAGE_Y = 41;
    private static final int FILTER_SIZE = 18;

    public TransmutationMachineScreen(TransmutationMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 182;
        imageHeight = 154;
    }

    private boolean isDisassembler() {
        return menu.getMachine().getBlockState().getBlock() instanceof TransmutationMachineBlock block
                && block.getKind() == TransmutationMachineBlock.MachineKind.DISASSEMBLER;
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderTexture(0, isDisassembler() ? DISASSEMBLER_TEXTURE : CHAMBER_TEXTURE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        blit(pose, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        Component screenTitle = Component.translatable(isDisassembler()
                ? "container.equivalentintegrations.transmutation_disassembler"
                : "container.equivalentintegrations.transmutation_chamber");
        font.draw(pose, screenTitle, 8, 6, 0x404040);
        if (menu.getMachine().isForbidNbt()) {
            blit(pose, FILTER_X, NBT_Y, 182, 0, FILTER_SIZE, FILTER_SIZE);
        }
        if (menu.getMachine().isForbidDamaged()) {
            blit(pose, FILTER_X, DAMAGE_Y, 182, 20, FILTER_SIZE, FILTER_SIZE);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        int localX = (int) mouseX - leftPos;
        int localY = (int) mouseY - topPos;
        if (button == 0 && localX >= FILTER_X && localX < FILTER_X + FILTER_SIZE) {
            BlockPos pos = menu.getMachine().getBlockPos();
            if (localY >= NBT_Y && localY < NBT_Y + FILTER_SIZE) {
                ModNetwork.CHANNEL.sendToServer(new ToggleMachineFilterPacket(
                        pos, 0, !menu.getMachine().isForbidNbt()));
                return true;
            }
            if (localY >= DAMAGE_Y && localY < DAMAGE_Y + FILTER_SIZE) {
                ModNetwork.CHANNEL.sendToServer(new ToggleMachineFilterPacket(
                        pos, 1, !menu.getMachine().isForbidDamaged()));
                return true;
            }
        }
        return handled;
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + FILTER_X && mouseX < leftPos + FILTER_X + FILTER_SIZE) {
            int localY = mouseY - topPos;
            if (localY >= NBT_Y && localY < NBT_Y + FILTER_SIZE) {
                renderTooltip(pose, Component.translatable("gui.equivalentintegrations.forbid_nbt"), mouseX, mouseY);
            } else if (localY >= DAMAGE_Y && localY < DAMAGE_Y + FILTER_SIZE) {
                renderTooltip(pose, Component.translatable("gui.equivalentintegrations.forbid_damaged"), mouseX, mouseY);
            }
        }
        if (!isDisassembler()) {
            Slot hovered = getSlotUnderMouse();
            if (hovered != null) {
                ItemStack stack = hovered.getItem();
                if (!stack.isEmpty() && stack.is(ModContent.EFFICIENCY_CATALYST.get())) {
                    List<Component> tooltip = getTooltipFromItem(stack);
                    Component efficiency = stack.getCount() >= 4
                            ? Component.translatable("gui.equivalentintegrations.efficiency_unlimited")
                                    .withStyle(ChatFormatting.GOLD)
                            : Component.translatable("gui.equivalentintegrations.efficiency_threshold",
                                    com.skallistey.equivalentintegrations.block.TransmutationMachineBlockEntity.getEfficiencyThreshold(stack.getCount())).withStyle(ChatFormatting.GOLD);
                    tooltip.add(Math.min(1, tooltip.size()), efficiency);
                    renderTooltip(pose, tooltip, Optional.empty(), mouseX, mouseY);
                }
            }
        }
    }
}
