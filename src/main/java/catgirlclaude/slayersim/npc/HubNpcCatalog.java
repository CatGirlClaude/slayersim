package catgirlclaude.slayersim.npc;

import catgirlclaude.slayersim.Slayersim;
import catgirlclaude.slayersim.ui.menu.AccessoryBagGui;
import catgirlclaude.slayersim.ui.menu.CentauriGui;
import catgirlclaude.slayersim.ui.menu.HexGui;
import catgirlclaude.slayersim.ui.menu.JaxShopGui;
import catgirlclaude.slayersim.ui.menu.KatGui;
import catgirlclaude.slayersim.ui.menu.MaddoxGui;
import catgirlclaude.slayersim.world.IslandId;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelType;

import java.util.function.Consumer;

/**
 * Static catalog of Hub {@link SkyblockNpc} definitions (core interactive NPCs + captured Hub NPCs).
 */
final class HubNpcCatalog {

    private HubNpcCatalog() {
    }

    static void registerAll(Consumer<SkyblockNpc> registrar) {
        // Core interactive SlayerSim NPCs
        registrar.accept(new SkyblockNpc(
                "centauri", null, "Centauri", ChatFormatting.LIGHT_PURPLE, true,
                NpcManager.SKIN_CENTAURI, PlayerModelType.WIDE,
                IslandId.HUB, -3.5, 77.0, -4.5, -35.0f, CentauriGui::open));
        registrar.accept(new SkyblockNpc(
                "hex", null, "The Hex", ChatFormatting.DARK_PURPLE, true,
                NpcManager.SKIN_HEX, PlayerModelType.WIDE,
                IslandId.HUB, 3.5, 77.0, -4.5, 35.0f, HexGui::openEmpty));
        registrar.accept(new SkyblockNpc(
                "maxwell", profession("Thaumaturgist", ChatFormatting.GOLD), "Maxwell", ChatFormatting.WHITE, true,
                NpcManager.SKIN_MAXWELL, PlayerModelType.SLIM,
                IslandId.HUB, -66.5, 70.0, -66.5, -88.6f, AccessoryBagGui::open));
        registrar.accept(new SkyblockNpc(
                "maddox", null, "Maddox the Slayer", ChatFormatting.DARK_PURPLE, true,
                NpcManager.SKIN_MADDOX, PlayerModelType.WIDE,
                IslandId.HUB, -83.5, 68.0, -129.5, -135.0f, MaddoxGui::open));
        registrar.accept(new SkyblockNpc(
                "jax", null, "Jax", ChatFormatting.WHITE, true,
                NpcManager.SKIN_JAX, PlayerModelType.WIDE,
                IslandId.HUB, -40.5, 69.0, -92.5, 33.8f, JaxShopGui::open));
        registrar.accept(new SkyblockNpc(
                "kat", null, "Kat", ChatFormatting.AQUA, true,
                Slayersim.id("entity/npc/kat"), PlayerModelType.WIDE,
                IslandId.HUB, 10.5, 72.0, -53.5, 45.0f, KatGui::onInteractNpc));

        // Captured Hub NPCs (71 placeholders)
        registerPlaceholder(registrar, "amelia", "Amelia", ChatFormatting.WHITE, "amelia", PlayerModelType.SLIM, -15.5, 74.0, -68.5, -90.0f);
        registerPlaceholder(registrar, "angler_angus", profession("⚑ BAIT GUIDE", ChatFormatting.GREEN, ChatFormatting.BOLD), "Angler Angus", ChatFormatting.LIGHT_PURPLE, true, "angler_angus", PlayerModelType.WIDE, 125.5, 70.0, -67.5, -180.0f);
        registerPlaceholder(registrar, "anita", "Anita", ChatFormatting.WHITE, "anita", PlayerModelType.WIDE, 53.5, 73.0, -128.5, 45.0f);
        registerPlaceholder(registrar, "apprentice", "Apprentice", ChatFormatting.GOLD, "villager", PlayerModelType.WIDE, -152.5, 63.0, -33.5, -90.0f);
        registerPlaceholder(registrar, "arthur", "Arthur", ChatFormatting.WHITE, "arthur", PlayerModelType.WIDE, 53.5, 72.0, -111.5, 54.8f);
        registerPlaceholder(registrar, "auction_agent_north", "Auction Agent", ChatFormatting.GOLD, "auction_agent_north", PlayerModelType.WIDE, -33.5, 73.0, -17.5, 0.0f);
        registerPlaceholder(registrar, "auction_agent_south", "Auction Agent", ChatFormatting.GOLD, "auction_agent_south", PlayerModelType.WIDE, -33.5, 73.0, -7.5, -180.0f);
        registerPlaceholder(registrar, "auction_master", "Auction Master", ChatFormatting.GOLD, "auction_master", PlayerModelType.WIDE, -39.5, 73.0, -12.5, -90.0f);
        registerPlaceholder(registrar, "banker", "Banker", ChatFormatting.WHITE, "banker", PlayerModelType.WIDE, -29.5, 72.0, -38.0, -90.0f);
        registerPlaceholder(registrar, "bartender", "Bartender", ChatFormatting.WHITE, "bartender", PlayerModelType.WIDE, -83.5, 74.0, -135.5, 0.0f);
        registerPlaceholder(registrar, "bazaar", "Bazaar", ChatFormatting.GOLD, "bazaar", PlayerModelType.WIDE, -33.5, 73.0, -22.5, -180.0f);
        registerPlaceholder(registrar, "bazaar_agent", "Bazaar Agent", ChatFormatting.GOLD, "bazaar_agent", PlayerModelType.WIDE, -35.5, 73.0, -31.5, 0.0f);
        registerPlaceholder(registrar, "bea", "Bea", ChatFormatting.WHITE, "bea", PlayerModelType.WIDE, 11.5, 72.0, -58.5, -90.0f);
        registerPlaceholder(registrar, "biblio", profession("⚑ GUIDES", ChatFormatting.GREEN, ChatFormatting.BOLD), "Biblio", ChatFormatting.WHITE, true, "biblio", PlayerModelType.WIDE, 8.5, 79.0, 10.5, 74.5f);
        //registerPlaceholder(registrar, "bingo", "Bingo", ChatFormatting.GOLD, "bingo", PlayerModelType.WIDE, 3.5, 78.0, 4.5, 129.4f);
        registerPlaceholder(registrar, "builder", "Builder", ChatFormatting.WHITE, "builder", PlayerModelType.WIDE, -8.5, 71.0, -61.5, 45.0f);
        registerPlaceholder(registrar, "carpenter", "Carpenter", ChatFormatting.WHITE, "carpenter", PlayerModelType.WIDE, -137.5, 74.0, -41.5, -11.2f);
        registerPlaceholder(registrar, "christopher", "Christopher", ChatFormatting.WHITE, "christopher", PlayerModelType.WIDE, -14.5, 75.0, -75.5, 0.0f);
        registerPlaceholder(registrar, "clerk_seraphine", "Clerk Seraphine", ChatFormatting.WHITE, "clerk_seraphine", PlayerModelType.WIDE, -1.5, 79.0, 10.5, -165.9f);
        registerPlaceholder(registrar, "combat_merchant", "Combat Merchant", ChatFormatting.WHITE, "combat_merchant", PlayerModelType.WIDE, -49.5, 69.0, -66.5, -180.0f);
        registerPlaceholder(registrar, "damia", "Damia", ChatFormatting.WHITE, "damia", PlayerModelType.SLIM, -16.5, 55.0, -10.5, 90.0f);
        registerPlaceholder(registrar, "elizabeth", "Elizabeth", ChatFormatting.WHITE, "elizabeth", PlayerModelType.WIDE, -6.25, 79.0, 19.25, -135.0f);
        registerPlaceholder(registrar, "enchantment_nerd", profession("⚑ ENCHANTMENT GUIDE", ChatFormatting.GREEN, ChatFormatting.BOLD), "Enchantment Nerd", ChatFormatting.GOLD, true, "enchantment_nerd", PlayerModelType.WIDE, -73.5, 71.0, -80.5, -90.0f);
        registerPlaceholder(registrar, "fann", "Fann", ChatFormatting.WHITE, "fann", PlayerModelType.SLIM, 9.5, 73.0, -62.5, -90.0f);
        registerPlaceholder(registrar, "farm_merchant", "Farm Merchant", ChatFormatting.WHITE, "farm_merchant", PlayerModelType.WIDE, 63.5, 72.0, -113.5, 45.0f);
        registerPlaceholder(registrar, "farmer_rigby", "Farmer Rigby", ChatFormatting.WHITE, "farmer_rigby", PlayerModelType.WIDE, 61.5, 72.0, -147.5, -35.2f);
        registerPlaceholder(registrar, "fear_mongerer", "Fear Mongerer", ChatFormatting.WHITE, "fear_mongerer", PlayerModelType.WIDE, -33.5, 69.0, 7.5, -90.0f);
        registerPlaceholder(registrar, "feast_chef_ted", "Feast Chef Ted", ChatFormatting.WHITE, "feast_chef_ted", PlayerModelType.WIDE, 84.5, 72.0, -78.5, 90.0f);
        registerPlaceholder(registrar, "fisherman_gerald", "Fisherman Gerald", ChatFormatting.BLUE, "fisherman_gerald", PlayerModelType.WIDE, 118.5, 71.0, -32.5, 144.8f);
        registerPlaceholder(registrar, "fisherwoman_enid", "Fisherwoman Enid", ChatFormatting.WHITE, "fisherwoman_enid", PlayerModelType.SLIM, 41.5, 70.0, -22.25, 0.0f);
        registerPlaceholder(registrar, "fishing_merchant", "Fishing Merchant", ChatFormatting.AQUA, "fishing_merchant", PlayerModelType.WIDE, 112.5, 71.0, -44.5, 0.0f);
        registerPlaceholder(registrar, "gavin", profession("⚑ SEA CREATURE GUIDE", ChatFormatting.GREEN, ChatFormatting.BOLD), "Gavin", ChatFormatting.WHITE, true, "gavin", PlayerModelType.WIDE, 147.5, 69.9, -59.5, -90.0f);
        registerPlaceholder(registrar, "george", "George", ChatFormatting.WHITE, "george", PlayerModelType.WIDE, 21.5, 74.0, -59.5, 135.0f);
        registerPlaceholder(registrar, "grumblefoot", "Grumblefoot", ChatFormatting.WHITE, "grumblefoot", PlayerModelType.SLIM, 44.0, 112.4, 99.59, 149.1f);
        registerPlaceholder(registrar, "guy", "Guy", ChatFormatting.WHITE, "guy", PlayerModelType.WIDE, 68.75, 75.9, 14.44, -90.0f);
        registerPlaceholder(registrar, "gwynnie", "Gwynnie", ChatFormatting.AQUA, "gwynnie", PlayerModelType.SLIM, 116.5, 71.0, -25.5, 135.0f);
        registerPlaceholder(registrar, "hub_selector", "Hub Selector", ChatFormatting.WHITE, "hub_selector", PlayerModelType.WIDE, -5.5, 69.0, -22.5, -35.2f);
        registerPlaceholder(registrar, "jacob", "Jacob", ChatFormatting.WHITE, "jacob", PlayerModelType.WIDE, 46.5, 73.0, -128.5, -35.2f);
        registerPlaceholder(registrar, "jacobus", "Jacobus", ChatFormatting.WHITE, "jacobus", PlayerModelType.WIDE, -49.5, 70.0, -60.5, 90.0f);
        registerPlaceholder(registrar, "librarian", "Librarian", ChatFormatting.WHITE, "villager", PlayerModelType.WIDE, -68.5, 70.0, -79.5, -56.2f);
        registerPlaceholder(registrar, "liz", "Liz", ChatFormatting.WHITE, "liz", PlayerModelType.SLIM, -35.5, 70.0, -77.5, -180.0f);
        registerPlaceholder(registrar, "lumber_jack", "Lumber Jack", ChatFormatting.DARK_GREEN, "lumber_jack", PlayerModelType.WIDE, -123.5, 73.0, -29.5, -90.0f);
        registerPlaceholder(registrar, "lumber_merchant", "Lumber Merchant", ChatFormatting.DARK_GREEN, "lumber_merchant", PlayerModelType.WIDE, -125.0, 73.0, -42.5, 0.0f);
        registerPlaceholder(registrar, "mad_redstone_engineer", "Mad Redstone Engineer", ChatFormatting.WHITE, "mad_redstone_engineer", PlayerModelType.WIDE, -8.5, 71.0, -55.5, -180.0f);
        registerPlaceholder(registrar, "malik", profession("BLACKSMITH", ChatFormatting.YELLOW, ChatFormatting.BOLD), "Malik", ChatFormatting.RED, true, "hex", PlayerModelType.WIDE, -80.5, 56.0, -119.5, -180.0f);
        registerPlaceholder(registrar, "maths_enjoyer", "Maths Enjoyer", ChatFormatting.WHITE, "villager", PlayerModelType.WIDE, -72.5, 70.0, -62.5, 0.0f);
        registerPlaceholder(registrar, "mayor_diaz", "Mayor Diaz", ChatFormatting.WHITE, "mayor_diaz", PlayerModelType.WIDE, 6.5, 79.0, 19.5, 135.0f);
        registerPlaceholder(registrar, "minister_diana", "Minister Diana", ChatFormatting.WHITE, "minister_diana", PlayerModelType.WIDE, 8.5, 79.0, 17.5, 135.0f);
        registerPlaceholder(registrar, "mort", profession("GATE KEEPER", ChatFormatting.YELLOW, ChatFormatting.BOLD), "Mort", ChatFormatting.AQUA, true, "mort", PlayerModelType.WIDE, -88.5, 55.0, -128.5, -90.0f);
        registerPlaceholder(registrar, "ophelia", profession("SHOP", ChatFormatting.YELLOW, ChatFormatting.BOLD), "Ophelia", ChatFormatting.RED, true, "ophelia", PlayerModelType.WIDE, -85.5, 55.0, -139.5, 0.0f);
        registerPlaceholder(registrar, "ozanne", "Ozanne", ChatFormatting.WHITE, "ozanne", PlayerModelType.SLIM, -54.5, 70.0, -65.5, 0.0f);
        registerPlaceholder(registrar, "pat", "Pat", ChatFormatting.WHITE, "pat", PlayerModelType.WIDE, -87.5, 73.0, -94.5, -180.0f);
        registerPlaceholder(registrar, "plumber_joe", "Plumber Joe", ChatFormatting.WHITE, "villager", PlayerModelType.WIDE, 123.5, 74.0, -38.5, -75.9f);
        registerPlaceholder(registrar, "richard", profession("STONKS AUCTION", ChatFormatting.GOLD, ChatFormatting.BOLD), "Richard", ChatFormatting.WHITE, true, "richard", PlayerModelType.WIDE, -32.5, 70.0, -80.5, 90.0f);
        registerPlaceholder(registrar, "rosetta", profession("Starter Gear", ChatFormatting.GREEN), "Rosetta", ChatFormatting.WHITE, true, "rosetta", PlayerModelType.WIDE, -53.5, 69.0, -88.5, 45.0f);
        registerPlaceholder(registrar, "salesman", "Salesman", ChatFormatting.AQUA, "salesman", PlayerModelType.WIDE, -9.5, 71.0, -15.5, 0.0f);
        registerPlaceholder(registrar, "scoop", "Scoop", ChatFormatting.WHITE, "scoop", PlayerModelType.WIDE, -53.5, 169.0, 70.5, -90.0f);
        registerPlaceholder(registrar, "seymour", "Seymour", ChatFormatting.WHITE, "seymour", PlayerModelType.WIDE, 29.0, 66.0, -40.0, -21.1f);
        registerPlaceholder(registrar, "shen_s_agent", "Shen's Agent", ChatFormatting.WHITE, "shen_s_agent", PlayerModelType.WIDE, 6.5, 53.0, -15.5, 38.0f);
        registerPlaceholder(registrar, "susan", "Susan", ChatFormatting.WHITE, "susan", PlayerModelType.SLIM, -1.5, 79.0, 25.5, -146.2f);
        registerPlaceholder(registrar, "taylor", profession("COSMETIC SHOP", ChatFormatting.GOLD, ChatFormatting.BOLD), "Taylor", ChatFormatting.AQUA, true, "taylor", PlayerModelType.WIDE, 37.5, 74.0, -39.5, 135.0f);
        registerPlaceholder(registrar, "the_handler", "The Handler", ChatFormatting.WHITE, "the_handler", PlayerModelType.WIDE, 40.5, 72.0, 1.5, 90.0f);
        registerPlaceholder(registrar, "torrhus_canyon", "Torrhus Canyon", ChatFormatting.GOLD, "torrhus_canyon", PlayerModelType.SLIM, -22.0, 71.0, -22.0, -45.0f);
        registerPlaceholder(registrar, "udium", "Udium", ChatFormatting.AQUA, "udium", PlayerModelType.SLIM, 46.5, 101.0, 100.5, 144.8f);
        registerPlaceholder(registrar, "vincent", dyeGuideProfession(), "Vincent", ChatFormatting.AQUA, true, "vincent", PlayerModelType.WIDE, 79.5, 74.0, 53.5, 0.0f);
        registerPlaceholder(registrar, "weaponsmith", "Weaponsmith", ChatFormatting.WHITE, "weaponsmith", PlayerModelType.WIDE, -50.5, 69.0, -85.5, 45.0f);
        registerPlaceholder(registrar, "wizard", "Wizard", ChatFormatting.LIGHT_PURPLE, "centauri", PlayerModelType.WIDE, 48.5, 119.0, 99.5, 129.4f);
        registerPlaceholder(registrar, "wool_weaver", "Wool Weaver", ChatFormatting.WHITE, "wool_weaver", PlayerModelType.WIDE, -17.5, 71.0, -57.5, -135.0f);
        registerPlaceholder(registrar, "zarina", "Zarina", ChatFormatting.WHITE, "zarina", PlayerModelType.WIDE, -32.5, 70.0, -75.5, 164.5f);
        registerPlaceholder(registrar, "zog", "Zog", ChatFormatting.WHITE, "zog", PlayerModelType.WIDE, 10.0, 69.0, -71.0, 90.0f);
    }

    private static Component profession(String text, ChatFormatting... styles) {
        return Component.literal(text).withStyle(styles);
    }

    private static Component dyeGuideProfession() {
        return Component.empty()
                .append(Component.literal("⚑ ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal("D").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(Component.literal("Y").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal("E ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal("GUIDE").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
    }

    private static void registerPlaceholder(
            Consumer<SkyblockNpc> registrar,
            String id,
            String displayName,
            ChatFormatting nameColor,
            String skinName,
            PlayerModelType modelType,
            double x,
            double y,
            double z,
            float yaw
    ) {
        registerPlaceholder(registrar, id, null, displayName, nameColor, true, skinName, modelType, x, y, z, yaw);
    }

    private static void registerPlaceholder(
            Consumer<SkyblockNpc> registrar,
            String id,
            Component profession,
            String displayName,
            ChatFormatting nameColor,
            boolean showClick,
            String skinName,
            PlayerModelType modelType,
            double x,
            double y,
            double z,
            float yaw
    ) {
        registrar.accept(new SkyblockNpc(
                id,
                profession,
                displayName,
                nameColor,
                showClick,
                Slayersim.id("entity/npc/" + skinName),
                modelType,
                IslandId.HUB,
                x, y, z, yaw,
                NpcManager.placeholderInteraction(displayName)
        ));
    }
}
