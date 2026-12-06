package com.xxsx.earth.sociology;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SociologyStage8Test {
    @Test
    void prosperityMapsMonotonicallyToSettlementTiersAndDividends() {
        assertEquals(0, SociologyMath.tierIndexForProsperity(0));
        assertEquals(1, SociologyMath.tierIndexForProsperity(25));
        assertEquals(2, SociologyMath.tierIndexForProsperity(50));
        assertEquals(3, SociologyMath.tierIndexForProsperity(90));
        assertEquals(4, SociologyMath.tierIndexForProsperity(150));
        assertTrue(SociologyMath.treasuryDividendForTier(4) > SociologyMath.treasuryDividendForTier(0));
    }
}
