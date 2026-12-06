package catgirlclaude.slayersim.mixin.client;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.client.MenuTheme;
import catgirlclaude.slayersim.client.MenuThemeManager;
import catgirlclaude.slayersim.client.MenuThemeWidgetRenderer;
import catgirlclaude.slayersim.client.SkyblockWorldListHelper;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Customizes SkyBlock world entries in {@link WorldSelectionList} with a proper display name,
 * clean subtitle/info text, the bundled 64x64 SkyBlock icon, and a pinned accent highlight.
 */
@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class SkyblockWorldListEntryMixin extends WorldSelectionList.Entry {

    @Shadow
    @Final
    private WorldSelectionList list;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private LevelSummary summary;

    @Shadow
    @Final
    private FaviconTexture icon;

    @Shadow
    @Final
    private StringWidget worldNameText;

    @Shadow
    @Final
    private StringWidget idAndLastPlayedText;

    @Shadow
    @Final
    private StringWidget infoText;

    @Shadow
    private int getTextX() {
        return 0;
    }

    @Unique
    private boolean slayersim$skyblockWorld;

    @Inject(method = "loadIcon", at = @At("HEAD"), cancellable = true)
    private void slayersim$loadSkyblockWorldIcon(CallbackInfo ci) {
        if (!SkyblockWorldListHelper.isSkyblockWorld(this.summary)) {
            return;
        }
        try (InputStream stream = this.minecraft.getResourceManager().open(SkyblockWorldListHelper.SKYBLOCK_WORLD_ICON)) {
            this.icon.upload(NativeImage.read(stream));
            ci.cancel();
        } catch (Throwable t) {
            Slayersim.LOGGER.warn("Failed to load bundled SkyBlock world icon, falling back to vanilla", t);
        }
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void slayersim$customizeSkyblockEntryLabels(
            WorldSelectionList outerList,
            WorldSelectionList list,
            LevelSummary summary,
            CallbackInfo ci
    ) {
        this.slayersim$skyblockWorld = SkyblockWorldListHelper.isSkyblockWorld(this.summary);
        if (!this.slayersim$skyblockWorld) {
            return;
        }

        int maxTextWidth = this.list.getRowWidth() - this.getTextX() - 2;

        Component nameComponent = SkyblockWorldListHelper.formatDisplayNameComponent(this.summary);
        this.worldNameText.setMessage(nameComponent);
        this.worldNameText.setMaxWidth(maxTextWidth);
        this.worldNameText.setTooltip(
                this.minecraft.font.width(nameComponent) > maxTextWidth
                        ? Tooltip.create(nameComponent)
                        : null
        );

        long lastPlayed = this.summary.getLastPlayed();
        String formattedLastPlayed = lastPlayed != -1L
                ? WorldSelectionList.DATE_FORMAT.format(
                        ZonedDateTime.ofInstant(Instant.ofEpochMilli(lastPlayed), ZoneId.systemDefault()))
                : null;
        String subtitleString = SkyblockWorldListHelper.formatSubtitleText(
                this.summary.getLevelId(),
                formattedLastPlayed
        );
        Component subtitleComponent = Component.literal(subtitleString).withColor(0xFF808080);
        this.idAndLastPlayedText.setMessage(subtitleComponent);
        this.idAndLastPlayedText.setMaxWidth(maxTextWidth);
        this.idAndLastPlayedText.setTooltip(
                this.minecraft.font.width(subtitleString) > maxTextWidth
                        ? Tooltip.create(subtitleComponent)
                        : null
        );

        Component customInfo = SkyblockWorldListHelper.formatInfoComponent(this.summary);
        if (customInfo != null) {
            this.infoText.setMessage(customInfo);
            this.infoText.setMaxWidth(maxTextWidth);
            this.infoText.setTooltip(
                    this.minecraft.font.width(customInfo) > maxTextWidth
                            ? Tooltip.create(customInfo)
                            : null
            );
        }
    }

    @Inject(method = "extractContent", at = @At("HEAD"))
    private void slayersim$renderPinnedBackdrop(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            boolean hovered,
            float partialTick,
            CallbackInfo ci
    ) {
        if (!this.slayersim$skyblockWorld) {
            return;
        }
        int left = this.getX() + 1;
        int top = this.getY() + 1;
        int right = this.getX() + this.getWidth() - 1;
        int bottom = this.getY() + this.getHeight() - 1;
        if (right <= left + 4 || bottom <= top + 2) {
            return;
        }

        if (MenuThemeManager.shouldApplyCustomTheme(this.minecraft)) {
            MenuTheme theme = MenuThemeManager.getCurrentTheme();
            MenuTheme.Palette p = theme.palette();
            int topTint = MenuThemeWidgetRenderer.scaleAlpha(p.primaryTop(), hovered ? 0.42f : 0.28f);
            int bottomTint = MenuThemeWidgetRenderer.scaleAlpha(p.primaryBottom(), hovered ? 0.42f : 0.28f);
            guiGraphics.fillGradient(left, top, right, bottom, topTint, bottomTint);
            guiGraphics.fill(left, top, left + 2, bottom, p.dividerCenter());
        } else {
            guiGraphics.fill(left, top, right, bottom, hovered ? 0x38FFD859 : 0x26FFD859);
            guiGraphics.fill(left, top, left + 2, bottom, 0xCCFFD859);
        }
    }

    @Inject(method = "extractContent", at = @At("TAIL"))
    private void slayersim$renderPinnedBadge(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            boolean hovered,
            float partialTick,
            CallbackInfo ci
    ) {
        if (!this.slayersim$skyblockWorld) {
            return;
        }
        Component badge = Component.literal("★ Pinned");
        int badgeWidth = this.minecraft.font.width(badge);
        int badgeX = this.getContentRight() - badgeWidth - 3;
        if (this.getTextX() + this.worldNameText.getWidth() + 6 >= badgeX) {
            return;
        }
        int badgeColor = MenuThemeManager.shouldApplyCustomTheme(this.minecraft)
                ? MenuThemeManager.getCurrentTheme().palette().dividerCenter()
                : 0xFFD4AF5A;
        guiGraphics.text(this.minecraft.font, badge, badgeX, this.getContentY() + 1, badgeColor);
    }
}
