package tn.nightbeam.ras.util;

import java.util.List;

/** Plain-Java checks for items_lock.json parsing, the value/points requirement and the tooltip text. */
public final class ItemLockRuleTest {
    private static int checks;

    public static void main(String[] args) {
        // Original [level] entries keep their meaning: the attribute value shown in the stats menu.
        ItemLockRule sword = ItemLockRule.parse(
                "[item]minecraft:diamond_sword[itemEnd][attribute]2[attributeEnd][level]3[levelEnd]");
        check(sword != null && sword.itemId().equals("minecraft:diamond_sword") && sword.attributeId() == 2,
                "default level entry parses");
        check(!sword.isMet(1.4, 2) && !sword.isMet(2.8, 9) && sword.isMet(3.0, 10), "level compares the value");
        check(!sword.hasPointsRequirement(), "level entry has no points requirement");

        // Ashen Legacy elytra lock written in movement-speed units: 8 Agility points = 0.1 + 8 * 0.0025.
        ItemLockRule elytra = ItemLockRule.parse(
                "[item]minecraft:elytra[itemEnd][attribute]5[attributeEnd][level]0.12[levelEnd]");
        check(!elytra.isMet(0.1 + 7 * 0.0025, 7) && elytra.isMet(0.1 + 8 * 0.0025, 8), "elytra unlocks at 8 points");
        ItemLockRule jetpack = ItemLockRule.parse(
                "[item]chronofall:jetpack[itemEnd][attribute]5[attributeEnd][level]0.135[levelEnd]");
        check(!jetpack.isMet(0.1 + 13 * 0.0025, 13) && jetpack.isMet(0.1 + 14 * 0.0025, 14),
                "jetpack unlocks at 14 points despite rounding");

        // New [points] entries compare invested points, so 10 Attack Speed points no longer means 10 attack speed.
        ItemLockRule bow = ItemLockRule.parse(
                "[item]mod:cursed_bow[itemEnd][attribute]3[attributeEnd][points]10[pointsEnd]");
        check(bow != null && bow.hasPointsRequirement() && !bow.hasValueRequirement(), "points entry parses");
        check(!bow.isMet(4.18, 9) && bow.isMet(4.2, 10), "points compares invested points, not the value");

        ItemLockRule both = ItemLockRule.parse(
                "[item]mod:x[itemEnd][attribute]6[attributeEnd][level]0.2[levelEnd][points]20[pointsEnd]");
        check(both.isMet(0.2, 20) && !both.isMet(0.19, 20) && !both.isMet(0.2, 19), "both tags need both");

        // Malformed entries are rejected instead of throwing.
        check(ItemLockRule.parse("[item]minecraft:diamond_pickaxe[itemEnd][level]12[levelEnd]") == null,
                "missing attribute rejected");
        check(ItemLockRule.parse("[item]minecraft:stick[itemEnd][attribute]2[attributeEnd]") == null,
                "missing requirement rejected");
        check(ItemLockRule.parse("[item]minecraft:stick[itemEnd][attribute]0[attributeEnd][level]1[levelEnd]") == null,
                "attribute 0 rejected");
        check(ItemLockRule.parse("[item]minecraft:stick[itemEnd][attribute]2[attributeEnd][level]abc[levelEnd]") == null,
                "bad number rejected");
        check(ItemLockRule.parse("[item] minecraft:stick [itemEnd][attribute] 2 [attributeEnd][level] 1 [levelEnd]")
                .itemId().equals("minecraft:stick"), "spaces trimmed");
        check(ItemLockRule.parse(null) == null, "null rejected");

        // Tooltip text shows the exact number.
        check(ItemLockRule.format(2.5).equals("2.5"), "2.5 is not rounded down");
        check(ItemLockRule.format(3.0).equals("3"), "3.0 shows as 3");
        check(ItemLockRule.format(0.135).equals("0.135"), "0.135 shown exactly");
        check(ItemLockRule.format(-0.0).equals("0"), "negative zero shows as 0");
        ItemLockRule half = ItemLockRule.parse("[item]a:b[itemEnd][attribute]2[attributeEnd][level]2.5[levelEnd]");
        check(half.describe("Attack Power : ").equals("Attack Power 2.5"), "level text: " + half.describe("Attack Power : "));
        check(bow.describe("Attack Speed").equals("10 Attack Speed points"), "points text: " + bow.describe("Attack Speed"));
        ItemLockRule one = ItemLockRule.parse("[item]a:b[itemEnd][attribute]2[attributeEnd][points]1[pointsEnd]");
        check(one.describe("Vitality").equals("1 Vitality point"), "singular point");
        check(both.describe("Fortitude").equals("Fortitude 0.2 and 20 Fortitude points"), "both text");
        check(ItemLockRule.cleanName("Agility : ").equals("Agility") && ItemLockRule.cleanName(null).isEmpty(),
                "display name cleaned");

        // Index groups by item and refreshes when the list changes.
        ItemLockRule.Index index = new ItemLockRule.Index();
        List<String> first = List.of(
                "[item]a:b[itemEnd][attribute]2[attributeEnd][level]3[levelEnd]",
                "[item]a:b[itemEnd][attribute]5[attributeEnd][points]4[pointsEnd]",
                "[item]broken[itemEnd]");
        check(index.rules(first, "a:b").size() == 2 && index.rules(first, "c:d").isEmpty(), "index groups rules");
        List<String> second = List.of("[item]c:d[itemEnd][attribute]2[attributeEnd][level]1[levelEnd]");
        check(index.rules(second, "a:b").isEmpty() && index.rules(second, "c:d").size() == 1, "index refreshes");
        check(index.rules(null, "c:d").isEmpty(), "null list is empty");

        System.out.println("PASS RAS item lock rules checks=" + checks);
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
