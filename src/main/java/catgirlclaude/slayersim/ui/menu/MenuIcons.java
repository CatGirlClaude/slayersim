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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Shared item-button, custom-head, and navigation helpers for {@code ui/menu/} chest GUIs.
 */
public final class MenuIcons {

    public static final String TEX_CHOCOLATE_RABBIT = "9a815398e7da89b1bc08f646cafc8e7b813da0be0eec0cce6d3eff5207801026";
    public static final String TEX_SKYBLOCK_LEVEL = "2e2cc42015e6678f8fd49ccc01fbf787f1ba2c32bcf559a015332fc5db50";
    public static final String TEX_BAGS = "961a918c0c49ba8d053e522cb91abc74689367b4d8aa06bfc1ba9154730985ff";
    public static final String TEX_PERSONAL_BANK = "e36e94f6c34a35465fce4a90f2e25976389eb9709a12273574ff70fd4daa6852";
    public static final String TEX_GLOBE = "438cf3f8e54afc3b3f91d20a49f324dca1486007fe545399055524c17941f4dc";
    public static final String TEX_POTION_BAG = "9f8b82427b260d0a61e6483fc3b2c35a585851e08a9a9df372548b4168cc817c";
    public static final String TEX_QUIVER = "4cb3acdc11ca747bf710e59f4c8e9b3d949fdd364c6869831ca878f0763d1787";
    public static final String TEX_FISHING_BAG = "eb8e297df6b8dffcf135dba84ec792d420ad8ecb458d144288572a84603b1631";
    public static final String TEX_SACK_OF_SACKS = "80a077e248d142772ea800864f8c578b9d36885b29daf836b64a706882b6ec10";

    // Verified NEU-REPO Mojang texture hashes
    public static final String TEX_TRICK_OR_TREAT_BAG = "140cc900e59791c8a87bcb4fc312c534384278ae9bb1486abe871430a7b333de";
    public static final String TEX_RECOMBOBULATOR = "57ccd36dc8f72adcb1f8c8e61ee82cd96ead140cf2a16a1366be9b5a8e3cc3fc";
    public static final String TEX_PET_ENDERMAN = "9f31c9b5a2bfe7443645b4e7e8ea408b04d554a9200b00afd574ce924b555ecb";
    public static final String TEX_PET_ENDER_DRAGON = "aec3ff563290b13ff3bcc36898af7eaa988b6cc18dc254147f58374afe9b21b9";
    public static final String TEX_PET_GOLDEN_DRAGON = "2e9f9b1fc014166cb46a093e5349b2bf6edd201b680d62e48dbf3af9b0459116";
    public static final String TEX_PET_BLAZE = "b78ef2e4cf2c41a2d14bfde9caff10219f5b1bf5b35a49eb51c6467882cb5f0";
    public static final String TEX_PET_SUBZERO_WISP = "7a0eb37e58c942eca4d33ab44e26eb1910c783788510b0a53b6f4d18881e237e";
    public static final String TEX_PET_BLACK_CAT = "8282b5a9bbe2cd3223724023cd4f6ad413f5bb9e0edef81700b8afc3072d04a5";

    private static final int PROGRESS_BAR_DASHES = 20;

    private MenuIcons() {
    }

    public static ItemStack button(Item item, String title, ChatFormatting titleColor, List<Component> lore) {
        return button(item, plain(title, titleColor), lore, false);
    }

    public static ItemStack button(Item item, Component customName, List<Component> lore) {
        return button(item, customName, lore, false);
    }

    public static ItemStack button(Item item, Component customName, List<Component> lore, boolean glint) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, customName);
        if (lore != null && !lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.UNBREAKABLE, true));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        return stack;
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
        String number = Math.abs(value - Math.rint(value)) < 1e-6
                ? String.format(Locale.ROOT, "%,.0f", value)
                : String.format(Locale.ROOT, "%,.1f", value);
        return number + suffix;
    }

    public static Component statLine(Stat stat, double value) {
        return line(
                text(" " + stat.getIcon() + " " + stat.getDisplayName() + " ", stat.getColor()),
                text(formatStatValue(stat, value), ChatFormatting.WHITE)
        );
    }

    public static Component statBonusLine(Stat stat, double value) {
        return line(
                text("+" + formatStatValue(stat, value) + " " + stat.getIcon() + " " + stat.getDisplayName(), stat.getColor())
        );
    }

    public static Component progressBar(double percent, Component trailing) {
        double clamped = Math.clamp(percent, 0.0, 100.0);
        int filled = (int) Math.round((clamped / 100.0) * PROGRESS_BAR_DASHES);
        int empty = PROGRESS_BAR_DASHES - filled;
        MutableComponent bar = line(
                text("-".repeat(filled), ChatFormatting.DARK_GREEN),
                text("-".repeat(empty), ChatFormatting.WHITE)
        );
        if (trailing != null) {
            bar.append(text(" ", ChatFormatting.GRAY)).append(trailing);
        }
        return bar;
    }

    public static ChatFormatting skyblockLevelColor(int level) {
        if (level < 40) return ChatFormatting.GRAY;
        if (level < 80) return ChatFormatting.WHITE;
        if (level < 120) return ChatFormatting.GREEN;
        if (level < 160) return ChatFormatting.DARK_GREEN;
        if (level < 200) return ChatFormatting.AQUA;
        if (level < 240) return ChatFormatting.DARK_AQUA;
        if (level < 280) return ChatFormatting.BLUE;
        if (level < 320) return ChatFormatting.LIGHT_PURPLE;
        if (level < 360) return ChatFormatting.DARK_PURPLE;
        if (level < 400) return ChatFormatting.GOLD;
        if (level < 440) return ChatFormatting.RED;
        if (level < 480) return ChatFormatting.DARK_RED;
        return ChatFormatting.DARK_GRAY;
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
        ), (player, slot, action) -> player.closeContainer());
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
        ), (player, slot, action) -> backAction.accept(player));
        gui.setSlot(bottomRow, 4, button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of()
        ), (player, slot, action) -> player.closeContainer());
    }
}
