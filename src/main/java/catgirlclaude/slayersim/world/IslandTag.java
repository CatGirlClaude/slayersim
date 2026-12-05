package catgirlclaude.slayersim.world;

/**
 * Capability flags controlling per-island world rules.
 * All tags are disabled by default unless explicitly assigned on an {@link IslandId}.
 */
public enum IslandTag {
    /**
     * Allows chunks on this island to receive vanilla random block and fluid ticks
     * (vine growth, grass spread, leaf decay, crop ticks, etc.).
     */
    ALLOW_RANDOM_TICKS,
    /**
     * Allows unwatered farmland to lose moisture, turn into dirt, or be trampled.
     */
    ALLOW_FARMLAND_DECAY,
    /**
     * Allows Survival players to break and place blocks (including tilling and planting).
     */
    ALLOW_BLOCK_EDITING
}
