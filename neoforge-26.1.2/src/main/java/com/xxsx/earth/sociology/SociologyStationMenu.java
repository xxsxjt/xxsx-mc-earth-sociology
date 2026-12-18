package com.xxsx.earth.sociology;

import com.xxsx.earth.sociology.SociologyBlockEntities.SociologyStationBlockEntity;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

/**
 * Shared 4-slot Vanilla+ AbstractContainerMenu for Town Charter Board, Guild Counter, and Market Stall.
 */
@IPNPlayerSideOnly
public final class SociologyStationMenu extends AbstractContainerMenu {
    public static final int BUTTON_WITHDRAW_TREASURY = 0;

    private static final int STATION_SLOT_COUNT = SociologyBlockEntities.SLOT_COUNT;
    private static final int PLAYER_INV_START = STATION_SLOT_COUNT;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 27;
    private static final int HOTBAR_END = PLAYER_INV_END + 9;

    private final Container container;
    private final ContainerData data;
    private final BlockPos pos;
    private final StationKind kind;
    private final SociologyStationBlockEntity serverEntity;

    public SociologyStationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private SociologyStationMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(STATION_SLOT_COUNT),
                new SimpleContainerData(SociologyBlockEntities.DATA_COUNT),
                pos, kindFromClientLevel(inventory, pos), null);
    }

    public SociologyStationMenu(int containerId, Inventory inventory, SociologyStationBlockEntity station, ContainerData data) {
        this(containerId, inventory, station, data, station.getBlockPos(), station.kind(), station);
    }

    private SociologyStationMenu(int containerId, Inventory inventory, Container container, ContainerData data,
                                 BlockPos pos, StationKind kind, SociologyStationBlockEntity serverEntity) {
        super(EarthSociology.SOCIOLOGY_STATION_MENU.get(), containerId);
        checkContainerSize(container, STATION_SLOT_COUNT);
        checkContainerDataCount(data, SociologyBlockEntities.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.pos = pos;
        this.kind = kind;
        this.serverEntity = serverEntity;
        this.container.startOpen(inventory.player);

        // Slot 0 Primary: (24, 28)
        this.addSlot(new Slot(container, SociologyBlockEntities.SLOT_PRIMARY, 24, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SociologyRecipeCatalog.acceptsSlot(kind, SociologyBlockEntities.SLOT_PRIMARY, SociologyBlockEntities.idOf(stack));
            }
        });

        // Slot 1 Secondary: (48, 28)
        this.addSlot(new Slot(container, SociologyBlockEntities.SLOT_SECONDARY, 48, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SociologyRecipeCatalog.acceptsSlot(kind, SociologyBlockEntities.SLOT_SECONDARY, SociologyBlockEntities.idOf(stack));
            }
        });

        // Slot 2 & 3 Outputs: (114, 28) & (144, 28)
        this.addSlot(new OutputSlot(container, SociologyBlockEntities.SLOT_OUT_0, 114, 28));
        this.addSlot(new OutputSlot(container, SociologyBlockEntities.SLOT_OUT_1, 144, 28));

        this.addStandardInventorySlots(inventory, 8, 84);
        this.addDataSlots(data);
    }

    private static StationKind kindFromClientLevel(Inventory inventory, BlockPos pos) {
        if (inventory.player != null && inventory.player.level() != null) {
            Block block = inventory.player.level().getBlockState(pos).getBlock();
            if (block instanceof SociologyBlocks.GuildCounterBlock) return StationKind.GUILD_COUNTER;
            if (block instanceof SociologyBlocks.MarketStallBlock) return StationKind.MARKET_STALL;
        }
        return StationKind.TOWN_CHARTER_BOARD;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == BUTTON_WITHDRAW_TREASURY && serverEntity != null
                && (kind == StationKind.TOWN_CHARTER_BOARD || kind == StationKind.MARKET_STALL)) {
            return serverEntity.withdrawTreasuryToOutput(16) > 0;
        }
        return false;
    }

    public StationKind kind() { return kind; }
    public BlockPos blockPos() { return pos; }
    public int progress() { return data.get(0); }
    public int maxProgress() { return Math.max(1, data.get(1)); }
    public int statusCode() { return data.get(2); }
    public int prosperity() { return data.get(3); }
    public int treasuryEmeralds() { return data.get(4); }
    public int nearbyVillagers() { return data.get(5); }
    public int completedContracts() { return data.get(6); }
    public int upkeepTicks() { return data.get(7); }
    public int settledTrades() { return data.get(8); }

    @Override
    public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < STATION_SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, PLAYER_INV_START, HOTBAR_END, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
        } else {
            String itemId = SociologyBlockEntities.idOf(stack);
            boolean moved = false;
            if (SociologyRecipeCatalog.acceptsSlot(kind, SociologyBlockEntities.SLOT_PRIMARY, itemId)) {
                moved = this.moveItemStackTo(stack, SociologyBlockEntities.SLOT_PRIMARY, SociologyBlockEntities.SLOT_PRIMARY + 1, false);
            }
            if (!moved && SociologyRecipeCatalog.acceptsSlot(kind, SociologyBlockEntities.SLOT_SECONDARY, itemId)) {
                moved = this.moveItemStackTo(stack, SociologyBlockEntities.SLOT_SECONDARY, SociologyBlockEntities.SLOT_SECONDARY + 1, false);
            }
            if (!moved) {
                if (index < PLAYER_INV_END) {
                    if (!this.moveItemStackTo(stack, PLAYER_INV_END, HOTBAR_END, false)) return ItemStack.EMPTY;
                } else if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    private static final class OutputSlot extends Slot {
        private OutputSlot(Container container, int slot, int x, int y) { super(container, slot, x, y); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }
}
