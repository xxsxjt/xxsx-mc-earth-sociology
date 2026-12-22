package com.xxsx.earth.sociology.client;

import com.xxsx.earth.sociology.EarthSociology;
import com.xxsx.earth.sociology.SociologyBlockEntities;
import com.xxsx.earth.sociology.SociologyEconomy;
import com.xxsx.earth.sociology.SociologyMath;
import com.xxsx.earth.sociology.SociologyRecipeCatalog;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.CivicOrder;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import com.xxsx.earth.sociology.SociologyStationMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

/**
 * Vanilla+ 256x256 Parchment & Oak GUI screen for Town Charter Board, Guild Counter, and Market Stall.
 * v0.9.5: Adds click-to-toggle [?] paginated 16x16 visual icon order book, empty-slot tooltips,
 * finite upkeep timer, and Market Stall trade dividend readout & withdrawal.
 */
@IPNPlayerSideOnly
public final class SociologyStationScreen extends AbstractContainerScreen<SociologyStationMenu> {
    private static final Identifier GUI_TEX = EarthSociology.id("textures/gui/sociology_station_gui.png");
    private static final int ATLAS_SIZE = 256;
    private static final int INK_TITLE = 0xFF3A2B18;
    private static final int INK_OK = 0xFF1F6E4A;
    private static final int INK_WARN = 0xFF9E3828;
    private static final int INK_MUTED = 0xFF6B5A44;
    private static final int GUIDE_W = 142;
    private static final int GUIDE_H = 152;
    private static final int PER_PAGE = 3;

    private Button withdrawBtn;
    private Button prevBtn;
    private Button nextBtn;
    private boolean showGuide = false;
    private int guidePage = 0;

    public SociologyStationScreen(SociologyStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 73;
    }

    @Override
    protected void init() {
        super.init();
        if (this.menu.kind() == StationKind.TOWN_CHARTER_BOARD || this.menu.kind() == StationKind.MARKET_STALL) {
            this.withdrawBtn = this.addRenderableWidget(
                    Button.builder(Component.translatable("screen.earth_sociology.button.withdraw"), b -> {
                        if (this.minecraft != null && this.minecraft.gameMode != null) {
                            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, SociologyStationMenu.BUTTON_WITHDRAW_TREASURY);
                        }
                    }).bounds(this.leftPos + 112, this.topPos + 50, 56, 13).build()
            );
        }

        // Click-to-toggle [?] 16x16 visual icon order guide (never auto-pops up)
        this.addRenderableWidget(Button.builder(Component.literal("?"), b -> {
            this.showGuide = !this.showGuide;
            updateGuideButtons();
        }).bounds(this.leftPos + this.imageWidth - 20, this.topPos + 3, 16, 16)
                .tooltip(Tooltip.create(Component.translatable("screen.earth_sociology.guide.title")))
                .build());

        int gx = guidePanelX();
        int gy = this.topPos + 6;
        this.prevBtn = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            if (this.guidePage > 0) {
                this.guidePage--;
                updateGuideButtons();
            }
        }).bounds(gx + 8, gy + GUIDE_H - 22, 18, 14).build());
        this.nextBtn = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            int maxPage = Math.max(0, (SociologyRecipeCatalog.ordersFor(this.menu.kind()).size() - 1) / PER_PAGE);
            if (this.guidePage < maxPage) {
                this.guidePage++;
                updateGuideButtons();
            }
        }).bounds(gx + GUIDE_W - 26, gy + GUIDE_H - 22, 18, 14).build());
        updateGuideButtons();
    }

    private int guidePanelX() {
        int rightX = this.leftPos + this.imageWidth + 4;
        if (rightX + GUIDE_W <= this.width - 4) {
            return rightX;
        }
        return Math.max(4, this.leftPos - GUIDE_W - 4);
    }

    private void updateGuideButtons() {
        List<CivicOrder> orders = SociologyRecipeCatalog.ordersFor(this.menu.kind());
        int totalPages = Math.max(1, (orders.size() + PER_PAGE - 1) / PER_PAGE);
        if (this.prevBtn != null) {
            this.prevBtn.visible = this.showGuide;
            this.prevBtn.active = this.showGuide && this.guidePage > 0;
            this.prevBtn.setPosition(guidePanelX() + 8, this.topPos + 6 + GUIDE_H - 22);
        }
        if (this.nextBtn != null) {
            this.nextBtn.visible = this.showGuide;
            this.nextBtn.active = this.showGuide && this.guidePage < totalPages - 1;
            this.nextBtn.setPosition(guidePanelX() + GUIDE_W - 26, this.topPos + 6 + GUIDE_H - 22);
        }
    }

    private static ItemStack resolveStack(String id, int count) {
        if (id == null || id.isEmpty() || count <= 0) return ItemStack.EMPTY;
        Identifier parsed = Identifier.tryParse(id);
        if (parsed == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.getValue(parsed);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = this.leftPos;
        int y = this.topPos;
        g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, ATLAS_SIZE, ATLAS_SIZE);

        if (!this.menu.getSlot(SociologyBlockEntities.SLOT_PRIMARY).hasItem()) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 24, y + 28, 176.0F, 32.0F, 16, 16, ATLAS_SIZE, ATLAS_SIZE);
        }
        if (!this.menu.getSlot(SociologyBlockEntities.SLOT_SECONDARY).hasItem()
                && this.menu.kind() != StationKind.TOWN_CHARTER_BOARD) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 48, y + 28, 192.0F, 32.0F, 16, 16, ATLAS_SIZE, ATLAS_SIZE);
        }

        int progress = this.menu.progress();
        int maxProgress = this.menu.maxProgress();
        if (progress > 0 && maxProgress > 0) {
            int arrowW = Math.max(1, Math.min(26, (26 * progress) / maxProgress));
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 74, y + 29, 176.0F, 0.0F, arrowW, 16, ATLAS_SIZE, ATLAS_SIZE);
        }

        int gaugeW = computeGaugeWidth();
        if (gaugeW > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 24, y + 53, 176.0F, 20.0F, gaugeW, 8, ATLAS_SIZE, ATLAS_SIZE);
        }
        if (this.withdrawBtn != null) {
            this.withdrawBtn.active = this.menu.treasuryEmeralds() > 0;
        }

        if (this.showGuide) {
            renderVisualOrderGuide(g);
        }
    }

    private void renderVisualOrderGuide(GuiGraphicsExtractor g) {
        int gx = guidePanelX();
        int gy = this.topPos + 6;
        g.fill(gx - 1, gy - 1, gx + GUIDE_W + 1, gy + GUIDE_H + 1, 0xFF4A3722);
        g.fill(gx, gy, gx + GUIDE_W, gy + GUIDE_H, 0xFFD9C9A6);
        g.fill(gx + 2, gy + 2, gx + GUIDE_W - 2, gy + GUIDE_H - 2, 0xFFEFE6D0);
        g.text(this.font, Component.translatable("screen.earth_sociology.guide.title"), gx + 7, gy + 7, INK_TITLE, false);
        g.fill(gx + 6, gy + 18, gx + GUIDE_W - 6, gy + 19, 0xFF9C8460);

        List<CivicOrder> orders = SociologyRecipeCatalog.ordersFor(this.menu.kind());
        int totalPages = Math.max(1, (orders.size() + PER_PAGE - 1) / PER_PAGE);
        int start = this.guidePage * PER_PAGE;
        int end = Math.min(orders.size(), start + PER_PAGE);

        int rowY = gy + 24;
        for (int i = start; i < end; i++) {
            CivicOrder o = orders.get(i);
            ItemStack inA = resolveStack(o.primaryId(), o.primaryCount());
            ItemStack inB = o.requiresSecondary() ? resolveStack(o.secondaryId(), o.secondaryCount()) : ItemStack.EMPTY;
            ItemStack out0 = o.hasPrimaryOutput() ? resolveStack(o.out0Id(), o.out0Count()) : ItemStack.EMPTY;
            ItemStack out1 = o.hasSecondaryOutput() ? resolveStack(o.out1Id(), o.out1Count()) : ItemStack.EMPTY;

            g.fill(gx + 6, rowY, gx + GUIDE_W - 6, rowY + 32, 0xFFE3D6B8);
            g.outline(gx + 6, rowY, GUIDE_W - 12, 32, 0xFFB09A74);

            int iy = rowY + 8;
            drawIconSlot(g, inA, gx + 10, iy);
            if (!inB.isEmpty()) {
                drawIconSlot(g, inB, gx + 32, iy);
            }
            g.text(this.font, "->", gx + 54, iy + 4, INK_TITLE, false);

            if (!out0.isEmpty()) {
                drawIconSlot(g, out0, gx + 70, iy);
                if (!out1.isEmpty()) {
                    drawIconSlot(g, out1, gx + 92, iy);
                }
            } else if (o.treasuryDelta() > 0) {
                drawIconSlot(g, new ItemStack(Items.EMERALD, o.treasuryDelta()), gx + 70, iy);
            } else {
                g.text(this.font, "+" + o.prosperityGain(), gx + 70, iy + 4, INK_OK, false);
            }

            if (o.minVillagers() > 0) {
                g.text(this.font, "V>=" + o.minVillagers(), gx + 112, iy + 4, INK_MUTED, false);
            }
            rowY += 35;
        }

        String pageStr = (this.guidePage + 1) + "/" + totalPages;
        g.text(this.font, pageStr, gx + (GUIDE_W - this.font.width(pageStr)) / 2, gy + GUIDE_H - 18, INK_TITLE, false);
    }

    private void drawIconSlot(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8C7553);
        g.fill(x, y, x + 16, y + 16, 0xFFD8CBAE);
        if (!stack.isEmpty()) {
            g.item(stack, x, y);
            g.itemDecorations(this.font, stack, x, y);
        }
    }

    private int computeGaugeWidth() {
        return switch (this.menu.kind()) {
            case TOWN_CHARTER_BOARD -> Math.max(0, Math.min(80, (80 * this.menu.prosperity()) / 120));
            case GUILD_COUNTER, MARKET_STALL -> Math.max(0, Math.min(80, (80 * Math.min(8, this.menu.nearbyVillagers())) / 8));
        };
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        String titleStr = this.title.getString();
        if (this.font.width(titleStr) > 142) {
            titleStr = this.font.plainSubstrByWidth(titleStr, 138) + "...";
        }
        g.text(this.font, titleStr, this.titleLabelX, this.titleLabelY, INK_TITLE, false);
        g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, INK_TITLE, false);

        Component status = statusComponent();
        int color = switch (this.menu.statusCode()) {
            case SociologyBlockEntities.STATUS_RUNNING -> INK_OK;
            case SociologyBlockEntities.STATUS_NEED_VILLAGERS,
                 SociologyBlockEntities.STATUS_OUTPUT_FULL,
                 SociologyBlockEntities.STATUS_UPKEEP_DEPLETED -> INK_WARN;
            default -> INK_MUTED;
        };
        String s = status.getString();
        if (this.font.width(s) > 144) {
            s = this.font.plainSubstrByWidth(s, 140) + "...";
        }
        g.text(this.font, s, 24, 63, color, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        drawTooltips(g, mouseX, mouseY);
    }

    private Component statusComponent() {
        return switch (this.menu.statusCode()) {
            case SociologyBlockEntities.STATUS_RUNNING -> {
                int pct = (this.menu.progress() * 100) / this.menu.maxProgress();
                yield Component.translatable("screen.earth_sociology.status.running", pct);
            }
            case SociologyBlockEntities.STATUS_NEED_VILLAGERS ->
                    Component.translatable("screen.earth_sociology.status.need_villagers", this.menu.nearbyVillagers());
            case SociologyBlockEntities.STATUS_OUTPUT_FULL ->
                    Component.translatable("screen.earth_sociology.status.output_full");
            case SociologyBlockEntities.STATUS_NO_MATCH ->
                    Component.translatable("screen.earth_sociology.status.no_match");
            case SociologyBlockEntities.STATUS_UPKEEP_DEPLETED ->
                    Component.translatable("screen.earth_sociology.status.upkeep_depleted");
            default -> {
                if (this.menu.kind() == StationKind.TOWN_CHARTER_BOARD) {
                    int tier = SociologyMath.tierIndexForProsperity(this.menu.prosperity() + this.menu.nearbyVillagers() * 4);
                    yield Component.translatable("screen.earth_sociology.status.charter_idle",
                            tier, this.menu.treasuryEmeralds(), SociologyEconomy.formatUpkeepClock(this.menu.upkeepTicks()));
                }
                if (this.menu.kind() == StationKind.MARKET_STALL) {
                    yield Component.translatable("screen.earth_sociology.status.market_idle",
                            this.menu.settledTrades() % SociologyEconomy.TRADES_PER_DIVIDEND,
                            SociologyEconomy.TRADES_PER_DIVIDEND,
                            this.menu.treasuryEmeralds());
                }
                yield Component.translatable("screen.earth_sociology.status.guild_idle",
                        this.menu.nearbyVillagers(),
                        SociologyEconomy.formatUpkeepClock(this.menu.upkeepTicks()));
            }
        };
    }

    private void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (this.showGuide) {
            int gx = guidePanelX();
            int gy = this.topPos + 6;
            List<CivicOrder> orders = SociologyRecipeCatalog.ordersFor(this.menu.kind());
            int start = this.guidePage * PER_PAGE;
            int end = Math.min(orders.size(), start + PER_PAGE);
            int rowY = gy + 24;
            for (int i = start; i < end; i++) {
                CivicOrder o = orders.get(i);
                int iy = rowY + 8;
                if (isWithin(mouseX, mouseY, gx + 10, iy, 16, 16)) {
                    g.setTooltipForNextFrame(this.font, resolveStack(o.primaryId(), o.primaryCount()), mouseX, mouseY);
                    return;
                }
                if (o.requiresSecondary() && isWithin(mouseX, mouseY, gx + 32, iy, 16, 16)) {
                    g.setTooltipForNextFrame(this.font, resolveStack(o.secondaryId(), o.secondaryCount()), mouseX, mouseY);
                    return;
                }
                if (o.hasPrimaryOutput() && isWithin(mouseX, mouseY, gx + 70, iy, 16, 16)) {
                    g.setTooltipForNextFrame(this.font, resolveStack(o.out0Id(), o.out0Count()), mouseX, mouseY);
                    return;
                }
                if (o.hasSecondaryOutput() && isWithin(mouseX, mouseY, gx + 92, iy, 16, 16)) {
                    g.setTooltipForNextFrame(this.font, resolveStack(o.out1Id(), o.out1Count()), mouseX, mouseY);
                    return;
                }
                if (isWithin(mouseX, mouseY, gx + 6, rowY, GUIDE_W - 12, 32)) {
                    g.setComponentTooltipForNextFrame(this.font,
                            List.of(Component.translatable(o.noteKey()).withStyle(ChatFormatting.GOLD)), mouseX, mouseY);
                    return;
                }
                rowY += 35;
            }
        }

        if (this.isHovering(23, 52, 84, 10, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            if (this.menu.kind() == StationKind.TOWN_CHARTER_BOARD) {
                int tier = SociologyMath.tierIndexForProsperity(this.menu.prosperity() + this.menu.nearbyVillagers() * 4);
                lines.add(Component.translatable("screen.earth_sociology.meter.charter",
                        tier, this.menu.prosperity(), this.menu.treasuryEmeralds(), this.menu.completedContracts())
                        .withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("screen.earth_sociology.meter.upkeep",
                        SociologyEconomy.formatUpkeepClock(this.menu.upkeepTicks())).withStyle(ChatFormatting.AQUA));
                lines.add(Component.translatable("screen.earth_sociology.meter.charter_hint").withStyle(ChatFormatting.GRAY));
            } else if (this.menu.kind() == StationKind.MARKET_STALL) {
                lines.add(Component.translatable("screen.earth_sociology.meter.villagers", this.menu.nearbyVillagers())
                        .withStyle(this.menu.nearbyVillagers() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
                lines.add(Component.translatable("screen.earth_sociology.meter.market_dividend",
                        this.menu.settledTrades(),
                        this.menu.treasuryEmeralds()).withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("screen.earth_sociology.meter.villagers_hint").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("screen.earth_sociology.meter.villagers", this.menu.nearbyVillagers())
                        .withStyle(this.menu.nearbyVillagers() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
                lines.add(Component.translatable("screen.earth_sociology.meter.upkeep",
                        SociologyEconomy.formatUpkeepClock(this.menu.upkeepTicks())).withStyle(ChatFormatting.AQUA));
                lines.add(Component.translatable("screen.earth_sociology.meter.guild_upkeep_hint").withStyle(ChatFormatting.GRAY));
            }
            g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            return;
        }

        if (this.menu.getCarried().isEmpty() && this.hoveredSlot != null && !this.hoveredSlot.hasItem() && this.hoveredSlot.index < 4) {
            String key = switch (this.hoveredSlot.index) {
                case 0 -> "tooltip.earth_sociology.slot_primary";
                case 1 -> "tooltip.earth_sociology.slot_secondary";
                default -> "tooltip.earth_sociology.slot_output";
            };
            g.setComponentTooltipForNextFrame(this.font,
                    List.of(Component.translatable(key).withStyle(ChatFormatting.GOLD)), mouseX, mouseY);
        }
    }

    private static boolean isWithin(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
