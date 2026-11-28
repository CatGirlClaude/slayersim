package catgirlclaude.slayersim.stats;

/**
 * The 8 stats configurable via Maxwell's Stats Tuning (1 Tuning Point per 10 Magical Power).
 */
public enum TuningStat {
    HEALTH("health", Stat.HEALTH, 5.0),
    DEFENSE("defense", Stat.DEFENSE, 1.0),
    SPEED("speed", Stat.SPEED, 1.5),
    STRENGTH("strength", Stat.STRENGTH, 1.0),
    CRIT_DAMAGE("crit_damage", Stat.CRIT_DAMAGE, 1.0),
    CRIT_CHANCE("crit_chance", Stat.CRIT_CHANCE, 0.2),
    BONUS_ATTACK_SPEED("bonus_attack_speed", Stat.BONUS_ATTACK_SPEED, 0.3),
    INTELLIGENCE("intelligence", Stat.INTELLIGENCE, 2.0);

    private final String id;
    private final Stat stat;
    private final double perPoint;

    TuningStat(String id, Stat stat, double perPoint) {
        this.id = id;
        this.stat = stat;
        this.perPoint = perPoint;
    }

    public String getId() {
        return id;
    }

    public Stat getStat() {
        return stat;
    }

    public double getPerPoint() {
        return perPoint;
    }

    public static TuningStat fromId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (TuningStat ts : values()) {
            if (ts.id.equalsIgnoreCase(id) || ts.name().equalsIgnoreCase(id)) {
                return ts;
            }
        }
        return null;
    }
}
