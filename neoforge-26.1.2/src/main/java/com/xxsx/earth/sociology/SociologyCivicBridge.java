package com.xxsx.earth.sociology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.compat.ThirdPartyCompatSpec;
import com.xxsx.earth.core.sociology.CivicDecreeSpec;
import com.xxsx.earth.core.sociology.CivicGuildSpec;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SociologyCivicBridge {
    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

    private SociologyCivicBridge() {}

    public static void registerAll() {
        if (!REGISTERED.compareAndSet(false, true)) return;

        EarthCoreApi.sociology().registerGuild(new CivicGuildSpec(
                "earth_sociology:merchants_syndicate",
                "earth_sociology",
                "Merchants & Caravans Syndicate",
                "SOC",
                1.30,
                "Inter-settlement trade network governing fair prices and market dividends"
        ));
        EarthCoreApi.sociology().registerGuild(new CivicGuildSpec(
                "earth_sociology:civic_scholars_council",
                "earth_sociology",
                "Civic Scholars Council",
                "SOC",
                1.15,
                "Council coordinating interdisciplinary charters, lore archives, and public works"
        ));

        EarthCoreApi.sociology().registerDecree(new CivicDecreeSpec(
                "earth_sociology:grand_trade_fair",
                "earth_sociology",
                "Grand Trade Fair",
                1.25, 1.10, 20,
                "Stimulates merchant traffic, increasing prosperity gain and trade discounts"
        ));
        EarthCoreApi.sociology().registerDecree(new CivicDecreeSpec(
                "earth_sociology:sanctuary_civic_truce",
                "earth_sociology",
                "Sanctuary Civic Truce",
                1.15, 1.35, 15,
                "Reconciles rival guilds and pantheon tensions, boosting civic trust and peace"
        ));
        EarthCoreApi.sociology().registerDecree(new CivicDecreeSpec(
                "earth_sociology:artisan_patronage",
                "earth_sociology",
                "Artisan & Engineering Patronage",
                1.30, 1.05, 12,
                "Subsidizes Forging, Chemistry, and Engineering workshops within town limits"
        ));

        EarthCoreApi.thirdPartyCompat().register(new ThirdPartyCompatSpec(
                "earth_sociology:waystones_charter", "waystones", "earth_sociology",
                "settlement_network", "compat.earth_sociology.waystones",
                Set.of("charter_waystone_link", "trade_network")
        ));
        EarthCoreApi.thirdPartyCompat().register(new ThirdPartyCompatSpec(
                "earth_sociology:minecolonies_civic", "minecolonies", "earth_sociology",
                "colony_bridge", "compat.earth_sociology.minecolonies",
                Set.of("prosperity_sync", "guild_contracts")
        ));
    }
}
