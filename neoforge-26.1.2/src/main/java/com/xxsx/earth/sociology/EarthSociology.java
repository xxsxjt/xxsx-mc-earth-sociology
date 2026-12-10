package com.xxsx.earth.sociology;

import com.mojang.brigadier.Command;
import com.mojang.logging.LogUtils;
import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.sociology.client.EarthSociologyClient;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(EarthSociology.MODID)
public final class EarthSociology {
    public static final String MODID = "earth_sociology";
    public static final String VERSION = "0.6.4";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<SociologyStationMenu>> SOCIOLOGY_STATION_MENU =
            MENUS.register("sociology_station", () -> IMenuTypeExtension.create(SociologyStationMenu::new));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    public EarthSociology(IEventBus modBus) {
        SociologyBlocks.BLOCKS.register(modBus);
        SociologyBlockEntities.BLOCK_ENTITY_TYPES.register(modBus);
        SociologyItems.ITEMS.register(modBus);
        SociologyItems.TABS.register(modBus);
        MENUS.register(modBus);
        SociologyCivicBridge.registerAll();

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            EarthSociologyClient.register(modBus);
        }

        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        LOGGER.info("[earth_sociology] loaded v{} ({} civic orders, {} guilds, {} decrees)",
                VERSION,
                SociologyRecipeCatalog.all().size(),
                EarthCoreApi.sociology().allGuilds().size(),
                EarthCoreApi.sociology().allDecrees().size());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("sociology")
                        .then(Commands.literal("status").executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[Earth: Sociology v" + VERSION + "] Catalog orders=" + SociologyRecipeCatalog.all().size()
                                            + ", Guilds=" + EarthCoreApi.sociology().allGuilds().size()
                                            + ", Decrees=" + EarthCoreApi.sociology().allDecrees().size()
                                            + " | Vanilla+ GUI stations: town_charter_board, guild_counter, market_stall"), false);
                            return Command.SINGLE_SUCCESS;
                        }))
        );
    }
}
