package com.xxsx.earth.sociology;

import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;

/**
 * Pure-Java civic economy & safety rules for Earth: Sociology v0.9.5:
 * - Replaces zero-maintenance permanent infinite auras with finite contract/treasury-funded upkeep.
 * - Real Market Stall settlement: every 2 completed trades generates 1 real Emerald dividend.
 * - Ally-safe targeting for Civic Rally Bell, Diplomatic Token, and Tier 3+ Charter defense.
 */
public final class SociologyEconomy {
    public static final int CHARTER_SEAL_UPKEEP_TICKS = 6000;   // 5 minutes
    public static final int GUILD_CONTRACT_UPKEEP_TICKS = 4800; // 4 minutes
    public static final int EMERALD_UPKEEP_TICKS = 6000;        // 5 minutes per treasury emerald
    public static final int PAPER_UPKEEP_TICKS = 1200;          // 1 minute per decree parchment
    public static final int MAX_UPKEEP_TICKS = 18000;           // 15 minutes cap
    public static final int TRADES_PER_DIVIDEND = 2;

    private SociologyEconomy() {}

    public record UpkeepStep(
            int remainingUpkeepTicks,
            int remainingTreasuryEmeralds,
            boolean auraActive,
            boolean consumedTreasuryEmerald
    ) {}

    public record TradeSettlement(
            int settledTrades,
            int dividendEarned,
            int newTreasuryEmeralds
    ) {}

    /**
     * Advances Town Charter Board upkeep. Requires tier >= 1 and a nearby player/villager audience.
     * If active upkeep runs dry, automatically draws 1 real Emerald from Treasury to fund the next cycle;
     * if Treasury is also empty, the aura cleanly shuts off (no infinite free buffs).
     */
    public static UpkeepStep tickCharterUpkeep(
            int currentUpkeepTicks,
            int treasuryEmeralds,
            int tier,
            boolean hasNearbyAudience,
            int stepTicks
    ) {
        int upkeep = Math.max(0, currentUpkeepTicks);
        int treasury = Math.max(0, treasuryEmeralds);
        int step = Math.max(1, stepTicks);

        if (tier < 1 || !hasNearbyAudience) {
            return new UpkeepStep(upkeep, treasury, false, false);
        }
        if (upkeep > 0) {
            return new UpkeepStep(Math.max(0, upkeep - step), treasury, true, false);
        }
        if (treasury >= 1) {
            int nextUpkeep = Math.max(0, EMERALD_UPKEEP_TICKS - step);
            return new UpkeepStep(nextUpkeep, treasury - 1, true, true);
        }
        return new UpkeepStep(0, 0, false, false);
    }

    /**
     * Advances Guild Counter decree upkeep. Requires >=1 nearby villager, a nearby player, and positive upkeep.
     * Zero upkeep => zero decree aura.
     */
    public static UpkeepStep tickGuildUpkeep(
            int currentUpkeepTicks,
            int nearbyVillagers,
            boolean hasNearbyPlayer,
            int stepTicks
    ) {
        int upkeep = Math.max(0, currentUpkeepTicks);
        int step = Math.max(1, stepTicks);
        if (nearbyVillagers < 1 || !hasNearbyPlayer || upkeep <= 0) {
            return new UpkeepStep(upkeep, 0, false, false);
        }
        return new UpkeepStep(Math.max(0, upkeep - step), 0, true, false);
    }

    /**
     * Settles one completed Market Stall trade order: every 2 trades credits +1 Emerald dividend
     * into the stall's real dividend treasury (capped at maxTreasury).
     */
    public static TradeSettlement settleMarketTrade(int previousTrades, int currentTreasury, int maxTreasury) {
        int nextTrades = Math.max(0, previousTrades) + 1;
        int treasury = Math.max(0, currentTreasury);
        int cap = Math.max(1, maxTreasury);
        int dividend = (nextTrades % TRADES_PER_DIVIDEND == 0 && treasury < cap) ? 1 : 0;
        return new TradeSettlement(nextTrades, dividend, Math.min(cap, treasury + dividend));
    }

    /**
     * Returns finite upkeep ticks granted by directly feeding an upkeep item into a Charter Board or Guild Counter.
     */
    public static int upkeepTicksForFundingItem(String itemId, StationKind kind) {
        if (itemId == null || itemId.isEmpty() || kind == StationKind.MARKET_STALL) {
            return 0;
        }
        if ("earth_sociology:charter_seal".equals(itemId) && kind == StationKind.TOWN_CHARTER_BOARD) {
            return CHARTER_SEAL_UPKEEP_TICKS;
        }
        if ("earth_sociology:guild_contract".equals(itemId)) {
            return GUILD_CONTRACT_UPKEEP_TICKS;
        }
        if ("minecraft:emerald".equals(itemId)) {
            return EMERALD_UPKEEP_TICKS;
        }
        if ("minecraft:paper".equals(itemId) && kind == StationKind.GUILD_COUNTER) {
            return PAPER_UPKEEP_TICKS;
        }
        return 0;
    }

    public static int addUpkeep(int currentTicks, int deltaTicks) {
        if (deltaTicks <= 0) return Math.max(0, currentTicks);
        return Math.min(MAX_UPKEEP_TICKS, Math.max(0, currentTicks) + deltaTicks);
    }

    /**
     * Strict ally-protection predicate for Civic Rally Bell, Diplomatic Token, and Town Defense auras.
     */
    public static boolean isSafeOffensiveTarget(
            boolean isMonster,
            boolean isVillager,
            boolean isIronGolem,
            boolean isTamed,
            boolean isPlayer
    ) {
        return isMonster && !isVillager && !isIronGolem && !isTamed && !isPlayer;
    }

    public static String formatUpkeepClock(int ticks) {
        int totalSec = Math.max(0, ticks / 20);
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        return String.format("%d:%02d", mins, secs);
    }
}
