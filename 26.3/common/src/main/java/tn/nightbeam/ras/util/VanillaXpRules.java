package tn.nightbeam.ras.util;

/** The pure arithmetic of {@code vanilla_xp_conversion}: how much RPG XP one picked-up vanilla XP orb is worth. */
public final class VanillaXpRules {
    public static final double DEFAULT_RATE = 1.0;

    private VanillaXpRules() {
    }

    /** RPG XP for an orb worth {@code orbValue} vanilla XP; 0 when there is nothing to give. */
    public static double converted(int orbValue, double rate) {
        if (orbValue <= 0 || !Double.isFinite(rate) || rate <= 0) {
            return 0;
        }
        return orbValue * rate;
    }

    /** Whether an orb counts: orbs from mob deaths count only when the server asks for them. */
    public static boolean counts(boolean fromMobDeath, boolean includeMobKills) {
        return !fromMobDeath || includeMobKills;
    }

    /** "+5 VP" rather than "+5.0 VP"; fractions keep up to two decimals. */
    public static String actionBarAmount(double amount) {
        if (amount == Math.rint(amount)) {
            return Long.toString((long) amount);
        }
        String text = String.format(java.util.Locale.US, "%.2f", amount);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
