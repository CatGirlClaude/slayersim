package catgirlclaude.slayersim.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Color themes for the SlayerSim main title screen and out-of-game menu GUIs.
 */
public enum MenuTheme {

    CRIMSON(
            "crimson",
            "Crimson",
            true,
            0xFFE03A1E,
            1.0f,
            true,
            new Palette(
                    0xFF07030A, 0xFF140610, 0xFF330A13, 0xFF6B1519, 0xFFB32D19, 0xFFD94B1E, 0xFF470C10,
                    0x00EEDDD6, 0x00E06868,
                    0x00C82018, 0x00E03A1A, 0x00FF6E24, 0xFFE84C1E, 0xFF0C0308,
                    0x9916070F, 0x66A8291A, 0xBB1E0811, 0x99E04820,
                    0xFF260911, 0x44A82B1E, 0x005A1416, 0x4C8C1F18,
                    0xFF16050A, 0x66CC3A1C, 0x00FF6E1E,
                    0xFF0B0307, 0x557A1A1A, 0x00FF4D1A, 0xEEFFA833,
                    0x00FFD25A, 0x00FF7B24, 0x00E0341E, 0x00FF541A,
                    0x882E121A, 0x774A2026,
                    0x66050208, 0x8A080207, 0x960B0309,
                    0x9E0D0409, 0xBB7A221A,
                    0xDD1A0408, 0x88A82414, 0xFFF7C95C,
                    0x667A1A1E, 0xCCBA381E, 0xFFF5B841, 0xFFFFE082,
                    0xB811050A, 0xD41D0810, 0xAA5E1C24, 0xFFE8D8C8,
                    0xD43D1017, 0xE85E1B1A, 0xFFFF9A36, 0xFFFFFFFF,
                    0xCC210A0E, 0xE0361114, 0xCC9E3C1E, 0xFFFFCA5C,
                    0xDD4A1415, 0xEE6E2219, 0xFFFFD066, 0xFFFFE58F,
                    0x8810060A, 0x9916080C, 0x663B161B, 0xFF7D6B68,
                    0x28FF8844, 0x55FFD080, 0xFFFF9A36, 0xFFFFE082,
                    0xBB0D0408, 0xCC18080D, 0xCC9E3820, 0xEED95826, 0xFFD07828, 0xFFEEA23C, 0xFFFFD066
            )
    ),
    AQUATIC(
            "aquatic",
            "Aquatic",
            true,
            0xFF28B8D8,
            0.58f,
            false,
            new Palette(
                    0xFF030B17, 0xFF071B30, 0xFF0C314E, 0xFF125275, 0xFF1E7E9C, 0xFF2EA4B8, 0xFF0B354D,
                    0x00E4F7FF, 0x007CE0F5,
                    0x001B7FA8, 0x0038B2D4, 0x007CE4F5, 0xFFCFF8FF, 0xFFE6FAFF,
                    0x880B2238, 0x552E9EC2, 0xAA0E2B45, 0x8848C2DF,
                    0xFF0B273D, 0x44369CC4, 0x000F4866, 0x481D7E9E,
                    0xFF071B2E, 0x6638B5DB, 0x0066F0FF,
                    0xFF04101D, 0x552486AD, 0x0024B8D8, 0xDD8CF7FF,
                    0x00D8FAFF, 0x005CE1F5, 0x0024A8D8, 0x0032C5EB,
                    0x7714324A, 0x661E4A69,
                    0x66020812, 0x86030C18, 0x92041122,
                    0x9C051426, 0xBB2688AE,
                    0xDD03101D, 0x881A6F96, 0xFFD6F6FF,
                    0x661D6085, 0xCC33A4C9, 0xFF7AE8FA, 0xFFE0FBFF,
                    0xB8061424, 0xD40A2036, 0xAA21688C, 0xFFD2ECF7,
                    0xD40D2F4A, 0xE814486E, 0xFF5CE1F5, 0xFFFFFFFF,
                    0xCC0A2238, 0xE0113654, 0xCC2E96BA, 0xFF9DF0FF,
                    0xDD134061, 0xEE1C5A82, 0xFF8EF0FF, 0xFFE3FBFF,
                    0x8807121E, 0x990A1A29, 0x661D4259, 0xFF6B8596,
                    0x285CD8F5, 0x55A8F2FF, 0xFF5CE1F5, 0xFFB8F6FF,
                    0xBB05121F, 0xCC091D30, 0xCC1E7A9E, 0xEE3EC6E6, 0xFF42C0DE, 0xFF8BEFFF, 0xFFA8F5FF
            )
    ),
    END(
            "end",
            "The End",
            true,
            0xFFA84CFF,
            0.92f,
            true,
            new Palette(
                    0xFF06020D, 0xFF110622, 0xFF230B42, 0xFF3E126B, 0xFF6A1FA8, 0xFF8E33CC, 0xFF22083B,
                    0x00F2E4FF, 0x00D87BFF,
                    0x006E18B8, 0x009B2EE0, 0x00D866FF, 0xFFE88CFF, 0xFF06020B,
                    0x99140826, 0x668D36C9, 0xBB1D0B36, 0x99C454F5,
                    0xFF1C0933, 0x448E38C9, 0x003A1063, 0x4C6B21A8,
                    0xFF110521, 0x66B04CE6, 0x00E066FF,
                    0xFF090312, 0x556D259E, 0x00A636E8, 0xEEF0A8FF,
                    0x00F6C4FF, 0x00D26BFF, 0x009C36E0, 0x00BA47F5,
                    0x8824113B, 0x77391B59,
                    0x6604010A, 0x8A070212, 0x960B041B,
                    0x9E0D051E, 0xBB7C2BB8,
                    0xDD120421, 0x887A24B5, 0xFFE6C8FF,
                    0x665B1D8A, 0xCC9A3AD6, 0xFFD87BFF, 0xFFF5C8FF,
                    0xB80E051B, 0xD4180A2B, 0xAA5E228F, 0xFFE5D4F7,
                    0xD42D0F4F, 0xE8471875, 0xFFC670FF, 0xFFFFFFFF,
                    0xCC18082B, 0xE0281045, 0xCC983AD6, 0xFFE3A6FF,
                    0xDD381561, 0xEE53208A, 0xFFE49EFF, 0xFFF7DBFF,
                    0x880B0614, 0x99120A1E, 0x663A1F54, 0xFF7B698C,
                    0x28C46BFF, 0x55EAB5FF, 0xFFC670FF, 0xFFECA8FF,
                    0xBB0A0414, 0xCC130824, 0xCC7B28B5, 0xEEBE52F2, 0xFFB854EB, 0xFFE08FFF, 0xFFECA8FF
            )
    ),
    HUB(
            "hub",
            "The Hub",
            true,
            0xFF44C767,
            0.68f,
            false,
            new Palette(
                    0xFF040D09, 0xFF091D14, 0xFF113522, 0xFF1C5633, 0xFF338748, 0xFF52A854, 0xFF123620,
                    0x00F3FAE6, 0x00A8E890,
                    0x002B8A4E, 0x0052B565, 0x00A6DE7A, 0xFFE8F7B0, 0xFFF7F2C8,
                    0x880A1F14, 0x55429E56, 0xAA0E2B1B, 0x8862BF68,
                    0xFF0C2618, 0x44429E56, 0x00164729, 0x482B7841,
                    0xFF081A10, 0x664BB55E, 0x00FFD266,
                    0xFF040F09, 0x552E7841, 0x0038B85C, 0xDDFFE07D,
                    0x00FFF099, 0x007CE675, 0x003AB856, 0x005CD668,
                    0x77162E20, 0x66224730,
                    0x66020A06, 0x86040F09, 0x9206160D,
                    0x9C071A10, 0xBB3B8C4E,
                    0xDD08170E, 0x88358A44, 0xFFF7D86B,
                    0x66266138, 0xCC4DA85A, 0xFFE8C958, 0xFFFFF0A8,
                    0xB807170F, 0xD40D2618, 0xAA296B3D, 0xFFDAF0DF,
                    0xD4123622, 0xE81C5232, 0xFF6CE082, 0xFFFFFFFF,
                    0xCC0D2617, 0xE0163D24, 0xCC48A85A, 0xFFF7DB7C,
                    0xDD1A4A2B, 0xEE286B3E, 0xFFFFD86B, 0xFFFFEE9C,
                    0x8808140E, 0x990D1F15, 0x66244731, 0xFF6E8A77,
                    0x2878E088, 0x55B8F5AE, 0xFF6CE082, 0xFFFFE48C,
                    0xBB06140C, 0xCC0B2115, 0xCC2C8745, 0xEE58CC6B, 0xFF5CC96C, 0xFF9AF098, 0xFFB8FFA8
            )
    ),
    VANILLA(
            "vanilla",
            "Vanilla",
            false,
            0xFF8C8C8C,
            1.0f,
            false,
            CRIMSON.palette
    );

    public record Palette(
            int sky0,
            int sky1,
            int sky2,
            int sky3,
            int horizonA,
            int horizonB,
            int chasmBottom,
            int starPrimaryRgb,
            int starAccentRgb,
            int orbOuterRgb,
            int orbMidRgb,
            int orbCoronaRgb,
            int orbRimArgb,
            int orbCoreArgb,
            int farCloudBody,
            int farCloudRim,
            int nearCloudBody,
            int nearCloudRim,
            int farMountainFill,
            int farMountainRim,
            int farMistTop,
            int farMistBottom,
            int midCragFill,
            int midCragRim,
            int ruinGlowRgb,
            int nearCliffFill,
            int nearCliffRim,
            int fissureRgb,
            int fissureCoreArgb,
            int emberHotRgb,
            int emberWarmRgb,
            int emberCoolRgb,
            int emberBloomRgb,
            int ashLargeArgb,
            int ashSmallArgb,
            int vignetteTop,
            int subScreenVeilTop,
            int subScreenVeilBottom,
            int listBgColor,
            int listSeparatorColor,
            int titleShadowDark,
            int titleShadowGlow,
            int titleColor,
            int dividerOuter,
            int dividerMid,
            int dividerCenter,
            int dividerPip,
            int btnTop,
            int btnBottom,
            int btnBorder,
            int btnLabel,
            int btnHoverTop,
            int btnHoverBottom,
            int btnHoverBorder,
            int btnHoverLabel,
            int primaryTop,
            int primaryBottom,
            int primaryBorder,
            int primaryLabel,
            int primaryHoverTop,
            int primaryHoverBottom,
            int primaryHoverBorder,
            int primaryHoverLabel,
            int disabledTop,
            int disabledBottom,
            int disabledBorder,
            int disabledLabel,
            int gleamNormal,
            int gleamHover,
            int pipNormal,
            int pipPrimary,
            int sliderTrackTop,
            int sliderTrackBottom,
            int sliderFillLeft,
            int sliderFillRight,
            int sliderHandleTop,
            int sliderHandleBottom,
            int sliderHandleHoverBorder
    ) {}

    private final String id;
    private final String displayName;
    private final boolean custom;
    private final int swatchColor;
    private final float particleSpeedScale;
    private final boolean celestialOffsetCore;
    private final Palette palette;

    MenuTheme(
            String id,
            String displayName,
            boolean custom,
            int swatchColor,
            float particleSpeedScale,
            boolean celestialOffsetCore,
            Palette palette
    ) {
        this.id = id;
        this.displayName = displayName;
        this.custom = custom;
        this.swatchColor = swatchColor;
        this.particleSpeedScale = particleSpeedScale;
        this.celestialOffsetCore = celestialOffsetCore;
        this.palette = palette;
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public boolean isCustom() {
        return this.custom;
    }

    public int swatchColor() {
        return this.swatchColor;
    }

    public float particleSpeedScale() {
        return this.particleSpeedScale;
    }

    public boolean celestialOffsetCore() {
        return this.celestialOffsetCore;
    }

    public Palette palette() {
        return this.palette;
    }

    public MenuTheme next() {
        MenuTheme[] all = values();
        return all[(this.ordinal() + 1) % all.length];
    }

    public MenuTheme previous() {
        MenuTheme[] all = values();
        return all[(this.ordinal() + all.length - 1) % all.length];
    }

    public static MenuTheme fromId(String id) {
        if (id == null) {
            return CRIMSON;
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (MenuTheme theme : values()) {
            if (theme.id.equals(normalized)) {
                return theme;
            }
        }
        return CRIMSON;
    }

    public static MenuTheme readFromPath(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return CRIMSON;
        }
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            return fromId(raw);
        } catch (IOException e) {
            return CRIMSON;
        }
    }

    public static void writeToPath(Path path, MenuTheme theme) throws IOException {
        if (path == null || theme == null) {
            return;
        }
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(path, theme.id(), StandardCharsets.UTF_8);
    }
}
