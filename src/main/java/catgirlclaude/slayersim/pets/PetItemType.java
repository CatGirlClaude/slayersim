package catgirlclaude.slayersim.pets;

import catgirlclaude.slayersim.items.Rarity;
import catgirlclaude.slayersim.stats.SkillType;
import catgirlclaude.slayersim.stats.StatBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Immutable definition of a SkyBlock Pet Item that can be equipped onto a pet.
 */
public final class PetItemType {

    private final String id;
    private final String displayName;
    private final Rarity rarity;
    private final Item vanillaItem;
    private final String skullTextureHash;
    private final boolean glint;
    private final List<Component> effectLore;
    private final StatBlock flatStats;
    private final double allStatsPercent;
    private final double strengthPercent;
    private final double intelligencePercent;
    private final double critPercent;
    private final double quickClawPerTwoLevels;
    private final SkillType skillGrowthSkill;
    private final double skillGrowthAmount;
    private final boolean tierBoost;
    private final boolean knockbackImmune;
    private final boolean expShareBonus;
    private final boolean doubleDeployableDuration;

    private PetItemType(Builder b) {
        this.id = b.id;
        this.displayName = b.displayName;
        this.rarity = b.rarity;
        this.vanillaItem = b.vanillaItem;
        this.skullTextureHash = b.skullTextureHash;
        this.glint = b.glint;
        this.effectLore = List.copyOf(b.effectLore);
        this.flatStats = b.flatStats == null ? StatBlock.empty() : b.flatStats;
        this.allStatsPercent = b.allStatsPercent;
        this.strengthPercent = b.strengthPercent;
        this.intelligencePercent = b.intelligencePercent;
        this.critPercent = b.critPercent;
        this.quickClawPerTwoLevels = b.quickClawPerTwoLevels;
        this.skillGrowthSkill = b.skillGrowthSkill;
        this.skillGrowthAmount = b.skillGrowthAmount;
        this.tierBoost = b.tierBoost;
        this.knockbackImmune = b.knockbackImmune;
        this.expShareBonus = b.expShareBonus;
        this.doubleDeployableDuration = b.doubleDeployableDuration;
    }

    public static Builder builder(String id, String displayName, Rarity rarity, Item vanillaItem) {
        return new Builder(id, displayName, rarity, vanillaItem);
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public Rarity rarity() {
        return rarity;
    }

    public Item vanillaItem() {
        return vanillaItem;
    }

    public String skullTextureHash() {
        return skullTextureHash;
    }

    public boolean glint() {
        return glint;
    }

    public List<Component> effectLore() {
        return effectLore;
    }

    public StatBlock flatStats() {
        return flatStats;
    }

    public double allStatsPercent() {
        return allStatsPercent;
    }

    public double strengthPercent() {
        return strengthPercent;
    }

    public double intelligencePercent() {
        return intelligencePercent;
    }

    public double critPercent() {
        return critPercent;
    }

    public double quickClawPerTwoLevels() {
        return quickClawPerTwoLevels;
    }

    public SkillType skillGrowthSkill() {
        return skillGrowthSkill;
    }

    public double skillGrowthAmount() {
        return skillGrowthAmount;
    }

    public boolean isTierBoost() {
        return tierBoost;
    }

    public boolean isKnockbackImmune() {
        return knockbackImmune;
    }

    public boolean isExpShareBonus() {
        return expShareBonus;
    }

    public boolean isDoubleDeployableDuration() {
        return doubleDeployableDuration;
    }

    public static final class Builder {
        private final String id;
        private final String displayName;
        private final Rarity rarity;
        private final Item vanillaItem;
        private String skullTextureHash;
        private boolean glint;
        private List<Component> effectLore = List.of();
        private StatBlock flatStats = StatBlock.empty();
        private double allStatsPercent;
        private double strengthPercent;
        private double intelligencePercent;
        private double critPercent;
        private double quickClawPerTwoLevels;
        private SkillType skillGrowthSkill;
        private double skillGrowthAmount;
        private boolean tierBoost;
        private boolean knockbackImmune;
        private boolean expShareBonus;
        private boolean doubleDeployableDuration;

        private Builder(String id, String displayName, Rarity rarity, Item vanillaItem) {
            this.id = id;
            this.displayName = displayName;
            this.rarity = rarity;
            this.vanillaItem = vanillaItem;
        }

        public Builder skull(String hash) {
            this.skullTextureHash = hash;
            return this;
        }

        public Builder glint() {
            this.glint = true;
            return this;
        }

        public Builder effectLore(List<Component> lines) {
            this.effectLore = lines;
            return this;
        }

        public Builder flatStats(StatBlock stats) {
            this.flatStats = stats;
            return this;
        }

        public Builder allStatsPercent(double pct) {
            this.allStatsPercent = pct;
            return this;
        }

        public Builder strengthPercent(double pct) {
            this.strengthPercent = pct;
            return this;
        }

        public Builder intelligencePercent(double pct) {
            this.intelligencePercent = pct;
            return this;
        }

        public Builder critPercent(double pct) {
            this.critPercent = pct;
            return this;
        }

        public Builder quickClaw(double perTwoLevels) {
            this.quickClawPerTwoLevels = perTwoLevels;
            return this;
        }

        public Builder skillGrowth(SkillType skill, double amount) {
            this.skillGrowthSkill = skill;
            this.skillGrowthAmount = amount;
            return this;
        }

        public Builder tierBoost() {
            this.tierBoost = true;
            return this;
        }

        public Builder knockbackImmune() {
            this.knockbackImmune = true;
            return this;
        }

        public Builder expShareBonus() {
            this.expShareBonus = true;
            return this;
        }

        public Builder doubleDeployableDuration() {
            this.doubleDeployableDuration = true;
            return this;
        }

        public PetItemType build() {
            return new PetItemType(this);
        }
    }
}
