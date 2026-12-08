package com.xxsx.earth.sociology.client;

import com.xxsx.earth.sociology.EarthSociology;
import com.xxsx.earth.sociology.SociologyBlockEntities;
import com.xxsx.earth.sociology.SociologyMath;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import com.xxsx.earth.sociology.SociologyStationMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

/**
 * Vanilla+ 256x256 Parchment & Oak GUI screen for Town Charter Board, Guild Counter, and Market Stall.
 */
@IPNPlayerSideOnly
public final class SociologyStationScreen extends AbstractContainerScreen<SociologyStationMenu> {
    private static final Identifier GUI_TEX = EarthSociology.id("textures/gui/sociology_station_gui.png");
    private static final int ATLAS_SIZE = 256;

    private static final int INK_TITLE = 0xFF3A2B18;
    private static final int INK_OK = 0xFF1F6E4A;
    private static final int INK_WARN = 0xFF9E3828;
    private static final int INK_MUTED = 0xFF6B5A44;

    private Button withdrawBtn;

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
        if (this.menu.kind() == StationKind.TOWN_CHARTER_BOARD) {
            this.withdrawBtn = this.addRenderableWidget(
                    Button.builder(Component.translatable("screen.earth_sociology.button.withdraw"), b -> {
                        if (this.minecraft != null && this.minecraft.gameMode != null) {
                            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, SociologyStationMenu.BUTTON_WITHDRAW_TREASURY);
                        }
                    }).bounds(this.leftPos + 112, this.topPos + 50, 56, 13).build()
            );
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = this.leftPos;
        int y = this.topPos;

        g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, ATLAS_SIZE, ATLAS_SIZE);

        // Empty slot silhouettes
        if (!this.menu.getSlot(SociologyBlockEntities.SLOT_PRIMARY).hasItem()) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 24, y + 28, 176.0F, 32.0F, 16, 16, ATLAS_SIZE, ATLAS_SIZE);
        }
        if (!this.menu.getSlot(SociologyBlockEntities.SLOT_SECONDARY).hasItem()
                && this.menu.kind() != StationKind.TOWN_CHARTER_BOARD) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 48, y + 28, 192.0F, 32.0F, 16, 16, ATLAS_SIZE, ATLAS_SIZE);
        }

        // Progress arrow at (74, 29) -> sprite (176, 0, 26, 16)
        int progress = this.menu.progress();
        int maxProgress = this.menu.maxProgress();
        if (progress > 0 && maxProgress > 0) {
            int arrowW = Math.max(1, Math.min(26, (26 * progress) / maxProgress));
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 74, y + 29, 176.0F, 0.0F, arrowW, 16, ATLAS_SIZE, ATLAS_SIZE);
        }

        // Prosperity / Villager census gauge at (24, 53) -> sprite (176, 20, 80, 8)
        int gaugeW = computeGaugeWidth();
        if (gaugeW > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEX, x + 24, y + 53, 176.0F, 20.0F, gaugeW, 8, ATLAS_SIZE, ATLAS_SIZE);
        }

        if (this.withdrawBtn != null) {
            this.withdrawBtn.active = this.menu.treasuryEmeralds() > 0;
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
        if (this.font.width(titleStr) > 160) {
            titleStr = this.font.plainSubstrByWidth(titleStr, 156) + "...";
        }
        g.text(this.font, titleStr, this.titleLabelX, this.titleLabelY, INK_TITLE, false);
        g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, INK_TITLE, false);

        Component status = statusComponent();
        int color = switch (this.menu.statusCode()) {
            case SociologyBlockEntities.STATUS_RUNNING -> INK_OK;
            case SociologyBlockEntities.STATUS_NEED_VILLAGERS,
                 SociologyBlockEntities.STATUS_OUTPUT_FULL -> INK_WARN;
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
            default -> {
                if (this.menu.kind() == StationKind.TOWN_CHARTER_BOARD) {
                    int tier = SociologyMath.tierIndexForProsperity(this.menu.prosperity() + this.menu.nearbyVillagers() * 4);
                    yield Component.translatable("screen.earth_sociology.status.charter_idle", tier, this.menu.treasuryEmeralds());
                }
                yield Component.translatable("screen.earth_sociology.status.villager_idle", this.menu.nearbyVillagers());
            }
        };
    }

    private void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (this.isHovering(23, 52, 84, 10, mouseX, mouseY)) {
            List<Component> lines = new ArrayList<>();
            if (this.menu.kind() == StationKind.TOWN_CHARTER_BOARD) {
                int tier = SociologyMath.tierIndexForProsperity(this.menu.prosperity() + this.menu.nearbyVillagers() * 4);
                lines.add(Component.translatable("screen.earth_sociology.meter.charter",
                        tier, this.menu.prosperity(), this.menu.treasuryEmeralds(), this.menu.completedContracts())
                        .withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("screen.earth_sociology.meter.charter_hint").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("screen.earth_sociology.meter.villagers", this.menu.nearbyVillagers())
                        .withStyle(this.menu.nearbyVillagers() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
                lines.add(Component.translatable("screen.earth_sociology.meter.villagers_hint").withStyle(ChatFormatting.GRAY));
            }
            g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
        }
    }
}
