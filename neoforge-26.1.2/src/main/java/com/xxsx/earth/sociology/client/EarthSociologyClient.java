package com.xxsx.earth.sociology.client;

import com.xxsx.earth.sociology.EarthSociology;
import com.xxsx.earth.sociology.SociologyBlockEntities;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class EarthSociologyClient {
    private EarthSociologyClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EarthSociologyClient::registerMenuScreens);
        modBus.addListener(EarthSociologyClient::registerBlockEntityRenderers);
        NeoForge.EVENT_BUS.addListener(EarthSociologyClient::onTooltip);
    }

    private static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SociologyBlockEntities.TOWN_CHARTER_BE.get(), SociologyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(SociologyBlockEntities.GUILD_COUNTER_BE.get(), SociologyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(SociologyBlockEntities.MARKET_STALL_BE.get(), SociologyBlockEntityRenderer::new);
    }

    private static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(EarthSociology.SOCIOLOGY_STATION_MENU.get(), SociologyStationScreen::new);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        String key = event.getItemStack().getItem().getDescriptionId();
        if (key.startsWith("item.earth_sociology.") || key.startsWith("block.earth_sociology.")) {
            event.getToolTip().add(Component.translatable("tooltip.earth_sociology.discipline").withStyle(ChatFormatting.GOLD));
        }
        if (key.equals("block.earth_sociology.town_charter_board")) {
            event.getToolTip().add(Component.translatable("tooltip.earth_sociology.town_charter_board").withStyle(ChatFormatting.GRAY));
        } else if (key.equals("block.earth_sociology.guild_counter")) {
            event.getToolTip().add(Component.translatable("tooltip.earth_sociology.guild_counter").withStyle(ChatFormatting.GRAY));
        } else if (key.equals("block.earth_sociology.market_stall")) {
            event.getToolTip().add(Component.translatable("tooltip.earth_sociology.market_stall").withStyle(ChatFormatting.GRAY));
        }
    }
}
