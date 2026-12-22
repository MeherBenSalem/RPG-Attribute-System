package tn.nightbeam.ras.util;

import tn.nightbeam.ras.platform.Services;

/**
 * {@code level_requirements_enabled} in {@code settings.json}: one switch for every requirement on tools, weapons,
 * armor and blocks. {@code false} turns off both {@code items_lock.json} and {@code blocks_lock.json} without touching
 * their lists. Settings files from before this key have no entry for it, and a missing entry means on.
 */
public final class LevelRequirements {
    private static final String KEY = "level_requirements_enabled";

    private LevelRequirements() {
    }

    public static boolean enabled() {
        return !Services.CONFIG.arrayKeyExists("ras", "settings", KEY)
                || Services.CONFIG.getBooleanValue("ras", "settings", KEY);
    }

    /** Item locks apply: the switch is on and so is {@code enabled} in {@code items_lock.json}. */
    public static boolean itemsEnabled() {
        return enabled() && Services.CONFIG.getBooleanValue("ras", "items_lock", "enabled");
    }

    /** Block locks apply: the switch is on and so is {@code enabled} in {@code blocks_lock.json}. */
    public static boolean blocksEnabled() {
        return enabled() && Services.CONFIG.getBooleanValue("ras", "blocks_lock", "enabled");
    }
}
