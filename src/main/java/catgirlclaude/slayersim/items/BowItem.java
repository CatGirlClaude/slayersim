package catgirlclaude.slayersim.items;

/**
 * Capability interface for Bows and Shortbows.
 */
public interface BowItem {

    boolean isShortbow();

    default int getShotCooldownTicks() {
        return isShortbow() ? 5 : 0;
    }
}
