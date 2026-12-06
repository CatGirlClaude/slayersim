package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Non-selectable gap and horizontal divider separating pinned SkyBlock worlds from normal worlds
 * in the Singleplayer {@link WorldSelectionList}.
 */
public final class SkyblockWorldDividerEntry extends WorldSelectionList.Entry {

    private final Minecraft minecraft;

    public SkyblockWorldDividerEntry(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        return false;
    }

    @Override
    public Component getNarration() {
        return CommonComponents.EMPTY;
    }

    @Override
    public void extractContent(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            boolean hovered,
            float partialTick
    ) {
        int left = this.getContentX() + 4;
        int right = this.getContentRight() - 4;
        if (right <= left + 16) {
            return;
        }
        int midY = this.getY() + this.getHeight() / 2;
        int centerX = (left + right) / 2;
        int span = (right - left) / 2;
        int midHalf = Math.min(54, Math.max(18, span / 2));
        int coreHalf = Math.min(20, Math.max(8, span / 5));

        if (MenuThemeManager.shouldApplyCustomTheme(this.minecraft)) {
            Palette p = MenuThemeManager.getCurrentTheme().palette();
            guiGraphics.fill(left, midY, centerX - midHalf, midY + 1, p.dividerOuter());
            guiGraphics.fill(centerX + midHalf, midY, right, midY + 1, p.dividerOuter());
            guiGraphics.fill(centerX - midHalf, midY, centerX + midHalf, midY + 1, p.dividerMid());
            guiGraphics.fill(centerX - coreHalf, midY, centerX + coreHalf, midY + 1, p.dividerCenter());
            guiGraphics.fill(centerX - 1, midY - 1, centerX + 2, midY + 2, p.dividerPip());
        } else {
            guiGraphics.fill(left, midY + 1, right, midY + 2, 0x55000000);
            guiGraphics.fill(left, midY, centerX - midHalf, midY + 1, 0x55AAAAAA);
            guiGraphics.fill(centerX + midHalf, midY, right, midY + 1, 0x55AAAAAA);
            guiGraphics.fill(centerX - midHalf, midY, centerX + midHalf, midY + 1, 0x99DDDDDD);
            guiGraphics.fill(centerX - 1, midY - 1, centerX + 2, midY + 2, 0xBBFFD859);
        }
    }
}
