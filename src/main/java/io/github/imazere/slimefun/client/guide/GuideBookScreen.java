package io.github.imazere.slimefun.client.guide;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import io.github.imazere.slimefun.bridge.guide.GuideBookMenu;

/**
 * Custom guide Screen (beyond the vanilla chest navigator) for {@link GuideBookMenu}.
 */
@OnlyIn(Dist.CLIENT)
public final class GuideBookScreen extends AbstractContainerScreen<GuideBookMenu> {
    private static final Identifier BACKGROUND =
            Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int ROWS = GuideBookMenu.ROWS;

    public GuideBookScreen(GuideBookMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 114 + ROWS * 18);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int xo = (this.width - this.imageWidth) / 2;
        int yo = (this.height - this.imageHeight) / 2;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                BACKGROUND,
                xo,
                yo,
                0.0F,
                0.0F,
                this.imageWidth,
                ROWS * 18 + 17,
                256,
                256);
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                BACKGROUND,
                xo,
                yo + ROWS * 18 + 17,
                0.0F,
                126.0F,
                this.imageWidth,
                96,
                256,
                256);
    }
}
