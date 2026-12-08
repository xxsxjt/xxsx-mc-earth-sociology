package com.xxsx.earth.sociology.integration.jei;

import com.xxsx.earth.sociology.EarthSociology;
import com.xxsx.earth.sociology.SociologyBlocks;
import com.xxsx.earth.sociology.SociologyItems;
import com.xxsx.earth.sociology.SociologyRecipeCatalog;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class SociologyJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return EarthSociology.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new SociologyStationJeiCategory(guiHelper, StationKind.TOWN_CHARTER_BOARD, SociologyBlocks.TOWN_CHARTER_BOARD.get()),
                new SociologyStationJeiCategory(guiHelper, StationKind.GUILD_COUNTER, SociologyBlocks.GUILD_COUNTER.get()),
                new SociologyStationJeiCategory(guiHelper, StationKind.MARKET_STALL, SociologyBlocks.MARKET_STALL.get())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (StationKind kind : StationKind.values()) {
            registration.addRecipes(
                    SociologyStationJeiCategory.typeFor(kind),
                    SociologyRecipeCatalog.ordersFor(kind)
            );
        }
        registration.addItemStackInfo(
                new ItemStack(SociologyItems.CIVIC_LEDGER.get()),
                Component.translatable("jei.earth_sociology.info.civic_ledger").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(SociologyItems.GUILD_CONTRACT.get()),
                Component.translatable("jei.earth_sociology.info.guild_contract").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(SociologyItems.DIPLOMATIC_TOKEN.get()),
                Component.translatable("jei.earth_sociology.info.diplomatic_token").withStyle(ChatFormatting.YELLOW)
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(SociologyStationJeiCategory.CHARTER_TYPE, SociologyBlocks.TOWN_CHARTER_BOARD.get());
        registration.addCraftingStation(SociologyStationJeiCategory.GUILD_TYPE, SociologyBlocks.GUILD_COUNTER.get());
        registration.addCraftingStation(SociologyStationJeiCategory.MARKET_TYPE, SociologyBlocks.MARKET_STALL.get());
    }
}
