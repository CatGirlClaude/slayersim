package catgirlclaude.slayersim.logging;

import catgirlclaude.slayersim.Slayersim;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Structured, category-filtered console logger for SlayerSim gameplay and server lifecycle events.
 */
public final class SlayerSimLogger {

    public enum Category {
        WARP,
        GUI,
        ITEM,
        COMBAT,
        PROFILE,
        MOB,
        NPC,
        WORLD,
        SYSTEM
    }

    public enum Verbosity {
        OFF,
        NORMAL,
        VERBOSE;

        public static Verbosity fromString(String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            for (Verbosity v : values()) {
                if (v.name().equalsIgnoreCase(raw.trim())) {
                    return v;
                }
            }
            return null;
        }
    }

    private static final EnumSet<Category> ENABLED_CATEGORIES = EnumSet.allOf(Category.class);
    private static volatile Verbosity verbosity = Verbosity.NORMAL;

    private SlayerSimLogger() {
    }

    public static synchronized Verbosity getVerbosity() {
        return verbosity;
    }

    public static synchronized void setVerbosity(Verbosity level) {
        if (level != null) {
            verbosity = level;
        }
    }

    public static synchronized boolean isCategoryEnabled(Category category) {
        return category != null && ENABLED_CATEGORIES.contains(category);
    }

    public static synchronized void setCategoryEnabled(Category category, boolean enabled) {
        if (category == null) {
            return;
        }
        if (enabled) {
            ENABLED_CATEGORIES.add(category);
        } else {
            ENABLED_CATEGORIES.remove(category);
        }
    }

    public static synchronized boolean toggleCategory(Category category) {
        if (category == null) {
            return false;
        }
        boolean next = !ENABLED_CATEGORIES.contains(category);
        setCategoryEnabled(category, next);
        return next;
    }

    public static synchronized Set<Category> getEnabledCategories() {
        return EnumSet.copyOf(ENABLED_CATEGORIES);
    }

    public static synchronized void resetDefaults() {
        ENABLED_CATEGORIES.clear();
        ENABLED_CATEGORIES.addAll(EnumSet.allOf(Category.class));
        verbosity = Verbosity.NORMAL;
    }

    public static Category categoryFromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (Category c : Category.values()) {
            if (c.name().equals(normalized)) {
                return c;
            }
        }
        return null;
    }

    public static boolean isEnabled(Category category, boolean verboseOnly) {
        Verbosity v = verbosity;
        if (v == Verbosity.OFF || !isCategoryEnabled(category)) {
            return false;
        }
        return !verboseOnly || v == Verbosity.VERBOSE;
    }

    public static String format(Category category, String message) {
        return "[SlayerSim][" + category.name() + "] " + message;
    }

    public static void info(Category category, String message) {
        if (isEnabled(category, false)) {
            Slayersim.LOGGER.info(format(category, message));
        }
    }

    public static void verbose(Category category, String message) {
        if (isEnabled(category, true)) {
            Slayersim.LOGGER.info(format(category, message));
        }
    }

    public static void warn(Category category, String message) {
        if (isEnabled(category, false)) {
            Slayersim.LOGGER.warn(format(category, message));
        }
    }
}
