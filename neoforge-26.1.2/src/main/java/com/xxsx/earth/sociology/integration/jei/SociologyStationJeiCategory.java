package com.xxsx.earth.sociology.integration.jei;

import com.xxsx.earth.sociology.EarthSociology;
import com.xxsx.earth.sociology.SociologyBlockEntities;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.CivicOrder;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class SociologyStationJeiCategory implements IRecipeCategory<CivicOrder> {
    public static final IRecipeType<CivicOrder> CHARTER_TYPE =
            IRecipeType.create(EarthSociology.MODID, "town_charter_board", CivicOrder.class);
    public static final IRecipeType<CivicOrder> GUILD_TYPE =
            IRecipeType.create(EarthSociology.MODID, "guild_counter", CivicOrder.class);
    public static final IRecipeType<CivicOrder> MARKET_TYPE =
            IRecipeType.create(EarthSociology.MODID, "market_stall", CivicOrder.class);

    private final StationKind kind;
    private final IRecipeType<CivicOrder> recipeType;
    private final IDrawableStatic background;
    private final IDrawable icon;
    private final ItemStack stationStack;

    public SociologyStationJeiCategory(IGuiHelper guiHelper, StationKind kind, ItemLike stationBlock) {
        this.kind = kind;
        this.recipeType = typeFor(kind);
        this.background = guiHelper.createBlankDrawable(168, 66);
        this.icon = guiHelper.createDrawableItemLike(stationBlock);
        this.stationStack = new ItemStack(stationBlock);
    }

    public static IRecipeType<CivicOrder> typeFor(StationKind kind) {
        return switch (kind) {
            case TOWN_CHARTER_BOARD -> CHARTER_TYPE;
            case GUILD_COUNTER -> GUILD_TYPE;
            case MARKET_STALL -> MARKET_TYPE;
        };
    }

    @Override public IRecipeType<CivicOrder> getRecipeType() { return recipeType; }
    @Override public Component getTitle() { return Component.translatable(kind.jeiCategoryKey()); }
    @Override public int getWidth() { return background.getWidth(); }
    @Override public int getHeight() { return background.getHeight(); }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CivicOrder order, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 18)
                .add(SociologyBlockEntities.stackForId(order.primaryId(), order.primaryCount()))
                .setStandardSlotBackground();
        if (order.requiresSecondary()) {
            builder.addSlot(RecipeIngredientRole.INPUT, 34, 18)
                    .add(SociologyBlockEntities.stackForId(order.secondaryId(), order.secondaryCount()))
                    .setStandardSlotBackground();
        }
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 68, 18)
                .add(stationStack)
                .setStandardSlotBackground();
        if (order.hasPrimaryOutput()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 114, 18)
                    .add(SociologyBlockEntities.stackForId(order.out0Id(), order.out0Count()))
                    .setOutputSlotBackground();
        }
        if (order.hasSecondaryOutput()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 142, 18)
                    .add(SociologyBlockEntities.stackForId(order.out1Id(), order.out1Count()))
                    .setStandardSlotBackground();
        }
    }

    @Override
    public void draw(CivicOrder order, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        String header = Component.translatable(kind.titleKey()).getString()
                + (order.minVillagers() > 0 ? " · >=" + order.minVillagers() + " Villager" : "");
        g.text(font, header, 4, 3, 0xFFFFD878);
        if (order.requiresSecondary()) g.text(font, "+", 25, 23, 0xFFE8DFAF);
        g.text(font, "@", 56, 23, 0xFFAAD8FF);
        g.text(font, "->", 94, 23, 0xFFFFD98A);

        String note = Component.translatable(order.noteKey()).getString();
        if (font.width(note) > 160) note = font.plainSubstrByWidth(note, 156) + "...";
        g.text(font, note, 4, 48, 0xFFE6E6E6);
    }
}
