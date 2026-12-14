package tn.nightbeam.ras.util;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a stat's {@code cmd_to_exc} list when one stat raises several attributes. The stat's main attribute is its
 * first {@code base set} command: that one starts at {@code init_val_attribute}. Every other {@code base set} starts
 * at its own attribute's default, so it only adds {@code points * X}. Before, every command started at the stat's
 * {@code init_val_attribute}, so e.g. a second armor command on Vitality gave +20 armor at 0 points.
 */
public final class StatCommands {
    private static final Pattern BASE_SET = Pattern.compile(
            "(?i)^/?attribute\\s+\\S+\\s+([a-z0-9_.\\-:/]+)\\s+base\\s+set(?:\\s+.*)?$");

    private StatCommands() {
    }

    public static boolean isBaseSet(String command) {
        return command != null && BASE_SET.matcher(command.trim()).matches();
    }

    /** The attribute id a {@code base set} command writes, as typed (namespace optional), or null. */
    public static String baseSetAttribute(String command) {
        if (command == null) {
            return null;
        }
        Matcher matcher = BASE_SET.matcher(command.trim());
        return matcher.matches() ? matcher.group(1) : null;
    }

    /** List index of the stat's main command (its first {@code base set}), or -1 when it has none. */
    public static int mainBaseSetIndex(List<String> commands) {
        if (commands == null) {
            return -1;
        }
        for (int i = 0; i < commands.size(); i++) {
            if (isBaseSet(commands.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Where the command at {@code index} starts before its points are added.
     *
     * @param attributeDefault the default base value of the attribute that command writes, or NaN if unknown
     */
    public static double startValue(List<String> commands, int index, double init, double attributeDefault) {
        if (commands == null || index < 0 || index >= commands.size() || index == mainBaseSetIndex(commands)
                || !isBaseSet(commands.get(index)) || !Double.isFinite(attributeDefault)) {
            return init;
        }
        return attributeDefault;
    }
}
