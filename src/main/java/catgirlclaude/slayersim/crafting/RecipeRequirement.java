package catgirlclaude.slayersim.crafting;

import catgirlclaude.slayersim.collection.CollectionDef;
import catgirlclaude.slayersim.collection.CollectionRegistry;
import catgirlclaude.slayersim.data.SkyblockProfile;
import catgirlclaude.slayersim.items.Enchant;
import catgirlclaude.slayersim.slayer.SlayerType;
import catgirlclaude.slayersim.stats.SkillType;

/**
 * Unlock requirement for a {@link SkyblockRecipe} (Collection tier, Slayer level, Skill level, or none).
 */
public record RecipeRequirement(Type type, String target, int level) {

    public enum Type {
        NONE,
        COLLECTION,
        SLAYER,
        SKILL
    }

    public static final RecipeRequirement NONE = new RecipeRequirement(Type.NONE, "", 0);

    public boolean isUnlocked(SkyblockProfile profile) {
        if (type == null || type == Type.NONE || level <= 0) {
            return true;
        }
        if (profile == null) {
            return false;
        }
        return switch (type) {
            case NONE -> true;
            case COLLECTION -> {
                CollectionDef def = CollectionRegistry.get(target);
                if (def == null) {
                    yield true;
                }
                yield def.getTierForAmount(profile.getCollectionAmount(def.id())) >= level;
            }
            case SLAYER -> {
                SlayerType slayer = SlayerType.fromId(target);
                yield slayer == null || profile.getSlayerLevel(slayer) >= level;
            }
            case SKILL -> {
                SkillType skill = SkillType.fromId(target);
                yield skill == null || profile.getSkillLevel(skill) >= level;
            }
        };
    }

    public String formatDisplay() {
        if (type == null || type == Type.NONE || level <= 0) {
            return "";
        }
        return switch (type) {
            case NONE -> "";
            case COLLECTION -> {
                CollectionDef def = CollectionRegistry.get(target);
                String name = def != null ? def.displayName() : target;
                yield name + " " + Enchant.toRoman(level);
            }
            case SLAYER -> {
                SlayerType slayer = SlayerType.fromId(target);
                String name = slayer != null ? slayer.getDisplayName() : target;
                yield name + " " + level;
            }
            case SKILL -> {
                SkillType skill = SkillType.fromId(target);
                String name = skill != null ? skill.getDisplayName() : target;
                yield name + " " + Enchant.toRoman(level);
            }
        };
    }
}
