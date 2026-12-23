package com.xxsx.earth.sociology;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class SociologyV097RegressionTest {
    private static Path moduleRoot() {
        Path p = Path.of("").toAbsolutePath();
        return Files.exists(p.resolve("src/main/java")) ? p : p.resolve("neoforge-26.1.2");
    }

    @Test
    void diplomaticSealCachesCooldownItemBeforeShrinkToAvoidAirCooldown() throws IOException {
        String src = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/sociology/SociologyItems.java"),
                StandardCharsets.UTF_8);
        int cacheIdx = src.indexOf("ItemStack cooldownItem = stack.copyWithCount(1);");
        int shrinkIdx = src.indexOf("stack.shrink(1);");
        int cooldownIdx = src.indexOf("player.getCooldowns().addCooldown(cooldownItem, 40);");
        assertTrue(cacheIdx > 0, "DiplomaticSealItem must cache cooldownItem via copyWithCount(1)");
        assertTrue(shrinkIdx > cacheIdx, "cooldownItem must be cached before stack.shrink(1)");
        assertTrue(cooldownIdx > shrinkIdx, "addCooldown must use cached cooldownItem instead of emptied stack");
        assertFalse(src.contains("addCooldown(stack, 40)"),
                "Must not pass shrunk stack directly to addCooldown()");
    }

    @Test
    void bothStatusOutputFullEarlyReturnsFlushDirtyState() throws IOException {
        String be = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/sociology/SociologyBlockEntities.java"),
                StandardCharsets.UTF_8);
        int treasuryCheck = be.indexOf("treasuryEmeralds + order.treasuryDelta() > 999");
        int outputCheck = be.indexOf("!canFitOutput(SLOT_OUT_0, out0)");
        int progressInc = be.indexOf("maxProgress = order.processTicks();");
        assertTrue(treasuryCheck > 0 && outputCheck > treasuryCheck && progressInc > outputCheck);

        String treasuryBranch = be.substring(treasuryCheck, outputCheck);
        String outputBranch = be.substring(outputCheck, progressInc);
        assertTrue(treasuryBranch.contains("statusCode = STATUS_OUTPUT_FULL;"));
        assertTrue(treasuryBranch.contains("if (dirty) setChanged();"),
                "Treasury cap STATUS_OUTPUT_FULL early return must flush dirty state");
        assertTrue(outputBranch.contains("statusCode = STATUS_OUTPUT_FULL;"));
        assertTrue(outputBranch.contains("if (dirty) setChanged();"),
                "Output slot full STATUS_OUTPUT_FULL early return must flush dirty state");
    }

    @Test
    void recipeCatalogRejectsNullEmptyAndInvalidSlots() {
        assertTrue(SociologyRecipeCatalog.findMatch(StationKind.TOWN_CHARTER_BOARD, null, 1, "", 0).isEmpty());
        assertTrue(SociologyRecipeCatalog.findMatch(StationKind.MARKET_STALL, "", 1, "", 0).isEmpty());
        assertFalse(SociologyRecipeCatalog.acceptsSlot(StationKind.TOWN_CHARTER_BOARD, 2, "minecraft:paper"));
        assertFalse(SociologyRecipeCatalog.acceptsSlot(StationKind.GUILD_COUNTER, 0, ""));
        assertFalse(SociologyRecipeCatalog.acceptsSlot(StationKind.MARKET_STALL, 1, null));
    }

    @Test
    void settlementTierAndDividendMathBoundariesAreMonotonic() {
        assertEquals(0, SociologyMath.tierIndexForProsperity(0));
        assertTrue(SociologyMath.tierIndexForProsperity(500) >= SociologyMath.tierIndexForProsperity(100));
        assertTrue(SociologyMath.treasuryDividendForTier(3) >= SociologyMath.treasuryDividendForTier(0));
    }
}
