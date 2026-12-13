package catgirlclaude.slayersim.world;

/**
 * Protection flags evaluated per-region by {@link WorldGuardManager}.
 */
public enum RegionFlag {
    BLOCK_BREAK("block-break"),
    BLOCK_PLACE("block-place"),
    CONTAINER_ACCESS("container-access"),
    INTERACT_BLOCK("interact-block"),
    INTERACT_ENTITY("interact-entity"),
    ITEM_FRAME_INTERACT("item-frame-interact"),
    ARMOR_STAND_INTERACT("armor-stand-interact"),
    PVP("pvp"),
    MOB_GRIEFING("mob-griefing");

    public enum FlagState {
        ALLOW,
        DENY
    }

    private final String id;

    RegionFlag(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
