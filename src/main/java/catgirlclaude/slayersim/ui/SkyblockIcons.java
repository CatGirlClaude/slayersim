package catgirlclaude.slayersim.ui;

/**
 * Centralized registry of Hypixel SkyBlock glyphs and icons.
 *
 * <p>Uses {@code Skyblock Font} Private Use Area (PUA) glyphs ({@code U+E000}–{@code U+E087})
 * by default across HUDs, Scoreboards, Tab Lists, Menus, and Lore. Standard vanilla Unicode
 * equivalents are retained under {@link Unicode} for fallback or comparison.</p>
 */
public final class SkyblockIcons {

    private SkyblockIcons() {
    }

    // -------------------------------------------------------------------------
    // Default Skyblock Font PUA glyphs (with standard symbols where applicable)
    // -------------------------------------------------------------------------

    public static final String HEALTH = String.valueOf(Pua.STAT_HEALTH);
    public static final String DEFENSE = String.valueOf(Pua.STAT_DEFENSE);
    public static final String TRUE_DEFENSE = String.valueOf(Pua.STAT_TRUE_DEFENSE);
    public static final String STRENGTH = String.valueOf(Pua.STAT_STRENGTH);
    public static final String CRIT_CHANCE = String.valueOf(Pua.STAT_CRIT_CHANCE);
    public static final String CRIT_DAMAGE = String.valueOf(Pua.STAT_CRIT_DAMAGE);
    public static final String ATTACK_SPEED = String.valueOf(Pua.STAT_ATTACK_SPEED);
    public static final String FEROCITY = String.valueOf(Pua.STAT_FEROCITY);
    public static final String INTELLIGENCE = String.valueOf(Pua.STAT_INTELLIGENCE);
    public static final String ABILITY_DAMAGE = String.valueOf(Pua.STAT_ABILITY_DAMAGE);
    public static final String SPEED = String.valueOf(Pua.STAT_SPEED);
    public static final String HEALTH_REGEN = String.valueOf(Pua.STAT_HEALTH_REGEN);
    public static final String VITALITY = String.valueOf(Pua.STAT_VITALITY);
    public static final String MENDING = String.valueOf(Pua.STAT_MENDING);
    public static final String MAGIC_FIND = String.valueOf(Pua.STAT_MAGIC_FIND);
    public static final String WISDOM = String.valueOf(Pua.STAT_COMBAT_WISDOM);
    public static final String DAMAGE = String.valueOf(Pua.STAT_STRENGTH);
    public static final String SOULFLOW = String.valueOf(Pua.STAT_SOULFLOW);

    public static final String COMBAT_SKILL = String.valueOf(Pua.SKILL_COMBAT);
    public static final String SLAYER_SKILL = String.valueOf(Pua.SKILL_SLAYER);

    public static final String OVERFLOW_MANA = "\u02AC";   // ʬ
    public static final String TRUE_DAMAGE = "\u2737";     // ✷
    public static final String FRAGMENTED = "\u269A";      // ⚚
    public static final String CRIT_STAR = "\u2727";       // ✧
    public static final String CHECK = "\u2714";           // ✔
    public static final String CROSS = "\u2716";           // ✖
    public static final String SKULL = "\u2620";           // ☠
    public static final String COIN = "\u26C0";            // ⛀
    public static final String LOCATION = "\u23E3";        // ⏣

    /**
     * Vanilla-safe Unicode equivalents for environments without the Skyblock Font resource pack.
     */
    public static final class Unicode {
        private Unicode() {
        }

        public static final String HEALTH = "\u2764";          // ❤
        public static final String DEFENSE = "\u2748";         // ❈
        public static final String TRUE_DEFENSE = "\u2742";    // ❂
        public static final String STRENGTH = "\u2741";        // ❁
        public static final String CRIT_CHANCE = "\u2623";     // ☣
        public static final String CRIT_DAMAGE = "\u2620";     // ☠
        public static final String ATTACK_SPEED = "\u2694";    // ⚔
        public static final String FEROCITY = "\u2AFD";        // ⫽
        public static final String INTELLIGENCE = "\u270E";    // ✎
        public static final String ABILITY_DAMAGE = "\u0E51";  // ๑
        public static final String SPEED = "\u2726";           // ✦
        public static final String HEALTH_REGEN = "\u2763";    // ❣
        public static final String VITALITY = "\u2668";        // ♨
        public static final String MENDING = "\u2604";         // ☄
        public static final String MAGIC_FIND = "\u272F";      // ✯
        public static final String WISDOM = "\u262F";          // ☯
        public static final String DAMAGE = "\u2741";          // ❁
        public static final String SOULFLOW = "\u2E3B";        // ⸻
    }

    /**
     * Private Use Area (PUA) glyphs mapped by the {@code Skyblock Font} resource pack
     * ({@code assets/minecraft/font/default.json}).
     */
    public static final class Pua {

        private Pua() {
        }

        // stats.png: U+E000 - U+E02D
        public static final char STAT_RANGE_START = '\uE000';
        public static final char STAT_RANGE_END = '\uE02D';

        public static final char STAT_HEALTH = '\uE000';
        public static final char STAT_DEFENSE = '\uE001';
        public static final char STAT_STRENGTH = '\uE002';
        public static final char STAT_SPEED = '\uE003';
        public static final char STAT_CRIT_CHANCE = '\uE004';
        public static final char STAT_CRIT_DAMAGE = '\uE005';
        public static final char STAT_INTELLIGENCE = '\uE006';
        public static final char STAT_ATTACK_SPEED = '\uE007';
        public static final char STAT_ABILITY_DAMAGE = '\uE008';
        public static final char STAT_FEROCITY = '\uE009';
        public static final char STAT_MAGIC_FIND = '\uE00A';
        public static final char STAT_TRUE_DEFENSE = '\uE00B';
        public static final char STAT_HEALTH_REGEN = '\uE00C';
        public static final char STAT_VITALITY = '\uE00D';
        public static final char STAT_MENDING = '\uE00E';
        public static final char STAT_COMBAT_WISDOM = '\uE00F';
        public static final char STAT_SOULFLOW = '\uE010';

        // skills.png: U+E050 - U+E05B
        public static final char SKILL_RANGE_START = '\uE050';
        public static final char SKILL_RANGE_END = '\uE05B';

        public static final char SKILL_COMBAT = '\uE050';
        public static final char SKILL_MINING = '\uE051';
        public static final char SKILL_FARMING = '\uE052';
        public static final char SKILL_FORAGING = '\uE053';
        public static final char SKILL_FISHING = '\uE054';
        public static final char SKILL_ENCHANTING = '\uE055';
        public static final char SKILL_ALCHEMY = '\uE056';
        public static final char SKILL_TAMING = '\uE057';
        public static final char SKILL_SLAYER = '\uE058';

        // icons.png: U+E060 - U+E068
        public static final char ICON_RANGE_START = '\uE060';
        public static final char ICON_RANGE_END = '\uE068';

        // mobs.png: U+E070 - U+E087
        public static final char MOB_RANGE_START = '\uE070';
        public static final char MOB_RANGE_END = '\uE087';
    }
}
