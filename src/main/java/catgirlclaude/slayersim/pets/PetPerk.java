package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.Rarity;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Structured definition of a pet perk/ability unlocked at a minimum {@link Rarity},
 * generating clean Hypixel-formatted lore lines for a given rarity and pet level.
 */
@FunctionalInterface
public interface PetPerk {

    List<Component> renderLore(Rarity rarity, int level);

    static Rarity minRarity(Rarity min, Rarity current) {
        return current.ordinal() >= min.ordinal() ? current : null;
    }
}
