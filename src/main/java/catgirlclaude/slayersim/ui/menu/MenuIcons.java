package catgirlclaude.slayersim.ui.menu;

import catgirlclaude.slayersim.ui.ServerGui;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
import java.util.Objects;
import java.util.UUID;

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

    private MenuIcons() {
    }

    public static ItemStack button(Item item, String title, ChatFormatting titleColor, List<Component> lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, plain(title, titleColor));
        if (lore != null && !lore.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        stack.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
                .withHidden(DataComponents.DYED_COLOR, true)
                .withHidden(DataComponents.UNBREAKABLE, true));
        return stack;
    }

    public static ItemStack playerHead(ServerPlayer player, String title, ChatFormatting titleColor, List<Component> lore) {
        ItemStack stack = button(Items.PLAYER_HEAD, title, titleColor, lore);
        stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        return stack;
    }

    public static ItemStack texturedHead(String textureHash, String title, ChatFormatting titleColor, List<Component> lore) {
        return texturedHead(textureHash, 1, title, titleColor, lore);
    }

    public static ItemStack texturedHead(String textureHash, int count, String title, ChatFormatting titleColor, List<Component> lore) {
        ItemStack stack = button(Items.PLAYER_HEAD, title, titleColor, lore);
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

    public static Component bold(String text, ChatFormatting color) {
        return Component.literal(text).setStyle(Style.EMPTY.withItalic(false).withColor(color).withBold(true));
    }

    public static void addNavigationRow(ServerGui gui, int bottomRow, boolean includeBackButton) {
        if (includeBackButton) {
            gui.setSlot(bottomRow, 3, button(
                    Items.ARROW,
                    "Go Back",
                    ChatFormatting.GREEN,
                    List.of(plain("To SkyBlock Menu", ChatFormatting.GRAY))
            ), (player, slot, action) -> SkyblockMenuGui.open(player));
        }
        gui.setSlot(bottomRow, 4, button(
                Items.BARRIER,
                "Close",
                ChatFormatting.RED,
                List.of(plain("Close this menu", ChatFormatting.GRAY))
        ), (player, slot, action) -> player.closeContainer());
    }
}
