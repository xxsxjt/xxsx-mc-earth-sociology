package com.xxsx.earth.sociology;

/**
 * Pure settlement prosperity, civic tier, tax equilibrium, and guild contract payout math.
 */
public final class SociologyMath {
    private SociologyMath() {}

    public enum SettlementTier {
        OUTPOST, HAMLET, VILLAGE, CHARTER_TOWN, METROPOLIS
    }

    public static SettlementTier classifyTier(int prosperityPoints) {
        if (prosperityPoints >= 2000) return SettlementTier.METROPOLIS;
        if (prosperityPoints >= 900) return SettlementTier.CHARTER_TOWN;
        if (prosperityPoints >= 350) return SettlementTier.VILLAGE;
        if (prosperityPoints >= 100) return SettlementTier.HAMLET;
        return SettlementTier.OUTPOST;
    }

    /**
     * Calculates net prosperity growth from active guilds, nearby villagers, and decree bonus.
     */
    public static int computeProsperityGain(int activeGuildCount, int nearbyVillagers, double decreeMultiplier) {
        double base = 15.0 + activeGuildCount * 8.0 + Math.min(20, nearbyVillagers) * 4.5;
        return (int) Math.round(base * Math.max(0.5, decreeMultiplier));
    }

    /**
     * Calculates emerald dividend paid by a Market Stall based on settlement prosperity tier.
     */
    public static int marketDividendEmeralds(int prosperityPoints, int trustLevel) {
        int tierBonus = classifyTier(prosperityPoints).ordinal() + 1;
        int trustBonus = Math.min(4, Math.max(0, trustLevel / 25));
        return Math.min(12, tierBonus + trustBonus);
    }
}
