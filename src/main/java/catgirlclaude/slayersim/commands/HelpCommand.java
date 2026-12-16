package catgirlclaude.slayersim.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Provides {@code /help} (and {@code /sbhelp}) listing all SlayerSim commands and descriptions.
 */
public final class HelpCommand {

    private HelpCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("help")
                .executes(ctx -> showHelp(ctx.getSource())));
        dispatcher.register(Commands.literal("sbhelp")
                .executes(ctx -> showHelp(ctx.getSource())));
    }

    public static List<Component> buildHelpLines() {
        return List.of(
                Component.literal("=== SlayerSim Commands ===").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                section("SkyBlock Menus",
                        "/sb, /sbmenu - Open SkyBlock Menu | /profiles (/profile [list|switch|create|delete]), /boostercookie (/cookie), /effects (/potions), /levels, /skyblockxp, /skills, /bags, /pets, /settings, /collection, /recipes, /recipe <item>, /craft (/wb), /trades, /viewstash, /pickupstash, /clearstash"),
                section("Gear & Stats GUIs",
                        "/eq, /wardrobe (/wd), /maxwell (/mp), /tuning, /quiver, /jax, /fasttravel (/ft), /maddox, /hex, /reforges, /centauri, /catalog"),
                section("Warps & Islands",
                        "/warp <loc>, /warps, /warp set <loc> | Direct: /hub, /is, /end, /drag, /sepulture, /crimson, /smoldering, /scarleton"),
                section("Items & Upgrades",
                        "/hex [free [on|off]] | /sbitem (/sb item) list | give <id> | reforge | enchant | hpb | recomb | aow | gem | max"),
                section("Loadouts & NPCs",
                        "/loadout [list|save|load|delete <name>] | /npc [list|tp <id>|respawn]"),
                section("Mobs & Slayers",
                        "/slayer [start|spawn <enderman|blaze> <1-4>|claim|cancel|status|autoslayer] | /mob spawn <type>, /mob zones"),
                section("Debug",
                        "/slayersim stats|verbose|combat <0-60>|skill <id> ...|collection <id|all> set|add|max|reset|skyblockxp add|set|reset|log|enableworld | /dev printstats [stat]|printvitals|printeffects|printstash|printregion")
        );
    }

    private static Component section(String title, String body) {
        return Component.literal("[" + title + "] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal(body).withStyle(ChatFormatting.GRAY));
    }

    private static int showHelp(CommandSourceStack source) {
        for (Component line : buildHelpLines()) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }
}
