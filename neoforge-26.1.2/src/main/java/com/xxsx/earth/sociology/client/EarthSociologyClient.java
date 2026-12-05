package com.xxsx.earth.sociology.client;

import com.xxsx.earth.sociology.EarthSociology;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = EarthSociology.MODID, value = Dist.CLIENT)
public final class EarthSociologyClient {
    private EarthSociologyClient() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        String key = event.getItemStack().getItem().getDescriptionId();
        if (key.startsWith("item.earth_sociology.") || key.startsWith("block.earth_sociology.")) {
            event.getToolTip().add(Component.translatable("tooltip.earth_sociology.discipline").withStyle(ChatFormatting.GREEN));
        }
    }
}
