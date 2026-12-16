package catgirlclaude.slayersim.ui;

/**
 * Centralized registry of Hypixel SkyBlock glyphs and icons.
 *
 * <p>Maps stat, skill, and icon constants directly to the exact Private Use Area (PUA)
 * codepoints in the official {@code Skyblock Font} resource pack
 * ({@code stats.png} {@code U+E000}–{@code U+E02D}, {@code skills.png} {@code U+E050}–{@code U+E05B},
 * {@code mobs.png} {@code U+E070}–{@code U+E087}) and standard Hypixel Unicode symbols
 * ({@code ☯} Wisdom, {@code ⸎} Soulflow, {@code ☠} Slayer).</p>
 */
public final class SkyblockIcons {

    private SkyblockIcons() {
    }

    // -------------------------------------------------------------------------
    // Official Skyblock Font PUA glyphs & Hypixel Unicode symbols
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
    public static final String OVERFLOW_MANA = String.valueOf(Pua.STAT_OVERFLOW_MANA);
    public static final String WISDOM = Unicode.WISDOM;
    public static final String DAMAGE = String.valueOf(Pua.STAT_DAMAGE);
    public static final String SOULFLOW = Unicode.SOULFLOW;
    public static final String SWING_RANGE = String.valueOf(Pua.STAT_SWING_RANGE);
    public static final String PET_GROWTH = String.valueOf(Pua.STAT_PET_GROWTH);
    public static final String PET_LUCK = PET_GROWTH;
    public static final String HEAT_RESISTANCE = String.valueOf(Pua.STAT_HEAT_RESISTANCE);
    public static final String COLD_RESISTANCE = String.valueOf(Pua.STAT_COLD_RESISTANCE);
    public static final String RESPIRATION = String.valueOf(Pua.STAT_RESPIRATION);
    public static final String PRESSURE_RESISTANCE = String.valueOf(Pua.STAT_PRESSURE_RESISTANCE);
    public static final String FEAR = String.valueOf(Pua.STAT_FEAR);
    public static final String TRACKING = String.valueOf(Pua.STAT_TRACKING);

    // Additional Stats & Equipment PUA glyphs
    public static final String BREAKING_POWER = String.valueOf(Pua.STAT_BREAKING_POWER);
    public static final String MINING_SPEED = String.valueOf(Pua.STAT_MINING_SPEED);
    public static final String MINING_SPREAD = String.valueOf(Pua.STAT_MINING_SPREAD);
    public static final String GEMSTONE_SPREAD = String.valueOf(Pua.STAT_GEMSTONE_SPREAD);
    public static final String PRISTINE = String.valueOf(Pua.STAT_PRISTINE);
    public static final String BONUS_PEST_CHANCE = String.valueOf(Pua.STAT_BONUS_PEST_CHANCE);
    public static final String OVERBLOOM = String.valueOf(Pua.STAT_OVERBLOOM);
    public static final String SWEEP = String.valueOf(Pua.STAT_SWEEP);
    public static final String TIMBER = String.valueOf(Pua.STAT_TIMBER);
    public static final String FISHING_SPEED = String.valueOf(Pua.STAT_FISHING_SPEED);
    public static final String SEA_CREATURE_CHANCE = String.valueOf(Pua.STAT_SEA_CREATURE_CHANCE);
    public static final String DOUBLE_HOOK_CHANCE = String.valueOf(Pua.STAT_DOUBLE_HOOK_CHANCE);
    public static final String TROPHY_CHANCE = String.valueOf(Pua.STAT_TROPHY_CHANCE);
    public static final String TREASURE_CHANCE = String.valueOf(Pua.STAT_TREASURE_CHANCE);
    public static final String PULL = String.valueOf(Pua.STAT_PULL);

    public static final String FARMING_FORTUNE = String.valueOf(Pua.SKILL_FARMING);
    public static final String MINING_FORTUNE = String.valueOf(Pua.SKILL_MINING);
    public static final String FORAGING_FORTUNE = String.valueOf(Pua.SKILL_FORAGING);
    public static final String HUNTING_FORTUNE = String.valueOf(Pua.SKILL_HUNTING);

    public static final String OVERFLOW_FALLBACK = Unicode.OVERFLOW_MANA;
    public static final String TRUE_DAMAGE = "\u2737";     // ✷
    public static final String FRAGMENTED = String.valueOf(Pua.ICON_FRAGMENTED);
    public static final String DUNGEON = String.valueOf(Pua.ICON_DUNGEON);
    public static final String BULLET = "\u204D";          // ⁍
    public static final String BULLET_DOT = "\u2022";      // •
    public static final String TRIANGLE_BULLET = "\u2023"; // ‣
    public static final String SMALL_TRIANGLE = "\u25B8";  // ▸
    public static final String PLAY_TRIANGLE = "\u25B6";   // ▶
    public static final String ARROW_RIGHT = "\u279C";     // ➜
    public static final String ARROW_STAT_FLOW = "\u27AD"; // ➭
    public static final String SUN = "\u2600";             // ☀
    public static final String MOON = "\u263D";            // ☽
    public static final String HEART_EXCLAMATION = "\u2763"; // ❣
    public static final String CRIT_STAR = "\u2727";       // ✧
    public static final String CHECK = "\u2714";           // ✔
    public static final String CROSS = "\u2716";           // ✖
    public static final String SKULL = "\u2620";           // ☠
    public static final String COIN = "\u26C0";            // ⛀
    public static final String LOCATION = "\u23E3";        // ⏣
    public static final String GEMSTONE_DEFENSIVE = "\u2624"; // ☤
    public static final String FLAG = "\u2691";            // ⚑
    public static final String LIGHTNING = "\u26A1";       // ⚡
    public static final String CROWN = "\u265B";           // ♛
    public static final String IRONMAN = "\u2672";         // ♲
    public static final String BIOHAZARD = Unicode.CRIT_CHANCE; // ☣

    public static final String COMBAT_SKILL = String.valueOf(Pua.SKILL_COMBAT);
    public static final String SLAYER_SKILL = SKULL;

    public static final String ANIMAL = String.valueOf(Pua.MOB_ANIMAL);
    public static final String ARTHROPOD = String.valueOf(Pua.MOB_ARTHROPOD);
    public static final String CUBIC = String.valueOf(Pua.MOB_CUBIC);
    public static final String ENDER = String.valueOf(Pua.MOB_ENDER);
    public static final String INFERNAL = String.valueOf(Pua.MOB_INFERNAL);
    public static final String PEST = String.valueOf(Pua.MOB_PEST);
    public static final String SKELETAL = String.valueOf(Pua.MOB_SKELETAL);
    public static final String UNDEAD = String.valueOf(Pua.MOB_UNDEAD);
    public static final String WITHER = String.valueOf(Pua.MOB_WITHER);

    /**
     * Vanilla-safe legacy Unicode equivalents for environments without the Skyblock Font resource pack.
     */
    public static final class Unicode {
        private Unicode() {
        }

        public static final String HEALTH = "\u2764";               // ❤
        public static final String DEFENSE = "\u2748";              // ❈
        public static final String TRUE_DEFENSE = "\u2742";         // ❂
        public static final String STRENGTH = "\u2741";             // ❁
        public static final String CRIT_CHANCE = "\u2623";          // ☣
        public static final String CRIT_DAMAGE = "\u2620";          // ☠
        public static final String ATTACK_SPEED = "\u2694";         // ⚔
        public static final String FEROCITY = "\u2AFD";             // ⫽
        public static final String INTELLIGENCE = "\u270E";         // ✎
        public static final String ABILITY_DAMAGE = "\u0E51";       // ๑
        public static final String SPEED = "\u2726";                // ✦
        public static final String HEALTH_REGEN = "\u2763";         // ❣
        public static final String VITALITY = "\u2668";             // ♨
        public static final String MENDING = "\u2604";              // ☄
        public static final String MAGIC_FIND = "\u272F";           // ✯
        public static final String WISDOM = "\u262F";               // ☯
        public static final String DAMAGE = "\u2741";               // ❁
        public static final String SOULFLOW = "\u2E0E";             // ⸎
        public static final String OVERFLOW_MANA = "\u02AC";        // ʬ
        public static final String SWING_RANGE = "\u24C8";          // Ⓢ
        public static final String PET_GROWTH = "\u2663";           // ♣
        public static final String PET_LUCK = PET_GROWTH;             // ♣
        public static final String HEAT_RESISTANCE = "\u2668";      // ♨
        public static final String COLD_RESISTANCE = "\u2744";      // ❄
        public static final String RESPIRATION = "\u26B6";          // ⚶
        public static final String PRESSURE_RESISTANCE = "\u274D";  // ❍
        public static final String FEAR = "\u2620";                 // ☠
        public static final String TRACKING = "\u2743";             // ❃
        public static final String FRAGMENTED = "\u269A";           // ⚚
    }

    /**
     * Verified Private Use Area (PUA) glyphs mapped by the official {@code Skyblock Font}
     * resource pack ({@code assets/minecraft/font/default.json}).
     */
    public static final class Pua {

        private Pua() {
        }

        // stats.png: U+E000 - U+E02E
        public static final char STAT_RANGE_START = '\uE000';
        public static final char STAT_RANGE_END = '\uE02E';

        public static final char STAT_ATTACK_SPEED = '\uE001';
        public static final char STAT_ABILITY_DAMAGE = '\uE002';
        public static final char STAT_INTELLIGENCE = '\uE003';
        public static final char STAT_BREAKING_POWER = '\uE005';
        public static final char STAT_COLD_RESISTANCE = '\uE006';
        public static final char STAT_CRIT_DAMAGE = '\uE007';
        public static final char STAT_DEFENSE = '\uE008';
        public static final char STAT_DOUBLE_HOOK_CHANCE = '\uE009';
        public static final char STAT_FEAR = '\uE00A';
        public static final char STAT_FEROCITY = '\uE00B';
        public static final char STAT_FISHING_SPEED = '\uE00C';
        public static final char STAT_STRENGTH = '\uE00D';
        public static final char STAT_GEMSTONE_SPREAD = '\uE00F';
        public static final char STAT_HEALTH = '\uE010';
        public static final char STAT_HEALTH_REGEN = '\uE011';
        public static final char STAT_HEAT_RESISTANCE = '\uE012';
        public static final char STAT_PET_GROWTH = '\uE013';
        public static final char STAT_PET_LUCK = STAT_PET_GROWTH;
        public static final char STAT_MENDING = '\uE014';
        public static final char STAT_MINING_SPEED = '\uE015';
        public static final char STAT_MINING_SPREAD = '\uE016';
        public static final char STAT_OVERFLOW_MANA = '\uE017';
        public static final char STAT_BONUS_PEST_CHANCE = '\uE019';
        public static final char STAT_MAGIC_FIND = '\uE01A';
        public static final char STAT_PRESSURE_RESISTANCE = '\uE01B';
        public static final char STAT_PRISTINE = '\uE01C';
        public static final char STAT_RESPIRATION = '\uE01D';
        public static final char STAT_SEA_CREATURE_CHANCE = '\uE021';
        public static final char STAT_SPEED = '\uE022';
        public static final char STAT_SWEEP = '\uE023';
        public static final char STAT_SWING_RANGE = '\uE024';
        public static final char STAT_TREASURE_CHANCE = '\uE025';
        public static final char STAT_TRUE_DEFENSE = '\uE027';
        public static final char STAT_VITALITY = '\uE028';
        public static final char STAT_TROPHY_CHANCE = '\uE02A';
        public static final char STAT_OVERBLOOM = '\uE02B';
        public static final char STAT_CRIT_CHANCE = '\uE02C';
        public static final char STAT_PULL = '\uE02D';
        public static final char STAT_TIMBER = '\uE02E';

        // skills.png: U+E050 - U+E05B
        public static final char SKILL_RANGE_START = '\uE050';
        public static final char SKILL_RANGE_END = '\uE05B';

        public static final char STAT_DAMAGE = '\uE050';
        public static final char SKILL_COMBAT = '\uE050';
        public static final char SKILL_FARMING = '\uE051';
        public static final char SKILL_FISHING = '\uE052';
        public static final char SKILL_MINING = '\uE053';
        public static final char SKILL_FORAGING = '\uE054';
        public static final char SKILL_ENCHANTING = '\uE055';
        public static final char SKILL_ALCHEMY = '\uE056';
        public static final char SKILL_CARPENTRY = '\uE057';
        public static final char SKILL_RUNECRAFTING = '\uE058';
        public static final char SKILL_TAMING = '\uE059';
        public static final char SKILL_SOCIAL = '\uE05A';
        public static final char SKILL_HUNTING = '\uE05B';

        // icons.png: U+E060 - U+E068
        public static final char ICON_RANGE_START = '\uE060';
        public static final char ICON_RANGE_END = '\uE068';
        public static final char ICON_DUNGEON = '\uE067';
        public static final char ICON_FRAGMENTED = '\uE068';

        // mobs.png: U+E070 - U+E087
        public static final char MOB_RANGE_START = '\uE070';
        public static final char MOB_RANGE_END = '\uE087';

        public static final char MOB_ANIMAL = '\uE071';
        public static final char MOB_ARTHROPOD = '\uE074';
        public static final char MOB_CUBIC = '\uE076';
        public static final char STAT_TRACKING = '\uE077';
        public static final char MOB_ENDER = '\uE078';
        public static final char MOB_INFERNAL = '\uE07C';
        public static final char MOB_PEST = '\uE07F';
        public static final char MOB_SKELETAL = '\uE081';
        public static final char MOB_UNDEAD = '\uE084';
        public static final char MOB_WITHER = '\uE085';
    }
}
