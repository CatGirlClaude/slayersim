package catgirlclaude.slayersim.client;

import catgirlclaude.slayersim.client.MenuTheme.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Renders themed buttons, sliders, and selection-list backdrops for out-of-game menu GUIs
 * matching the active {@link MenuTheme}.
 */
public final class MenuThemeWidgetRenderer {

    private MenuThemeWidgetRenderer() {}

    public static void renderButtonFrame(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int w,
            int h,
            boolean active,
            boolean highlighted,
            boolean primary,
            float alpha,
            MenuTheme theme
    ) {
        if (w <= 2 || h <= 2) {
            return;
        }
        Palette p = theme.palette();
        int topFill;
        int bottomFill;
        int borderColor;
        int gleamColor;

        if (!active) {
            topFill = p.disabledTop();
            bottomFill = p.disabledBottom();
            borderColor = p.disabledBorder();
            gleamColor = 0x00000000;
        } else if (highlighted) {
            topFill = primary ? p.primaryHoverTop() : p.btnHoverTop();
            bottomFill = primary ? p.primaryHoverBottom() : p.btnHoverBottom();
            borderColor = primary ? p.primaryHoverBorder() : p.btnHoverBorder();
            gleamColor = p.gleamHover();
        } else {
            topFill = primary ? p.primaryTop() : p.btnTop();
            bottomFill = primary ? p.primaryBottom() : p.btnBottom();
            borderColor = primary ? p.primaryBorder() : p.btnBorder();
            gleamColor = p.gleamNormal();
        }

        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, scaleAlpha(topFill, alpha), scaleAlpha(bottomFill, alpha));
        g.outline(x, y, w, h, scaleAlpha(borderColor, alpha));
        if ((gleamColor >>> 24) > 0) {
            g.fill(x + 2, y + 1, x + w - 2, y + 2, scaleAlpha(gleamColor, alpha));
        }

        if (active && highlighted && w >= 56 && h >= 12) {
            int midY = y + h / 2;
            int pipColor = scaleAlpha(primary ? p.pipPrimary() : p.pipNormal(), alpha);
            g.fill(x + 6, midY - 1, x + 9, midY + 2, pipColor);
            g.fill(x + w - 9, midY - 1, x + w - 6, midY + 2, pipColor);
        }
    }

    public static void renderSlider(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int w,
            int h,
            double value,
            boolean active,
            boolean highlighted,
            float alpha,
            MenuTheme theme
    ) {
        if (w <= 8 || h <= 2) {
            return;
        }
        Palette p = theme.palette();
        double clamped = Math.max(0.0, Math.min(1.0, value));
        int trackTop = active ? p.sliderTrackTop() : p.disabledTop();
        int trackBottom = active ? p.sliderTrackBottom() : p.disabledBottom();
        int border = !active ? p.disabledBorder() : (highlighted ? p.btnHoverBorder() : p.btnBorder());

        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, scaleAlpha(trackTop, alpha), scaleAlpha(trackBottom, alpha));
        g.outline(x, y, w, h, scaleAlpha(border, alpha));

        int handleX = x + (int) (clamped * (w - 8));
        int fillRight = Math.min(x + w - 1, handleX + 4);
        if (active && fillRight > x + 1) {
            int trackInset = Math.max(3, h / 4);
            g.fillGradient(
                    x + 2,
                    y + trackInset,
                    fillRight,
                    y + h - trackInset,
                    scaleAlpha(p.sliderFillLeft(), alpha),
                    scaleAlpha(p.sliderFillRight(), alpha)
            );
        }

        int handleTop = active ? p.sliderHandleTop() : p.disabledTop();
        int handleBottom = active ? p.sliderHandleBottom() : p.disabledBottom();
        int handleBorder = !active ? p.disabledBorder() : (highlighted ? p.sliderHandleHoverBorder() : p.btnHoverBorder());
        g.fillGradient(handleX + 1, y + 1, handleX + 7, y + h - 1, scaleAlpha(handleTop, alpha), scaleAlpha(handleBottom, alpha));
        g.outline(handleX, y, 8, h, scaleAlpha(handleBorder, alpha));
    }

    public static void renderListBackground(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int width,
            int height,
            MenuTheme theme
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        g.fill(x, y, x + width, y + height, theme.palette().listBgColor());
    }

    public static void renderListSeparators(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int width,
            int bottomY,
            MenuTheme theme
    ) {
        if (width <= 0) {
            return;
        }
        int lineColor = theme.palette().listSeparatorColor();
        int shadowColor = 0x77000000;
        g.fill(x, y - 2, x + width, y, shadowColor);
        g.fill(x, y, x + width, y + 1, lineColor);
        g.fill(x, bottomY - 1, x + width, bottomY, lineColor);
        g.fill(x, bottomY, x + width, bottomY + 2, shadowColor);
    }

    public static void renderLoadingProgressBar(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int width,
            int height,
            float progress,
            MenuTheme theme
    ) {
        if (width <= 4) {
            return;
        }
        Palette p = theme.palette();
        float clamped = Math.max(0.0f, Math.min(1.0f, progress));
        int barH = Math.max(height, 8);
        int barY = y - (barH - height) / 2;

        g.fillGradient(x + 1, barY + 1, x + width - 1, barY + barH - 1, p.sliderTrackTop(), p.sliderTrackBottom());
        g.outline(x, barY, width, barH, p.btnHoverBorder());

        int innerW = Math.max(0, width - 2);
        int fillW = Math.round(innerW * clamped);
        if (fillW > 0) {
            int fillRight = x + 1 + fillW;
            g.fillGradient(x + 1, barY + 1, fillRight, barY + barH - 1, p.sliderFillLeft(), p.sliderFillRight());
            g.fill(x + 1, barY + 1, fillRight, barY + 2, p.gleamHover());
            if (fillW > 2) {
                g.fill(fillRight - 2, barY + 1, fillRight, barY + barH - 1, p.dividerPip());
            }
        }
    }

    public static int scaleAlpha(int argb, float alpha) {
        float clamped = Math.max(0.0f, Math.min(1.0f, alpha));
        int baseA = (argb >>> 24) & 0xFF;
        int scaledA = Math.round(baseA * clamped);
        return (scaledA << 24) | (argb & 0x00FFFFFF);
    }
}
