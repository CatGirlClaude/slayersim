package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.stats.Stat;
import catgirlclaude.slayersim.ui.ServerGui;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Shared item-button, custom-head, and navigation helpers for {@code ui/menu/} chest GUIs.
 */
public final class MenuIcons {

    public static final String TEX_CHOCOLATE_RABBIT = "9a815398e7da89b1bc08f646cafc8e7b813da0be0eec0cce6d3eff5207801026";
    public static final String TEX_SKYBLOCK_LEVEL = "3255327dd8e90afad681a19231665bea2bd06065a09d77ac1408837f9e0b242";
    public static final String TEX_BAGS = "1a11a7f11bcd5784903c5201d08261c4df8379109d6e611c1cd3ededf031afed";
    public static final String TEX_PERSONAL_BANK = "e36e94f6c34a35465fce4a90f2e25976389eb9709a12273574ff70fd4daa6852";
    public static final String TEX_FAST_TRAVEL = "35f4b40cef9e017cd4112d26b62557f8c1d5b189da2e99534222bc8cec7d9196";
    public static final String TEX_GLOBE = TEX_FAST_TRAVEL;
    public static final String TEX_POTION_BAG = "2fc626b3a12d099c44da04b5f15c95f2e360e0789bccecf842ef09c72b93d842";
    public static final String TEX_QUIVER = "44e1843df8f91a7033e4c810f10b003e07ade5100079ac44df74a4e46a489447";
    public static final String TEX_FISHING_BAG = "eb8e297df6b8dffcf135dba84ec792d420ad8ecb458d144288572a84603b1631";
    public static final String TEX_SACK_OF_SACKS = "80a077e248d142772ea800864f8c578b9d36885b29daf836b64a706882b6ec10";

    // Verified reference/guis/ & NEU-REPO Mojang texture hashes
    public static final String TEX_TRICK_OR_TREAT_BAG = "140cc900e59791c8a87bcb4fc312c534384278ae9bb1486abe871430a7b333de";
    public static final String TEX_RECOMBOBULATOR = "57ccd36dc8f72adcb1f8c8e61ee82cd96ead140cf2a16a1366be9b5a8e3cc3fc";
    public static final String TEX_DUNGEONEERING = "9b56895b9659896ad647f58599238af532d46db9c1b0389b8bbeb70999dab33d";
    public static final String TEX_CATACOMBS = "17b8ef7e8e0af19399cc32485f2ee47b2bb4d5802c71b3021f4d5d6b5f3afe03";
    public static final String TEX_SLAYER_ICON = "738c687dd8887c509d55865ebb62ab6087ef743e9425cd5dc6b4c7b93b747ff2";
    public static final String TEX_AUTOPET = "c316a8b96cb9aeea5140dd936c6ebb964efcbfd71ae217d9f70888efb14e7c0";
    public static final String TEX_LEARN_POWER = "71e1f6162db42245639609f728a4e134ed7bd7de3c15a7792d219a6e2a9db";
    public static final String TEX_CRIT_DAMAGE = "d44c1edf86db0023de6aa81e9bb65aec6003641db917add654d8ac6decddb370";
    public static final String TEX_CRIT_CHANCE = "30a5bc72f376faf865f3e017d93303384ebfbded4cdf2a6491a2617fbe31f625";
    public static final String TEX_TUNING_T1 = "23cee6681755ce2612bd7a0b25a4ae6a93bd299763263373a69d8528f6ce124d";
    public static final String TEX_TUNING_T2 = "42d9b28bb735825d1e0a5d439e0b8247b3455476806660a1b38bc834a208eab";
    public static final String TEX_TUNING_T3 = "afada40fa45322e4b52a20094a692b6013ecd5999328b2c86d7b06bfeeb65506";
    public static final String TEX_TUNING_T4 = "f79f9b3d83b26ccf233b6e3c14d69f6b1b74e8bd4d1db49ddc29898d15787ac";
    public static final String TEX_LOCKED_SLOT = "e9deec3ce870eb98a80937ea97134c0e337cd545d51c4eb80929ef4bba5438fe";
    public static final String TEX_HOTF = "5ef539b165125cfa46b06ffb9659e7cf89084bbd3ede1b314edc8f443343d61c";
    public static final String TEX_HOTM = "86f06eaa3004aeed09b3d5b45d976de584e691c0e9cade133635de93d23b9edb";
    public static final String TEX_PERSONAL_SETTINGS = "ff07ce87dc711f5ebbf047765d76d79e93f716adf8aed69ff3e3876158b7552b";
    public static final String TEX_HUB = "d7cc6687423d0570d556ac53e0676cb563bbdd9717cd8269bdebed6f6d4e7bf8";
    public static final String TEX_THE_END = "1cab25554cc4fb74518073f0a96c59905c014e5cf638420e46f3ec47f1cfae68";
    public static final String TEX_CRIMSON_ISLE = "64457b2d7acf522d1912f0d6c6139440ba9d333a6bf61a2e9440e7fb3788939e";
    public static final String TEX_DRAGONS_NEST = "ecf1b3540fd2f603ccf42677c8e8cae7cffb0e1ae23c61c522298ec44d312dcc";
    public static final String TEX_VOID_SEPULTURE = "eb07594e2df273921a77c101d0bfdfa1115abed5b9b2029eb496ceba9bdbb4b3";
    public static final String TEX_PET_ENDERMAN = "8fff41e1afc597b14f77b8e44e2a134dabe161a1526ade80e6290f2df331dc11";
    public static final String TEX_PET_ENDER_DRAGON = "aec3ff563290b13ff3bcc36898af7eaa988b6cc18dc254147f58374afe9b21b9";
    public static final String TEX_PET_GOLDEN_DRAGON = "2e9f9b1fc014166cb46a093e5349b2bf6edd201b680d62e48dbf3af9b0459116";
    public static final String TEX_PET_GOLDEN_DRAGON_EGG = "113bdf2d2b00605606826df76e211ea288aa050edc9d71cb09986c488ca0411c";
    public static final String TEX_PET_BLAZE = "b78ef2e4cf2c41a2d14bfde9caff10219f5b1bf5b35a49eb51c6467882cb5f0";
    public static final String TEX_PET_SUBZERO_WISP = "7a0eb37e58c942eca4d33ab44e26eb1910c783788510b0a53b6f4d18881e237e";
    public static final String TEX_PET_BLACK_CAT = "8282b5a9bbe2cd3223724023cd4f6ad413f5bb9e0edef81700b8afc3072d04a5";
    public static final String TEX_PET_PHOENIX = "66b1b59bc890c9c97527787dde20600c8b86f6b9912d51a6bfcdb0e4c2aa3c97";
    public static final String TEX_PET_BAL = "c469ba2047122e0a2de3c7437ad3dd5d31f1ac2d27abde9f8841e1d92a8c5b75";
    public static final String TEX_PET_SCATHA = "df03ad96092f3f789902436709cdf69de6b727c121b3c2daef9ffa1ccaed186c";
    public static final String TEX_PET_GLACITE_GOLEM = "af132a6593876d3c377d503fd66eca3fb938743251f7b16a9870c60b7388c8a3";
    public static final String TEX_PET_PARROT = "5df4b3401a4d06ad66ac8b5c4d189618ae617f9c143071c8ac39a563cf4e4208";
    public static final String TEX_GOD_POTION = "60226d4c1d30fbebecae939da900603e4cd0fed8592a1bb3e11f9ac92391a45a";
    public static final String TEX_CRAFTED_MINIONS = "ebcc099f3a00ece0e5c4b31d31c828e52b06348d0a4eac11f3fcbef3c05cb407";
    public static final String TEX_GREEN_PLUS = "3edd20be93520949e6ce789dc4f43efaeb28c717ee6bfcbbe02780142f716";
    public static final String TEX_NEXT_PAGE = "77876f8f485b65b61d400fa54e062793fff0e90178bb48147adf63a45770a0c4";
    public static final String TEX_PREV_PAGE = "cf6d54863f7abeb6bdf88aec2ea48e9edaf800d9d6590934d631f57d18ec39c4";
    public static final String TEX_THE_HEX = "3b11fb90db7f57beb435954013b1c7ef776c6bd96cbf3308aa8ebac29591ebbd";
    public static final String TEX_BAZAAR = "c232e3820897429157619b0ee099fec0628f602fff12b695de54aef11d923ad7";
    public static final String TEX_STAT_PRISTINE = "d886e0f41185b18a3afd89488d2ee4caa0735009247cccf039ced6aed752ff1a";
    public static final String TEX_STAT_MINING_FORTUNE = "b73579575ca88b3a8afe1ed18907b3125fe0987b02a88ef0e8a01087c3d024c4";
    public static final String TEX_STAT_FARMING_FORTUNE = "220ee7741ff1b958dbb9fa7cddad9c3cce93373f470f9b834da02da67c8202a4";
    public static final String TEX_STAT_FORAGING_FORTUNE = "4e44e2a8dff90f5b005e76e6f5db7c12ae59cbbc56d8bc8050f3e3dbf0c3b734";
    public static final String TEX_STAT_TROPHY_CHANCE = "afe7bfb403d9c8c0cdc539c147035869a23e8810a0f3c74a767140180abd00a7";
    public static final String TEX_STAT_PET_GROWTH = "bc78314255d8864a753fe95622564046f0dee2a82c6e4e2e7f452fcb95af318c";
    public static final String TEX_STAT_CHARM_CHANCE = "4930e160b83405c3b3b581b0dabf8950d6537f3176aa0a3d8908a27aae1f7feb";
    public static final String TEX_ARROW_DARK_GREEN = "da04028949e14247067d1c374d2a0f7b135a3debffb21f515d6853db3cd486ec";
    public static final String TEX_ARROW_GOLD = "39f25181bf8b9198dc191eae836ab6d119d2af5545f7f58fcee15b50b31208c4";
    public static final String TEX_ARROW_BLUE = "add45dceae3989edff0f93c22da51884370ddf6096aa708a054c0515d62bf675";
    public static final String TEX_ARROW_GREEN = "8cd690ae9d4f09745fb9a55579df72b7a0aebc9653aa42ed490c6d036580f4ca";
    public static final String TEX_ARROW_AQUA = "9b02d8d0645d2f6e0caa8c3fa4facde0ecf8d5c4c92511be69577a12ad9ebe88";
    public static final String TEX_ARROW_RED = "e44736f86be74deae5886a323df59d995aa39bea76c17b45baf832f4448c021c";
    public static final String TEX_ARROW_YELLOW = "17fa3bae5d8a844594c98ff87791a7c0d1b9e1370c21b6b04354e3ecf5b6a3a5";
    public static final String TEX_ARROW_WHITE = "33f4b333f1c6ff8d9a13747dfc5a047c77c079ab6480f9ef64d5c85ec740fce4";

    private static final int PROGRESS_BAR_SPACES = 25;

    private MenuIcons() {
    }

    public static ItemStack button(Item item, String title, ChatFormatting titleColor, List<Component> lore) {
        return button(item, plain(title, titleColor), lore, false);
    }

    public static ItemStack button(Item item, Component customName, List<Component> lore) {
        return button(item, customName, lore, false);
    }

    public static ItemStack button(Item item, Component customName, List<Component> lore, boolean glint) {
        return button(item, 1, customName, lore, glint);
    }

    public static ItemStack button(Item item, int count, Component customName, List<Component> lore, boolean glint) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, customName);
        if (lore != null && !lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.POTION_CONTENTS, true)
                .withHidden(DataComponents.UNBREAKABLE, true));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        int clamped = Math.clamp(count, 1, 99);
        if (clamped > 64) {
            stack.set(DataComponents.MAX_STACK_SIZE, 99);
        }
        stack.setCount(clamped);
        return stack;
    }

    public static ItemStack coloredPotion(int rgbColor, Component customName, List<Component> lore, boolean glint) {
        ItemStack stack = button(Items.POTION, 1, customName, lore, glint);
        stack.set(DataComponents.POTION_CONTENTS,
                new PotionContents(Optional.empty(), Optional.of(rgbColor), List.of(), Optional.empty()));
        return stack;
    }

    public static ItemStack enchantGlint(ItemStack stack) {
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    public static ItemStack withItemModel(ItemStack stack, Identifier modelId) {
        if (stack != null && !stack.isEmpty() && modelId != null) {
            stack.set(DataComponents.ITEM_MODEL, modelId);
        }
        return stack;
    }

    public static ItemStack withItemModel(ItemStack stack, String modelId) {
        if (modelId == null || modelId.isBlank()) {
            return stack;
        }
        return withItemModel(stack, Identifier.parse(modelId));
    }

    public static ItemStack playerHead(ServerPlayer player, String title, ChatFormatting titleColor, List<Component> lore) {
        ItemStack stack = button(Items.PLAYER_HEAD, title, titleColor, lore);
        stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        return stack;
    }

    public static ItemStack texturedHead(String textureHash, String title, ChatFormatting titleColor, List<Component> lore) {
        return texturedHead(textureHash, 1, plain(title, titleColor), lore, false);
    }

    public static ItemStack texturedHead(String textureHash, Component customName, List<Component> lore, boolean glint) {
        return texturedHead(textureHash, 1, customName, lore, glint);
    }

    public static ItemStack texturedHead(String textureHash, int count, String title, ChatFormatting titleColor, List<Component> lore) {
        return texturedHead(textureHash, count, plain(title, titleColor), lore, false);
    }

    public static ItemStack texturedHead(String textureHash, int count, Component customName, List<Component> lore, boolean glint) {
        ItemStack stack = button(Items.PLAYER_HEAD, customName, lore, glint);
        stack.set(DataComponents.PROFILE, buildTexturedProfile(textureHash));

        int clamped = Math.clamp(count, 1, 99);
        if (clamped > 64) {
            stack.set(DataComponents.MAX_STACK_SIZE, 99);
        }
        stack.setCount(clamped);
        return stack;
    }

    public static ResolvableProfile buildTexturedProfile(String textureHash) {
        ImmutableMultimap.Builder<String, Property> builder = ImmutableMultimap.builder();
        builder.put("textures", new Property("textures", encodeSkinTextureBase64(textureHash)));
        UUID uuid = UUID.nameUUIDFromBytes(("slayersim:head:" + textureHash).getBytes(StandardCharsets.UTF_8));
        GameProfile profile = new GameProfile(uuid, "", new PropertyMap(builder.build()));
        return ResolvableProfile.createResolved(profile);
    }

    public static String encodeSkinTextureBase64(String textureHash) {
        Objects.requireNonNull(textureHash, "textureHash");
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + textureHash + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    public static Component plain(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }

    public static MutableComponent text(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color));
    }

    public static Component bold(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color).withBold(true));
    }

    public static MutableComponent line(Component... parts) {
        MutableComponent combined = Component.empty().setStyle(Style.EMPTY.withItalic(false));
        for (Component part : parts) {
            combined.append(part);
        }
        return combined;
    }

    public static Component kv(String label, String value, ChatFormatting valueColor) {
        return line(text(label + ": ", ChatFormatting.GRAY), text(value, valueColor));
    }

    public static String formatStatValue(Stat stat, double value) {
        String suffix = stat.isPercentage() ? "%" : "";
        return formatStatNumber(value) + suffix;
    }

    public static String formatStatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-6) {
            return String.format(Locale.ROOT, "%,.0f", value);
        }
        double rounded1 = Math.rint(value * 10.0) / 10.0;
        if (Math.abs(value - rounded1) < 1e-6) {
            return String.format(Locale.ROOT, "%,.1f", rounded1);
        }
        String formatted = String.format(Locale.ROOT, "%,.2f", value);
        if (formatted.endsWith("0")) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        if (formatted.endsWith(".0")) {
            formatted = formatted.substring(0, formatted.length() - 2);
        }
        return formatted;
    }

    public static String formatCompactNumber(double value) {
        double abs = Math.abs(value);
        if (abs >= 1_000_000_000.0) {
            return formatCompactUnit(value / 1_000_000_000.0, "B");
        }
        if (abs >= 1_000_000.0) {
            return formatCompactUnit(value / 1_000_000.0, "M");
        }
        if (abs >= 1_000.0) {
            return formatCompactUnit(value / 1_000.0, "k");
        }
        return formatStatNumber(value);
    }

    private static String formatCompactUnit(double scaled, String suffix) {
        double rounded1 = Math.rint(scaled * 10.0) / 10.0;
        if (Math.abs(rounded1 - Math.rint(rounded1)) < 1e-6) {
            return String.format(Locale.ROOT, "%,.0f%s", rounded1, suffix);
        }
        return String.format(Locale.ROOT, "%,.1f%s", rounded1, suffix);
    }

    public static Component statLine(Stat stat, double value) {
        return line(
                text(" " + stat.getIcon() + " " + stat.getDisplayName() + " ", stat.getColor()),
                text(formatStatValue(stat, value), ChatFormatting.WHITE)
        );
    }

    public static Component statBonusLine(Stat stat, double value) {
        String sign = value >= 0.0 ? "+" : "";
        return line(
                text(sign + formatStatNumber(value) + stat.getIcon() + " " + stat.getDisplayName(), stat.getColor())
        );
    }

    public static Component progressBar(double percent, Component trailing) {
        return skyblockBar(percent, PROGRESS_BAR_SPACES, ChatFormatting.DARK_GREEN, ChatFormatting.WHITE, trailing);
    }

    public static Component skyblockBar(
            double percent,
            int totalSpaces,
            ChatFormatting filledColor,
            ChatFormatting emptyColor,
            Component trailing
    ) {
        double clamped = Math.clamp(percent, 0.0, 100.0);
        int filled = (int) Math.round((clamped / 100.0) * totalSpaces);
        int empty = Math.max(0, totalSpaces - filled);
        MutableComponent bar = Component.empty().setStyle(Style.EMPTY.withItalic(false));
        if (filled > 0) {
            bar.append(Component.literal(" ".repeat(filled))
                    .setStyle(Style.EMPTY.withItalic(false).withBold(true).withStrikethrough(true).withColor(filledColor)));
        }
        if (empty > 0) {
            bar.append(Component.literal(" ".repeat(empty))
                    .setStyle(Style.EMPTY.withItalic(false).withBold(true).withStrikethrough(true).withColor(emptyColor)));
        }
        if (trailing != null) {
            bar.append(text(" ", ChatFormatting.GRAY)).append(trailing);
        }
        return bar;
    }

    public static ItemStack closeButton() {
        return button(Items.BARRIER, "Close", ChatFormatting.RED, List.of());
    }

    public static ItemStack backButton(String destination) {
        return button(Items.ARROW, "Go Back", ChatFormatting.GREEN,
                List.of(plain("To " + destination, ChatFormatting.GRAY)));
    }

    public static ChatFormatting skyblockLevelColor(int level) {
        if (level < 40) return ChatFormatting.GRAY;
        if (level < 80) return ChatFormatting.WHITE;
        if (level < 120) return ChatFormatting.YELLOW;
        if (level < 160) return ChatFormatting.GREEN;
        if (level < 200) return ChatFormatting.DARK_GREEN;
        if (level < 240) return ChatFormatting.AQUA;
        if (level < 280) return ChatFormatting.DARK_AQUA;
        if (level < 320) return ChatFormatting.BLUE;
        if (level < 360) return ChatFormatting.LIGHT_PURPLE;
        if (level < 400) return ChatFormatting.DARK_PURPLE;
        if (level < 440) return ChatFormatting.GOLD;
        if (level < 480) return ChatFormatting.RED;
        return ChatFormatting.DARK_RED;
    }

    public static void playClickSound(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4f, 1.0f);
    }

    public static void playErrorSound(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5f, 0.8f);
    }

    public static void addNavigationRow(ServerGui gui, int bottomRow, boolean includeBackButton) {
        if (includeBackButton) {
            addNavigationRow(gui, bottomRow, "SkyBlock Menu", SkyblockMenuGui::open);
            return;
        }
        gui.setSlot(bottomRow, 4, button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of()
        ), (player, slot, action) -> {
            playClickSound(player);
            player.closeContainer();
        });
    }

    public static void addNavigationRow(
            ServerGui gui,
            int bottomRow,
            String backTargetLabel,
            Consumer<ServerPlayer> backAction
    ) {
        gui.setSlot(bottomRow, 3, button(
                Items.ARROW,
                "Go Back",
                ChatFormatting.GREEN,
                List.of(plain("To " + backTargetLabel, ChatFormatting.GRAY))
        ), (player, slot, action) -> {
            playClickSound(player);
            backAction.accept(player);
        });
        gui.setSlot(bottomRow, 4, button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of()
        ), (player, slot, action) -> {
            playClickSound(player);
            player.closeContainer();
        });
    }
}
