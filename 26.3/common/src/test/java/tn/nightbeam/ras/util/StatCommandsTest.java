package tn.nightbeam.ras.util;

import java.util.List;

/** Plain-Java checks for stats that raise several attributes, and for vanilla XP conversion. */
public final class StatCommandsTest {
    private static int checks;

    public static void main(String[] args) {
        String health = "/attribute @s minecraft:max_health base set [param(1.0)]";
        String armor = "/attribute @s minecraft:armor base set [param(0.1)]";
        String effect = "/effect give @s minecraft:regeneration 1 0 true";

        check(StatCommands.isBaseSet(health) && StatCommands.isBaseSet("attribute @p armor base set 3"),
                "base set commands are recognised, with or without slash and namespace");
        check(!StatCommands.isBaseSet(effect) && !StatCommands.isBaseSet(null) && !StatCommands.isBaseSet(""),
                "other commands are not base sets");
        check("minecraft:armor".equals(StatCommands.baseSetAttribute(armor))
                && "armor".equals(StatCommands.baseSetAttribute("attribute @s armor base set [param(2)]")),
                "attribute id is read as typed");

        List<String> vitality = List.of(health, armor);
        check(StatCommands.mainBaseSetIndex(vitality) == 0, "first base set is the main one");
        check(StatCommands.mainBaseSetIndex(List.of(effect, armor, health)) == 1, "a leading effect is skipped");
        check(StatCommands.mainBaseSetIndex(List.of(effect)) == -1, "no base set, no main");

        // Vitality with init 20: health starts at 20, the extra armor starts at armor's default 0.
        double healthStart = StatCommands.startValue(vitality, 0, 20, 20);
        double armorStart = StatCommands.startValue(vitality, 1, 20, 0);
        check(healthStart == 20 && armorStart == 0, "second attribute starts at its own default");
        check(AttributeScaling.finalValue(armorStart, 0, 0.1) == 0, "0 points give no extra armor");
        check(Math.abs(AttributeScaling.finalValue(armorStart, 10, 0.1) - 1.0) < 1e-9, "10 points give +1 armor");
        check(StatCommands.startValue(vitality, 1, 20, Double.NaN) == 20, "unknown default keeps the old start");
        check(StatCommands.startValue(List.of(effect, health), 0, 5, 0) == 5, "non base set keeps init");
        check(StatCommands.startValue(List.of(health), 0, 20, 20) == 20, "single command unchanged");

        // Vanilla XP conversion.
        check(VanillaXpRules.converted(7, 1.0) == 7, "rate 1 gives the orb's value");
        check(VanillaXpRules.converted(10, 0.5) == 5, "rate scales");
        check(VanillaXpRules.converted(0, 1.0) == 0 && VanillaXpRules.converted(-3, 1.0) == 0, "empty orb gives 0");
        check(VanillaXpRules.converted(5, 0) == 0 && VanillaXpRules.converted(5, Double.NaN) == 0,
                "zero or broken rate gives 0");
        check(VanillaXpRules.counts(false, false) && !VanillaXpRules.counts(true, false)
                && VanillaXpRules.counts(true, true), "mob orbs count only when included");
        check("5".equals(VanillaXpRules.actionBarAmount(5.0)) && "2.5".equals(VanillaXpRules.actionBarAmount(2.5))
                && "0.33".equals(VanillaXpRules.actionBarAmount(1.0 / 3)), "action bar amounts read cleanly");

        System.out.println("StatCommandsTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
