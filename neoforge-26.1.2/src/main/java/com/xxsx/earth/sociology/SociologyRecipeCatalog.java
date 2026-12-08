package com.xxsx.earth.sociology;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Single source of truth for all Earth: Sociology v0.4.0 civic, guild, and market processes.
 * Pure Java (zero MC runtime dependency) powering BlockEntities, JEI categories, and JUnit §7 gates.
 */
public final class SociologyRecipeCatalog {
    public enum StationKind {
        TOWN_CHARTER_BOARD("earth_sociology:town_charter_board", "block.earth_sociology.town_charter_board", "jei.earth_sociology.category.town_charter", 40),
        GUILD_COUNTER("earth_sociology:guild_counter", "block.earth_sociology.guild_counter", "jei.earth_sociology.category.guild_counter", 60),
        MARKET_STALL("earth_sociology:market_stall", "block.earth_sociology.market_stall", "jei.earth_sociology.category.market_stall", 50);

        private final String blockId;
        private final String titleKey;
        private final String jeiCategoryKey;
        private final int defaultTicks;

        StationKind(String blockId, String titleKey, String jeiCategoryKey, int defaultTicks) {
            this.blockId = blockId;
            this.titleKey = titleKey;
            this.jeiCategoryKey = jeiCategoryKey;
            this.defaultTicks = defaultTicks;
        }

        public String blockId() { return blockId; }
        public String titleKey() { return titleKey; }
        public String jeiCategoryKey() { return jeiCategoryKey; }
        public int defaultTicks() { return defaultTicks; }
    }

    public record CivicOrder(
            String id,
            StationKind kind,
            String primaryId,
            int primaryCount,
            String secondaryId,
            int secondaryCount,
            int minVillagers,
            int prosperityGain,
            int treasuryDelta,
            boolean logsContract,
            String out0Id,
            int out0Count,
            String out1Id,
            int out1Count,
            int processTicks,
            String loreNodeId,
            String noteKey
    ) {
        public boolean requiresSecondary() {
            return secondaryId != null && !secondaryId.isEmpty() && secondaryCount > 0;
        }

        public boolean hasPrimaryOutput() {
            return out0Id != null && !out0Id.isEmpty() && out0Count > 0;
        }

        public boolean hasSecondaryOutput() {
            return out1Id != null && !out1Id.isEmpty() && out1Count > 0;
        }
    }

    private static final List<CivicOrder> ORDERS = List.of(
            // === Town Charter Board: prosperity advancement, contract filing & real emerald treasury ===
            new CivicOrder(
                    "charter_proclaim_seal", StationKind.TOWN_CHARTER_BOARD,
                    "earth_sociology:charter_seal", 1, "", 0,
                    0, 25, 0, false,
                    "minecraft:paper", 1, "", 0, 35,
                    "earth_sociology:soc_town_charter", "jei.earth_sociology.note.charter_seal"),
            new CivicOrder(
                    "charter_file_contract", StationKind.TOWN_CHARTER_BOARD,
                    "earth_sociology:guild_contract", 1, "", 0,
                    0, 15, 0, true,
                    "minecraft:paper", 1, "", 0, 40,
                    "earth_sociology:soc_metropolis", "jei.earth_sociology.note.charter_contract"),
            new CivicOrder(
                    "charter_deposit_emerald", StationKind.TOWN_CHARTER_BOARD,
                    "minecraft:emerald", 1, "", 0,
                    0, 0, 1, false,
                    "", 0, "", 0, 10,
                    "earth_sociology:soc_town_charter", "jei.earth_sociology.note.charter_treasury"),

            // === Guild Counter: requires >= 1 nearby villager; exclusive source of Guild Contract & Diplomatic Token ===
            new CivicOrder(
                    "guild_smiths_iron", StationKind.GUILD_COUNTER,
                    "minecraft:iron_ingot", 8, "", 0,
                    1, 0, 0, false,
                    "earth_sociology:guild_contract", 1, "", 0, 60,
                    "earth_sociology:soc_guild_contracts", "jei.earth_sociology.note.guild_iron"),
            new CivicOrder(
                    "guild_artificers_copper", StationKind.GUILD_COUNTER,
                    "minecraft:copper_ingot", 8, "", 0,
                    1, 0, 0, false,
                    "earth_sociology:guild_contract", 1, "", 0, 60,
                    "earth_sociology:soc_guild_contracts", "jei.earth_sociology.note.guild_copper"),
            new CivicOrder(
                    "guild_bakers_bread", StationKind.GUILD_COUNTER,
                    "minecraft:bread", 8, "", 0,
                    1, 0, 0, false,
                    "earth_sociology:guild_contract", 1, "", 0, 50,
                    "earth_sociology:soc_guild_contracts", "jei.earth_sociology.note.guild_bread"),
            new CivicOrder(
                    "guild_scholars_books", StationKind.GUILD_COUNTER,
                    "minecraft:book", 4, "", 0,
                    1, 0, 0, false,
                    "earth_sociology:guild_contract", 1, "", 0, 55,
                    "earth_sociology:soc_guild_contracts", "jei.earth_sociology.note.guild_books"),
            new CivicOrder(
                    "guild_diplomatic_token", StationKind.GUILD_COUNTER,
                    "earth_sociology:guild_contract", 1, "minecraft:emerald", 1,
                    1, 0, 0, false,
                    "earth_sociology:diplomatic_token", 1, "", 0, 60,
                    "earth_sociology:soc_diplomacy", "jei.earth_sociology.note.guild_diplomacy"),

            // === Market Stall: requires nearby villagers; real physical trade without conjured money ===
            new CivicOrder(
                    "market_civic_supplies", StationKind.MARKET_STALL,
                    "minecraft:emerald", 1, "", 0,
                    1, 0, 0, false,
                    "minecraft:bread", 4, "minecraft:torch", 8, 40,
                    "earth_sociology:soc_market_dividends", "jei.earth_sociology.note.market_supplies"),
            new CivicOrder(
                    "market_caravan_iron", StationKind.MARKET_STALL,
                    "earth_sociology:diplomatic_token", 1, "minecraft:emerald", 1,
                    2, 0, 0, false,
                    "minecraft:iron_ingot", 6, "minecraft:book", 2, 55,
                    "earth_sociology:soc_market_dividends", "jei.earth_sociology.note.market_caravan"),
            new CivicOrder(
                    "market_contract_settlement", StationKind.MARKET_STALL,
                    "earth_sociology:guild_contract", 1, "", 0,
                    2, 0, 0, false,
                    "minecraft:emerald", 2, "minecraft:paper", 4, 55,
                    "earth_sociology:soc_market_dividends", "jei.earth_sociology.note.market_settlement")
    );

    private SociologyRecipeCatalog() {}

    public static List<CivicOrder> all() {
        return ORDERS;
    }

    public static List<CivicOrder> ordersFor(StationKind kind) {
        return ORDERS.stream().filter(o -> o.kind() == kind).toList();
    }

    public static Optional<CivicOrder> findMatch(StationKind kind, String primaryId, int primaryQty, String secondaryId, int secondaryQty) {
        if (primaryId == null || primaryId.isEmpty() || primaryQty <= 0) return Optional.empty();
        String sId = secondaryId == null ? "" : secondaryId;
        for (CivicOrder o : ORDERS) {
            if (o.kind() != kind) continue;
            if (!o.primaryId().equals(primaryId) || primaryQty < o.primaryCount()) continue;
            if (o.requiresSecondary()) {
                if (!o.secondaryId().equals(sId) || secondaryQty < o.secondaryCount()) continue;
            }
            return Optional.of(o);
        }
        return Optional.empty();
    }

    public static boolean acceptsSlot(StationKind kind, int slot, String itemId) {
        if (itemId == null || itemId.isEmpty()) return false;
        if (slot == 0) {
            return ORDERS.stream().anyMatch(o -> o.kind() == kind && itemId.equals(o.primaryId()));
        }
        if (slot == 1) {
            return ORDERS.stream().anyMatch(o -> o.kind() == kind && itemId.equals(o.secondaryId()));
        }
        return false;
    }

    public static Set<String> allModOutputItemIds() {
        Set<String> out = new LinkedHashSet<>();
        for (CivicOrder o : ORDERS) {
            if (o.hasPrimaryOutput() && o.out0Id().startsWith("earth_sociology:")) out.add(o.out0Id());
            if (o.hasSecondaryOutput() && o.out1Id().startsWith("earth_sociology:")) out.add(o.out1Id());
        }
        return out;
    }

    public static Map<String, String> loreNodeByOutput() {
        Map<String, String> map = new LinkedHashMap<>();
        for (CivicOrder o : ORDERS) {
            if (o.hasPrimaryOutput() && o.out0Id().startsWith("earth_sociology:")) {
                map.putIfAbsent(o.out0Id(), o.loreNodeId());
            }
            if (o.hasSecondaryOutput() && o.out1Id().startsWith("earth_sociology:")) {
                map.putIfAbsent(o.out1Id(), o.loreNodeId());
            }
        }
        return map;
    }
}
