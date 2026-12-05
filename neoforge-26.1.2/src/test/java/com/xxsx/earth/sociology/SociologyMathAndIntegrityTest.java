package com.xxsx.earth.sociology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SociologyMathAndIntegrityTest {

    @Test
    void settlementTiersAndDividendsAreSound() {
        assertEquals(SociologyMath.SettlementTier.OUTPOST, SociologyMath.classifyTier(20));
        assertEquals(SociologyMath.SettlementTier.VILLAGE, SociologyMath.classifyTier(400));
        assertEquals(SociologyMath.SettlementTier.METROPOLIS, SociologyMath.classifyTier(2500));
        assertTrue(SociologyMath.computeProsperityGain(5, 8, 1.25) > 100);
        assertTrue(SociologyMath.marketDividendEmeralds(1200, 80) >= 6);
    }

    @Test
    void bridgeRegistersGuildsAndDecrees() {
        SociologyCivicBridge.registerAll();
        assertTrue(EarthCoreApi.sociology().findGuild("earth_sociology:merchants_syndicate").isPresent());
        assertTrue(EarthCoreApi.sociology().findDecree("earth_sociology:grand_trade_fair").isPresent());
    }

    @Test
    void allBlockTexturesAreStrictly16x16() throws IOException {
        Path blockTexDir = Path.of("src/main/resources/assets/earth_sociology/textures/block");
        try (var stream = Files.list(blockTexDir)) {
            var pngs = stream.filter(p -> p.toString().endsWith(".png")).toList();
            assertTrue(pngs.size() >= 6, "Expected at least 6 block PNGs");
            for (Path p : pngs) {
                var img = ImageIO.read(p.toFile());
                assertEquals(16, img.getWidth(), "Block texture must be 16px wide: " + p);
                assertEquals(16, img.getHeight(), "Block texture must be 16px tall: " + p);
            }
        }
    }
}
