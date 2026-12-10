package com.xxsx.earth.sociology;

import net.minecraft.world.WorldlyContainer;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.CivicOrder;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Persistent Container + MenuProvider BlockEntities for all 3 Earth: Sociology facilities:
 * Town Charter Board, Guild Counter, and Market Stall.
 */
public final class SociologyBlockEntities {
    public static final int SLOT_PRIMARY = 0;
    public static final int SLOT_SECONDARY = 1;
    public static final int SLOT_OUT_0 = 2;
    public static final int SLOT_OUT_1 = 3;
    public static final int SLOT_COUNT = 4;
    public static final int DATA_COUNT = 7;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NEED_VILLAGERS = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_MATCH = 4;

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EarthSociology.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SociologyStationBlockEntity>> TOWN_CHARTER_BE =
            BLOCK_ENTITY_TYPES.register("town_charter_board", () -> new BlockEntityType<>(
                    (pos, state) -> new SociologyStationBlockEntity(SociologyBlockEntities.TOWN_CHARTER_BE.get(), pos, state, StationKind.TOWN_CHARTER_BOARD),
                    SociologyBlocks.TOWN_CHARTER_BOARD.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SociologyStationBlockEntity>> GUILD_COUNTER_BE =
            BLOCK_ENTITY_TYPES.register("guild_counter", () -> new BlockEntityType<>(
                    (pos, state) -> new SociologyStationBlockEntity(SociologyBlockEntities.GUILD_COUNTER_BE.get(), pos, state, StationKind.GUILD_COUNTER),
                    SociologyBlocks.GUILD_COUNTER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SociologyStationBlockEntity>> MARKET_STALL_BE =
            BLOCK_ENTITY_TYPES.register("market_stall", () -> new BlockEntityType<>(
                    (pos, state) -> new SociologyStationBlockEntity(SociologyBlockEntities.MARKET_STALL_BE.get(), pos, state, StationKind.MARKET_STALL),
                    SociologyBlocks.MARKET_STALL.get()));

    private SociologyBlockEntities() {}

    public static ItemStack stackForId(String itemId, int count) {
        if (itemId == null || itemId.isEmpty() || count <= 0) return ItemStack.EMPTY;
        Identifier key = Identifier.tryParse(itemId);
        if (key == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.getValue(key);
        if (item == Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(item, count);
    }

    public static String idOf(ItemStack stack) {
        if (stack.isEmpty()) return "";
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static final class SociologyStationBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
        private static final int[] SLOTS_INPUT = { SLOT_PRIMARY, SLOT_SECONDARY };
        private static final int[] SLOTS_OUTPUT = { SLOT_OUT_0, SLOT_OUT_1 };

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.DOWN ? SLOTS_OUTPUT : SLOTS_INPUT;
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
            return direction != Direction.DOWN && index < SLOT_OUT_0;
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index >= SLOT_OUT_0;
        }
        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            if (level != null && !level.isClientSide()) {
                Containers.dropContents(level, pos, this);
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
            super.preRemoveSideEffects(pos, state);
        }

        private final StationKind kind;
        private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

        private int progress;
        private int maxProgress;
        private int statusCode = STATUS_IDLE;
        private int prosperity;
        private int treasuryEmeralds;
        private int completedContracts;
        private int nearbyVillagers;

        private final ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> progress;
                    case 1 -> Math.max(1, maxProgress);
                    case 2 -> statusCode;
                    case 3 -> prosperity;
                    case 4 -> treasuryEmeralds;
                    case 5 -> nearbyVillagers;
                    case 6 -> completedContracts;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> progress = value;
                    case 1 -> maxProgress = Math.max(1, value);
                    case 2 -> statusCode = value;
                    case 3 -> prosperity = value;
                    case 4 -> treasuryEmeralds = value;
                    case 5 -> nearbyVillagers = value;
                    case 6 -> completedContracts = value;
                    default -> {}
                }
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };

        public SociologyStationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, StationKind kind) {
            super(type, pos, state);
            this.kind = kind;
            this.maxProgress = kind.defaultTicks();
        }

        public StationKind kind() { return kind; }
        public ContainerData containerData() { return data; }
        public int prosperity() { return prosperity; }
        public int treasuryEmeralds() { return treasuryEmeralds; }
        public int completedContracts() { return completedContracts; }
        public int nearbyVillagers() { return nearbyVillagers; }
        private int civicPolicy = 0; // 0=Industry, 1=Frontier Watch, 2=Grand Bazaar
        private long lastRallyTick = -1000L;

        public int cycleCivicPolicy() {
            civicPolicy = (civicPolicy + 1) % 3;
            syncToClient();
            return civicPolicy;
        }
        public int civicPolicy() { return civicPolicy; }

        public boolean canRally(long now) { return now - lastRallyTick >= 600L; }
        public void markRally(long now) { lastRallyTick = now; }

        public int collectDividendEmeralds() {
            int take = Math.min(8, Math.max(0, treasuryEmeralds));
            if (take > 0) {
                treasuryEmeralds -= take;
                syncToClient();
            }
            return take;
        }

        public void syncToClient() {
            setChanged();
            if (level instanceof ServerLevel sl) {
                BlockState st = getBlockState();
                sl.sendBlockUpdated(worldPosition, st, st, Block.UPDATE_ALL);
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Override
        @Nullable
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        public int withdrawTreasuryToOutput(int maxTake) {
            if (kind != StationKind.TOWN_CHARTER_BOARD || treasuryEmeralds <= 0) return 0;
            int take = Math.min(maxTake, treasuryEmeralds);
            ItemStack out = new ItemStack(Items.EMERALD, take);
            if (!canFitOutput(SLOT_OUT_0, out)) return 0;
            treasuryEmeralds -= take;
            insertOutput(SLOT_OUT_0, out);
            setChanged();
            return take;
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, SociologyStationBlockEntity be) {
            be.tickStation(level, pos, state);
        }

        private void tickStation(Level level, BlockPos pos, BlockState state) {
            boolean dirty = false;

            // Refresh nearby villager census every 20 ticks
            if (level.getGameTime() % 20 == 0) {
                nearbyVillagers = SociologyBlocks.countNearbyVillagers(level, pos);
                if (kind == StationKind.TOWN_CHARTER_BOARD && state.hasProperty(SociologyBlocks.TownCharterBoardBlock.TIER)) {
                    int prevTier = state.getValue(SociologyBlocks.TownCharterBoardBlock.TIER);
                    int targetTier = SociologyMath.tierIndexForProsperity(prosperity + nearbyVillagers * 4);
                    if (prevTier != targetTier) {
                        level.setBlock(pos, state.setValue(SociologyBlocks.TownCharterBoardBlock.TIER, targetTier), 3);
                        if (targetTier > prevTier && level instanceof ServerLevel sl) {
                            sl.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0F, 1.05F);
                            sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 22, 0.7, 0.5, 0.7, 0.05);
                        }
                    }
                    // Living Civic Decree Aura every 80 ticks (4s) for Tier >= 1 settlements!
                    if (targetTier >= 1 && level.getGameTime() % 80 == 0) {
                        double radius = targetTier >= 3 ? 32.0D : 22.0D;
                        AABB auraBox = new AABB(pos).inflate(radius);
                        for (Player p : level.getEntitiesOfClass(Player.class, auraBox)) {
                            p.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 0, true, false));
                            if (targetTier >= 2) {
                                p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 0, true, false));
                            }
                            if (targetTier >= 3) {
                                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, true, false));
                            }
                            if (targetTier >= 4) {
                                p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 200, 0, true, false));
                            }
                        }
                        if (targetTier >= 3) {
                            for (Monster mob : level.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(18.0D))) {
                                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, true, true));
                                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false));
                            }
                        }
                    }
                }
            }

            if (kind == StationKind.GUILD_COUNTER && nearbyVillagers >= 1 && level.getGameTime() % 80 == 0) {
                AABB policyBox = new AABB(pos).inflate(20.0D);
                for (Player p : level.getEntitiesOfClass(Player.class, policyBox)) {
                    if (civicPolicy == 0) {
                        p.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 0, true, false));
                    } else if (civicPolicy == 1) {
                        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false));
                    } else {
                        p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 140, 0, true, false));
                    }
                }
            }

            ItemStack primary = items.get(SLOT_PRIMARY);
            ItemStack secondary = items.get(SLOT_SECONDARY);
            Optional<CivicOrder> orderOpt = SociologyRecipeCatalog.findMatch(
                    kind, idOf(primary), primary.getCount(), idOf(secondary), secondary.getCount());

            if (orderOpt.isEmpty()) {
                statusCode = (primary.isEmpty() && secondary.isEmpty()) ? STATUS_IDLE : STATUS_NO_MATCH;
                if (progress != 0) {
                    progress = 0;
                    dirty = true;
                }
                if (dirty) setChanged();
                return;
            }

            CivicOrder order = orderOpt.get();
            if (nearbyVillagers < order.minVillagers()) {
                statusCode = STATUS_NEED_VILLAGERS;
                if (progress > 0) {
                    progress = Math.max(0, progress - 2);
                    dirty = true;
                }
                if (dirty) setChanged();
                return;
            }

            // Treasury cap check for deposit
            if (order.treasuryDelta() > 0 && treasuryEmeralds + order.treasuryDelta() > 999) {
                statusCode = STATUS_OUTPUT_FULL;
                return;
            }

            ItemStack out0 = order.hasPrimaryOutput() ? stackForId(order.out0Id(), order.out0Count()) : ItemStack.EMPTY;
            ItemStack out1 = order.hasSecondaryOutput() ? stackForId(order.out1Id(), order.out1Count()) : ItemStack.EMPTY;

            if ((!out0.isEmpty() && !canFitOutput(SLOT_OUT_0, out0))
                    || (!out1.isEmpty() && !canFitOutput(SLOT_OUT_1, out1))) {
                statusCode = STATUS_OUTPUT_FULL;
                return;
            }

            maxProgress = order.processTicks();
            statusCode = STATUS_RUNNING;
            progress++;
            dirty = true;

            if (progress >= maxProgress) {
                progress = 0;
                primary.shrink(order.primaryCount());
                if (order.requiresSecondary()) {
                    secondary.shrink(order.secondaryCount());
                }
                if (order.prosperityGain() > 0) {
                    prosperity = Math.min(500, prosperity + order.prosperityGain());
                }
                if (order.treasuryDelta() > 0) {
                    treasuryEmeralds = Math.min(999, treasuryEmeralds + order.treasuryDelta());
                }
                if (order.logsContract()) {
                    completedContracts++;
                }
                if (!out0.isEmpty()) insertOutput(SLOT_OUT_0, out0);
                if (!out1.isEmpty()) insertOutput(SLOT_OUT_1, out1);

                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.25, 0.15, 0.25, 0.02);
                }
                level.playSound(null, pos,
                        kind == StationKind.MARKET_STALL ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_CELEBRATE,
                        SoundSource.BLOCKS, 0.6f, 1.1f);
            }

            if (dirty) setChanged();
        }

        private boolean canFitOutput(int slot, ItemStack incoming) {
            if (incoming.isEmpty()) return true;
            ItemStack existing = items.get(slot);
            if (existing.isEmpty()) return true;
            if (!ItemStack.isSameItemSameComponents(existing, incoming)) return false;
            return existing.getCount() + incoming.getCount() <= Math.min(existing.getMaxStackSize(), getMaxStackSize());
        }

        private void insertOutput(int slot, ItemStack incoming) {
            if (incoming.isEmpty()) return;
            ItemStack existing = items.get(slot);
            if (existing.isEmpty()) {
                items.set(slot, incoming.copy());
            } else {
                existing.grow(incoming.getCount());
            }
        }

        @Override
        public Component getDisplayName() {
            return Component.translatable(kind.titleKey());
        }

        @Override
        public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
            return new SociologyStationMenu(containerId, playerInv, this, data);
        }

        @Override
        public int getContainerSize() { return SLOT_COUNT; }

        @Override
        public boolean isEmpty() {
            for (ItemStack s : items) if (!s.isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack getItem(int slot) { return items.get(slot); }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack out = ContainerHelper.removeItem(items, slot, amount);
            if (!out.isEmpty()) setChanged();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

        @Override
        public void setItem(int slot, ItemStack stack) {
            items.set(slot, stack);
            if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
            syncToClient();
        }

        @Override
        public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

        @Override
        public void clearContent() { items.clear(); setChanged(); }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (slot == SLOT_OUT_0 || slot == SLOT_OUT_1) return false;
            return SociologyRecipeCatalog.acceptsSlot(kind, slot, idOf(stack));
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, items);
            output.putInt("prosperity", prosperity);
            output.putInt("treasury_emeralds", treasuryEmeralds);
            output.putInt("completed_contracts", completedContracts);
            output.putInt("progress", progress);
            output.putInt("civic_policy", civicPolicy);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            ContainerHelper.loadAllItems(input, items);
            prosperity = Math.max(0, input.getIntOr("prosperity", 0));
            treasuryEmeralds = Math.max(0, input.getIntOr("treasury_emeralds", 0));
            completedContracts = Math.max(0, input.getIntOr("completed_contracts", 0));
            progress = Math.max(0, input.getIntOr("progress", 0));
            civicPolicy = Math.max(0, Math.min(2, input.getIntOr("civic_policy", 0)));
        }
    }
}
