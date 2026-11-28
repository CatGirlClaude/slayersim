package catgirlclaude.slayersim.items;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Capability interface for items with active abilities triggered on click.
 */
public interface AbilityItem {

    enum AbilityTrigger {
        RIGHT_CLICK("RIGHT CLICK"),
        LEFT_CLICK("LEFT CLICK"),
        SHIFT_RIGHT_CLICK("SNEAK RIGHT CLICK"),
        SHIFT_LEFT_CLICK("SNEAK LEFT CLICK");

        private final String label;

        AbilityTrigger(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    record AbilityDefinition(
            String name,
            AbilityTrigger trigger,
            double manaCost,
            int soulflowCost,
            int cooldownTicks,
            List<String> descriptionLines
    ) {
    }

    List<AbilityDefinition> getAbilities(ItemData data);

    /**
     * Executes the triggered ability after Mana, Soulflow, and Cooldown checks succeed.
     *
     * @return {@code true} if the ability executed successfully (consuming resources & starting cooldown)
     */
    boolean onAbilityUse(ServerPlayer player, ItemStack stack, ItemData data, AbilityDefinition ability);
}
