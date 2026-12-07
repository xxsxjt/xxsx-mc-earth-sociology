package com.xxsx.earth.sociology;

import com.mojang.brigadier.Command;
import com.mojang.logging.LogUtils;
import com.xxsx.earth.core.api.v1.EarthCoreApi;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(EarthSociology.MODID)
public final class EarthSociology {
    public static final String MODID = "earth_sociology";
    public static final String VERSION = "0.3.0";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EarthSociology(IEventBus modBus) {
        SociologyBlocks.BLOCKS.register(modBus);
        SociologyBlockEntities.BLOCK_ENTITY_TYPES.register(modBus);
        SociologyItems.ITEMS.register(modBus);
        SociologyItems.TABS.register(modBus);
        SociologyCivicBridge.registerAll();

        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        LOGGER.info("[earth_sociology] loaded v{} ({} civic guilds, {} decrees)",
                VERSION,
                EarthCoreApi.sociology().allGuilds().size(),
                EarthCoreApi.sociology().allDecrees().size());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("sociology")
                        .then(Commands.literal("status").executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[Earth: Sociology v" + VERSION + "] Guilds=" + EarthCoreApi.sociology().allGuilds().size()
                                            + ", Decrees=" + EarthCoreApi.sociology().allDecrees().size()
                                            + " | Blocks: town_charter_board, guild_counter, market_stall"), false);
                            return Command.SINGLE_SUCCESS;
                        }))
        );
    }
}
