package tn.nightbeam.ras.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One {@code items_lock.json} entry, parsed once.
 *
 * <p>Formats:
 * <ul>
 * <li>{@code [item]id[itemEnd][attribute]n[attributeEnd][level]x[levelEnd]}: the attribute's value (the number the
 * stats menu shows, for example Agility 0.12 movement speed) must be at least {@code x}. This is the original
 * meaning and is unchanged.</li>
 * <li>{@code [item]id[itemEnd][attribute]n[attributeEnd][points]x[pointsEnd]}: at least {@code x} points must be
 * invested in the attribute, whatever each point adds. Use this for attributes whose value is a small decimal
 * (Agility, Attack Speed, Fortitude).</li>
 * </ul>
 * An entry with both tags needs both. Plain Java (no Minecraft types) so it can be tested on its own.
 */
public final class ItemLockRule {
    private static final double EPSILON = 1.0E-9;

    private final String itemId;
    private final int attributeId;
    private final double requiredValue;
    private final double requiredPoints;

    private ItemLockRule(String itemId, int attributeId, double requiredValue, double requiredPoints) {
        this.itemId = itemId;
        this.attributeId = attributeId;
        this.requiredValue = requiredValue;
        this.requiredPoints = requiredPoints;
    }

    /** @return the rule, or {@code null} when the entry is malformed (missing tag, bad number, attribute below 1). */
    public static ItemLockRule parse(String entry) {
        if (entry == null) {
            return null;
        }
        String item = between(entry, "[item]", "[itemEnd]");
        String attribute = between(entry, "[attribute]", "[attributeEnd]");
        String level = between(entry, "[level]", "[levelEnd]");
        String points = between(entry, "[points]", "[pointsEnd]");
        if (item == null || item.trim().isEmpty() || attribute == null || (level == null && points == null)) {
            return null;
        }
        Double attributeNumber = number(attribute);
        if (attributeNumber == null || attributeNumber < 1) {
            return null;
        }
        double value = Double.NaN;
        if (level != null) {
            Double parsed = number(level);
            if (parsed == null) {
                return null;
            }
            value = parsed;
        }
        double invested = Double.NaN;
        if (points != null) {
            Double parsed = number(points);
            if (parsed == null) {
                return null;
            }
            invested = parsed;
        }
        return new ItemLockRule(item.trim(), (int) (double) attributeNumber, value, invested);
    }

    public String itemId() {
        return itemId;
    }

    public int attributeId() {
        return attributeId;
    }

    public boolean hasValueRequirement() {
        return !Double.isNaN(requiredValue);
    }

    public boolean hasPointsRequirement() {
        return !Double.isNaN(requiredPoints);
    }

    public double requiredValue() {
        return requiredValue;
    }

    public double requiredPoints() {
        return requiredPoints;
    }

    /**
     * @param attributeValue the player's current attribute value ({@code attributes} in player variables)
     * @param investedPoints the points the player has put into the attribute ({@code attributePoints})
     */
    public boolean isMet(double attributeValue, double investedPoints) {
        boolean valueMet = !hasValueRequirement() || attributeValue + EPSILON >= requiredValue;
        boolean pointsMet = !hasPointsRequirement() || investedPoints + EPSILON >= requiredPoints;
        return valueMet && pointsMet;
    }

    /** "Agility 0.12", "8 Agility points", or both joined with "and". Numbers are exact, never rounded down. */
    public String describe(String attributeName) {
        String name = cleanName(attributeName);
        List<String> parts = new ArrayList<>(2);
        if (hasValueRequirement()) {
            parts.add(name + " " + format(requiredValue));
        }
        if (hasPointsRequirement()) {
            parts.add(format(requiredPoints) + " " + name + (Math.abs(requiredPoints - 1) < EPSILON ? " point" : " points"));
        }
        return String.join(" and ", parts);
    }

    /** 2.5 stays "2.5", 3.0 becomes "3", 0.135 stays "0.135". */
    public static String format(double number) {
        if (Double.isNaN(number) || Double.isInfinite(number)) {
            return String.valueOf(number);
        }
        String text = BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
        return "-0".equals(text) ? "0" : text;
    }

    /** Attribute display names are configured like "Agility : "; drop the trailing separator. */
    public static String cleanName(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceFirst("\\s*[:\\-|]+\\s*$", "").trim();
    }

    private static String between(String value, String start, String end) {
        int from = value.indexOf(start);
        if (from < 0) {
            return null;
        }
        from += start.length();
        int to = value.indexOf(end, from);
        if (to < 0) {
            return null;
        }
        return value.substring(from, to);
    }

    private static Double number(String text) {
        try {
            double parsed = Double.parseDouble(text.trim());
            return Double.isNaN(parsed) || Double.isInfinite(parsed) ? null : parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Rules grouped by item id, rebuilt only when the source list changes. */
    public static final class Index {
        private List<String> source = Collections.emptyList();
        private Map<String, List<ItemLockRule>> byItem = Collections.emptyMap();

        public synchronized Map<String, List<ItemLockRule>> get(List<String> entries) {
            List<String> current = entries == null ? Collections.emptyList() : entries;
            if (!current.equals(source)) {
                Map<String, List<ItemLockRule>> rebuilt = new HashMap<>();
                for (String entry : current) {
                    ItemLockRule rule = parse(entry);
                    if (rule != null) {
                        rebuilt.computeIfAbsent(rule.itemId(), key -> new ArrayList<>()).add(rule);
                    }
                }
                source = new ArrayList<>(current);
                byItem = rebuilt;
            }
            return byItem;
        }

        public List<ItemLockRule> rules(List<String> entries, String itemId) {
            List<ItemLockRule> rules = get(entries).get(itemId);
            return rules == null ? Collections.emptyList() : rules;
        }
    }
}
