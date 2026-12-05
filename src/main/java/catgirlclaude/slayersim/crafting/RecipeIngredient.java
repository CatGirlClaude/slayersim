package catgirlclaude.slayersim.crafting;

import java.util.Locale;

/**
 * Single ingredient slot requirement inside a {@link SkyblockRecipe}.
 */
public record RecipeIngredient(String itemId, int count) {
    public RecipeIngredient {
        itemId = itemId == null ? "" : itemId.toUpperCase(Locale.ROOT);
        count = Math.max(1, count);
    }
}
