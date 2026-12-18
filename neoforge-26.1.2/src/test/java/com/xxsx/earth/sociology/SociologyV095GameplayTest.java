package com.xxsx.earth.sociology;

import static org.junit.jupiter.api.Assertions.*;

import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SociologyV095GameplayTest {

    @Test
    void zeroSpiDebugOutputAndZeroChatSpam() throws IOException {
        Path mainJava = Path.of("src/main/java");
        try (Stream<Path> s = Files.walk(mainJava)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".java")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                assertFalse(txt.contains("Sociology SPI"), "Developer SPI string forbidden in " + p);
                assertFalse(txt.contains("sendSystemMessage("), "Chat-wall sendSystemMessage forbidden in " + p);
            }
        }
        String zh = Files.readString(Path.of("src/main/resources/assets/earth_sociology/lang/zh_cn.json"), StandardCharsets.UTF_8);
        String en = Files.readString(Path.of("src/main/resources/assets/earth_sociology/lang/en_us.json"), StandardCharsets.UTF_8);
        assertFalse(en.contains("Sociology SPI"), "en_us.json must not expose Sociology SPI");
        assertFalse(zh.contains("社会学内核"), "zh_cn.json must not expose developer kernel text");
    }

    @Test
    void charterAndGuildAurasRequireFiniteUpkeepOrTreasury() {
        // Charter Board with 0 upkeep and 0 treasury grants NO free infinite aura
        SociologyEconomy.UpkeepStep dry = SociologyEconomy.tickCharterUpkeep(0, 0, 3, true, 20);
        assertFalse(dry.auraActive());
        assertFalse(dry.consumedTreasuryEmerald());

        // Charter Board with 0 upkeep but 2 treasury emeralds automatically spends 1 emerald to fund finite cycle
        SociologyEconomy.UpkeepStep funded = SociologyEconomy.tickCharterUpkeep(0, 2, 2, true, 20);
        assertTrue(funded.auraActive());
        assertTrue(funded.consumedTreasuryEmerald());
        assertEquals(1, funded.remainingTreasuryEmeralds());
        assertEquals(SociologyEconomy.EMERALD_UPKEEP_TICKS - 20, funded.remainingUpkeepTicks());

        // No nearby player -> does not burn upkeep
        SociologyEconomy.UpkeepStep idle = SociologyEconomy.tickCharterUpkeep(1000, 1, 2, false, 20);
        assertFalse(idle.auraActive());
        assertEquals(1000, idle.remainingUpkeepTicks());

        // Guild Counter with 0 upkeep grants NO buff even with villagers nearby
        assertFalse(SociologyEconomy.tickGuildUpkeep(0, 3, true, 20).auraActive());
        // Guild Counter with active upkeep ticks down cleanly
        SociologyEconomy.UpkeepStep guildOn = SociologyEconomy.tickGuildUpkeep(200, 2, true, 20);
        assertTrue(guildOn.auraActive());
        assertEquals(180, guildOn.remainingUpkeepTicks());
    }

    @Test
    void marketStallCreditsOneEmeraldDividendEveryTwoRealTrades() {
        SociologyEconomy.TradeSettlement t1 = SociologyEconomy.settleMarketTrade(0, 0, 999);
        assertEquals(1, t1.settledTrades());
        assertEquals(0, t1.dividendEarned());
        assertEquals(0, t1.newTreasuryEmeralds());

        SociologyEconomy.TradeSettlement t2 = SociologyEconomy.settleMarketTrade(t1.settledTrades(), t1.newTreasuryEmeralds(), 999);
        assertEquals(2, t2.settledTrades());
        assertEquals(1, t2.dividendEarned());
        assertEquals(1, t2.newTreasuryEmeralds());

        SociologyEconomy.TradeSettlement t3 = SociologyEconomy.settleMarketTrade(t2.settledTrades(), t2.newTreasuryEmeralds(), 999);
        assertEquals(3, t3.settledTrades());
        assertEquals(0, t3.dividendEarned());
        assertEquals(1, t3.newTreasuryEmeralds());

        SociologyEconomy.TradeSettlement t4 = SociologyEconomy.settleMarketTrade(t3.settledTrades(), t3.newTreasuryEmeralds(), 999);
        assertEquals(4, t4.settledTrades());
        assertEquals(1, t4.dividendEarned());
        assertEquals(2, t4.newTreasuryEmeralds());

        // Respects treasury cap
        SociologyEconomy.TradeSettlement capped = SociologyEconomy.settleMarketTrade(1, 999, 999);
        assertEquals(0, capped.dividendEarned());
        assertEquals(999, capped.newTreasuryEmeralds());
    }

    @Test
    void allySafeTargetingBlocksFriendlyFire() {
        assertTrue(SociologyEconomy.isSafeOffensiveTarget(true, false, false, false, false));
        assertFalse(SociologyEconomy.isSafeOffensiveTarget(false, true, false, false, false));
        assertFalse(SociologyEconomy.isSafeOffensiveTarget(false, false, true, false, false));
        assertFalse(SociologyEconomy.isSafeOffensiveTarget(true, false, false, true, false));
        assertFalse(SociologyEconomy.isSafeOffensiveTarget(true, false, false, false, true));
        assertEquals(SociologyEconomy.PAPER_UPKEEP_TICKS,
                SociologyEconomy.upkeepTicksForFundingItem("minecraft:paper", StationKind.GUILD_COUNTER));
        assertEquals(0,
                SociologyEconomy.upkeepTicksForFundingItem("minecraft:paper", StationKind.MARKET_STALL));
    }

    @Test
    void stationsEnforceHopperFilterDirectFeedAllySafeBellAndVisualGuide() throws IOException {
        String be = Files.readString(Path.of("src/main/java/com/xxsx/earth/sociology/SociologyBlockEntities.java"), StandardCharsets.UTF_8);
        assertTrue(be.contains("implements WorldlyContainer"), "Stations must implement WorldlyContainer");
        assertTrue(be.contains("&& canPlaceItem(index, stack)"), "Hopper insertion must enforce canPlaceItem");
        assertTrue(be.contains("tryDirectFeed("), "Stations must support physical direct feeding");
        assertTrue(be.contains("SociologyEconomy.settleMarketTrade("), "Market Stall must settle real 2-trade dividends");

        String blocks = Files.readString(Path.of("src/main/java/com/xxsx/earth/sociology/SociologyBlocks.java"), StandardCharsets.UTF_8);
        assertTrue(blocks.contains("be.tryDirectFeed("), "Blocks must wire direct feeding");
        assertTrue(blocks.contains("isSafeHostileTarget("), "Rally Bell must enforce ally-safe targeting");
        assertTrue(blocks.contains("TamableAnimal"), "Rally Bell must protect tamed pets");

        String screen = Files.readString(Path.of("src/main/java/com/xxsx/earth/sociology/client/SociologyStationScreen.java"), StandardCharsets.UTF_8);
        assertTrue(screen.contains("Component.literal(\"?\")"), "Screen must expose [?] visual guide toggle");
        assertTrue(screen.contains("SociologyRecipeCatalog.ordersFor("), "Screen must render station orders");
        assertTrue(screen.contains("tooltip.earth_sociology.slot_primary"), "Screen must provide empty-slot tooltips");
    }

    @Test
    void githubActionsWorkflowExistsAndVerifiesEarthCoreBeta() throws IOException {
        Path wfPath = Path.of("../.github/workflows/build.yml");
        assertTrue(Files.exists(wfPath), ".github/workflows/build.yml must exist");
        String wf = Files.readString(wfPath, StandardCharsets.UTF_8);
        assertTrue(wf.contains("v0.7.4-neoforge26.1.2"));
        assertTrue(wf.contains("earth-core-neoforge-26.1.2-beta.jar"));
        assertTrue(wf.contains("sha256sum -c"));
        assertTrue(wf.contains("gradle check build"));
    }
}
