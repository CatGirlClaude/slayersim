package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Immutable definition of a SkyBlock pet species (base stats, valid rarities, perks, texture).
 */
public final class PetType {

    @FunctionalInterface
    public interface BaseStatSupplier {
        StatBlock statsAt(Rarity rarity, int level);
    }

    private final String id;
    private final String displayName;
    private final SkillType favoriteSkill;
    private final String categoryLabel;
    private final int maxLevel;
    private final List<Rarity> validRarities;
    private final String textureHash;
    private final BaseStatSupplier statSupplier;
    private final List<PetPerk> perks;

    public PetType(
            String id,
            String displayName,
            SkillType favoriteSkill,
            String categoryLabel,
            int maxLevel,
            List<Rarity> validRarities,
            String textureHash,
            BaseStatSupplier statSupplier,
            List<PetPerk> perks
    ) {
        this.id = id;
        this.displayName = displayName;
        this.favoriteSkill = favoriteSkill;
        this.categoryLabel = categoryLabel;
        this.maxLevel = maxLevel;
        this.validRarities = List.copyOf(validRarities);
        this.textureHash = textureHash;
        this.statSupplier = statSupplier;
        this.perks = List.copyOf(perks);
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public SkillType favoriteSkill() {
        return favoriteSkill;
    }

    public String categoryLabel() {
        return categoryLabel;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public List<Rarity> validRarities() {
        return validRarities;
    }

    public Rarity lowestRarity() {
        return validRarities.getFirst();
    }

    public Rarity highestRarity() {
        return validRarities.getLast();
    }

    public boolean supportsRarity(Rarity rarity) {
        return rarity != null && validRarities.contains(rarity);
    }

    public String textureHash() {
        return textureHash;
    }

    public StatBlock baseStatsAt(Rarity rarity, int level) {
        int clamped = Math.clamp(level, 1, maxLevel);
        return statSupplier.statsAt(rarity, clamped);
    }

    public List<PetPerk> perks() {
        return perks;
    }

    public List<List<Component>> renderPerks(Rarity rarity, int level) {
        int clamped = Math.clamp(level, 1, maxLevel);
        return perks.stream()
                .map(p -> p.renderLore(rarity, clamped))
                .filter(lines -> lines != null && !lines.isEmpty())
                .toList();
    }
}
