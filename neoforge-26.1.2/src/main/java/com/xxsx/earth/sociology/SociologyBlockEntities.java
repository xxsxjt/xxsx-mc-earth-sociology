package com.xxsx.earth.sociology;

import com.xxsx.earth.sociology.SociologyRecipeCatalog.CivicOrder;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * Persistent Container + WorldlyContainer + MenuProvider BlockEntities for all 3 Earth: Sociology stations:
 * Town Charter Board, Guild Counter, and Market Stall.
 * v0.9.5: strict hopper filtering, contract/treasury-funded finite auras, real Market 2-trades->1-Emerald dividends,
 * and physical direct feeding.
 */
public final class SociologyBlockEntities {
    public static final int SLOT_PRIMARY = 0;
    public static final int SLOT_SECONDARY = 1;
    public static final int SLOT_OUT_0 = 2;
    public static final int SLOT_OUT_1 = 3;
    public static final int SLOT_COUNT = 4;
    public static final int DATA_COUNT = 9;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NEED_VILLAGERS = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_MATCH = 4;
    public static final int STATUS_UPKEEP_DEPLETED = 5;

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
        private static final int[] SLOTS_TOP = { SLOT_PRIMARY };
        private static final int[] SLOTS_SIDE = { SLOT_PRIMARY, SLOT_SECONDARY };
        private static final int[] SLOTS_OUTPUT = { SLOT_OUT_0, SLOT_OUT_1 };

        @Override
        public int[] getSlotsForFace(Direction side) {
            if (side == Direction.DOWN) return SLOTS_OUTPUT;
            return side == Direction.UP ? SLOTS_TOP : SLOTS_SIDE;
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
            return direction != Direction.DOWN && index < SLOT_OUT_0 && canPlaceItem(index, stack);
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
        private int upkeepTicks;
        private int settledTrades;
        private int civicPolicy = 0; // 0=Industry, 1=Frontier Watch, 2=Grand Bazaar
        private long lastRallyTick = -1000L;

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
                    case 7 -> upkeepTicks;
                    case 8 -> settledTrades;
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
                    case 7 -> upkeepTicks = Math.max(0, value);
                    case 8 -> settledTrades = Math.max(0, value);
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
        public int upkeepTicks() { return upkeepTicks; }
        public int settledTrades() { return settledTrades; }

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
                sl.updateNeighbourForOutputSignal(worldPosition, st.getBlock());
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
            if ((kind != StationKind.TOWN_CHARTER_BOARD && kind != StationKind.MARKET_STALL) || treasuryEmeralds <= 0) {
                return 0;
            }
            int take = Math.min(maxTake, treasuryEmeralds);
            ItemStack out = new ItemStack(Items.EMERALD, take);
            if (!canFitOutput(SLOT_OUT_0, out)) return 0;
            treasuryEmeralds -= take;
            insertOutput(SLOT_OUT_0, out);
            syncToClient();
            return take;
        }

        /**
         * Physical direct feeding: players can right-click any of the 3 stations holding valid order inputs
         * (or Guild decree parchment upkeep) to load items directly into the desk without opening the GUI.
         */
        public boolean tryDirectFeed(ServerPlayer player, ItemStack handStack) {
            if (handStack.isEmpty()) return false;
            String itemId = idOf(handStack);

            // Direct decree upkeep paper funding on Guild Counter
            if (kind == StationKind.GUILD_COUNTER && handStack.is(Items.PAPER) && upkeepTicks < SociologyEconomy.MAX_UPKEEP_TICKS) {
                int added = SociologyEconomy.upkeepTicksForFundingItem(itemId, kind);
                if (added > 0) {
                    if (!player.isCreative()) {
                        handStack.shrink(1);
                    }
                    upkeepTicks = SociologyEconomy.addUpkeep(upkeepTicks, added);
                    syncToClient();
                    if (level instanceof ServerLevel sl) {
                        sl.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 1.15F);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05, worldPosition.getZ() + 0.5, 8, 0.25, 0.18, 0.25, 0.02);
                    }
                    player.sendOverlayMessage(Component.translatable(
                            "message.earth_sociology.upkeep_funded",
                            SociologyEconomy.formatUpkeepClock(upkeepTicks)
                    ).withStyle(ChatFormatting.GREEN));
                    return true;
                }
            }

            // Direct input slot feeding (Slot 0 primary, then Slot 1 secondary)
            for (int slot : new int[]{ SLOT_PRIMARY, SLOT_SECONDARY }) {
                if (!canPlaceItem(slot, handStack)) continue;
                ItemStack existing = items.get(slot);
                int maxStack = Math.min(handStack.getMaxStackSize(), getMaxStackSize());
                if (existing.isEmpty()) {
                    int move = Math.min(handStack.getCount(), maxStack);
                    items.set(slot, handStack.copyWithCount(move));
                    if (!player.isCreative()) {
                        handStack.shrink(move);
                    }
                    syncToClient();
                    notifyDirectFeed(player, items.get(slot), move);
                    return true;
                } else if (ItemStack.isSameItemSameComponents(existing, handStack) && existing.getCount() < maxStack) {
                    int space = maxStack - existing.getCount();
                    int move = Math.min(handStack.getCount(), space);
                    existing.grow(move);
                    if (!player.isCreative()) {
                        handStack.shrink(move);
                    }
                    syncToClient();
                    notifyDirectFeed(player, existing, move);
                    return true;
                }
            }
            return false;
        }

        private void notifyDirectFeed(ServerPlayer player, ItemStack fed, int count) {
            if (level instanceof ServerLevel sl) {
                sl.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.75F, 1.1F);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05, worldPosition.getZ() + 0.5, 6, 0.22, 0.15, 0.22, 0.02);
            }
            player.sendOverlayMessage(Component.translatable(
                    "message.earth_sociology.direct_fed",
                    count,
                    fed.getHoverName()
            ).withStyle(ChatFormatting.AQUA));
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, SociologyStationBlockEntity be) {
            be.tickStation(level, pos, state);
        }

        private void tickStation(Level level, BlockPos pos, BlockState state) {
            boolean dirty = false;

            // Refresh nearby villager census & finite upkeep aura every 20 ticks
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

                    // Contract/Treasury-funded finite Civic Decree Aura (no free infinite buff!)
                    if (targetTier >= 1) {
                        double radius = targetTier >= 3 ? 32.0D : 22.0D;
                        AABB auraBox = new AABB(pos).inflate(radius);
                        var nearbyPlayers = level.getEntitiesOfClass(Player.class, auraBox);
                        SociologyEconomy.UpkeepStep step = SociologyEconomy.tickCharterUpkeep(
                                upkeepTicks, treasuryEmeralds, targetTier, !nearbyPlayers.isEmpty(), 20);
                        if (step.remainingUpkeepTicks() != upkeepTicks || step.remainingTreasuryEmeralds() != treasuryEmeralds) {
                            upkeepTicks = step.remainingUpkeepTicks();
                            treasuryEmeralds = step.remainingTreasuryEmeralds();
                            dirty = true;
                        }
                        if (step.consumedTreasuryEmerald() && level instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.02);
                        }
                        if (step.auraActive() && level.getGameTime() % 80 == 0) {
                            for (Player p : nearbyPlayers) {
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
                                    if (SociologyItems.isSafeHostileTarget(mob)) {
                                        mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, true, true));
                                        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false));
                                    }
                                }
                            }
                        }
                    }
                } else if (kind == StationKind.GUILD_COUNTER) {
                    AABB policyBox = new AABB(pos).inflate(20.0D);
                    var nearbyPlayers = level.getEntitiesOfClass(Player.class, policyBox);
                    SociologyEconomy.UpkeepStep step = SociologyEconomy.tickGuildUpkeep(
                            upkeepTicks, nearbyVillagers, !nearbyPlayers.isEmpty(), 20);
                    if (step.remainingUpkeepTicks() != upkeepTicks) {
                        upkeepTicks = step.remainingUpkeepTicks();
                        dirty = true;
                    }
                    if (step.auraActive() && level.getGameTime() % 80 == 0) {
                        for (Player p : nearbyPlayers) {
                            if (civicPolicy == 0) {
                                p.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 0, true, false));
                            } else if (civicPolicy == 1) {
                                p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false));
                            } else {
                                p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 140, 0, true, false));
                            }
                        }
                    }
                }
            }

            ItemStack primary = items.get(SLOT_PRIMARY);
            ItemStack secondary = items.get(SLOT_SECONDARY);
            Optional<CivicOrder> orderOpt = SociologyRecipeCatalog.findMatch(
                    kind, idOf(primary), primary.getCount(), idOf(secondary), secondary.getCount());

            if (orderOpt.isEmpty()) {
                boolean upkeepNeeded = (kind == StationKind.GUILD_COUNTER && upkeepTicks <= 0)
                        || (kind == StationKind.TOWN_CHARTER_BOARD
                        && SociologyMath.tierIndexForProsperity(prosperity + nearbyVillagers * 4) >= 1
                        && upkeepTicks <= 0 && treasuryEmeralds <= 0);
                statusCode = (primary.isEmpty() && secondary.isEmpty())
                        ? (upkeepNeeded ? STATUS_UPKEEP_DEPLETED : STATUS_IDLE)
                        : STATUS_NO_MATCH;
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

            if (order.treasuryDelta() > 0 && treasuryEmeralds + order.treasuryDelta() > 999) {
                statusCode = STATUS_OUTPUT_FULL;
                if (dirty) setChanged();
                return;
            }

            ItemStack out0 = order.hasPrimaryOutput() ? stackForId(order.out0Id(), order.out0Count()) : ItemStack.EMPTY;
            ItemStack out1 = order.hasSecondaryOutput() ? stackForId(order.out1Id(), order.out1Count()) : ItemStack.EMPTY;

            if ((!out0.isEmpty() && !canFitOutput(SLOT_OUT_0, out0))
                    || (!out1.isEmpty() && !canFitOutput(SLOT_OUT_1, out1))) {
                statusCode = STATUS_OUTPUT_FULL;
                if (dirty) setChanged();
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

                // Fund finite upkeep on Charter / Guild orders
                if (kind == StationKind.TOWN_CHARTER_BOARD) {
                    int bonusUpkeep = SociologyEconomy.upkeepTicksForFundingItem(order.primaryId(), kind);
                    if (bonusUpkeep > 0) {
                        upkeepTicks = SociologyEconomy.addUpkeep(upkeepTicks, bonusUpkeep);
                    }
                } else if (kind == StationKind.GUILD_COUNTER) {
                    completedContracts++;
                    upkeepTicks = SociologyEconomy.addUpkeep(upkeepTicks, SociologyEconomy.GUILD_CONTRACT_UPKEEP_TICKS);
                } else if (kind == StationKind.MARKET_STALL) {
                    // Real Market Stall settlement: every 2 trades credits +1 Emerald dividend!
                    SociologyEconomy.TradeSettlement settled = SociologyEconomy.settleMarketTrade(
                            settledTrades, treasuryEmeralds, 999);
                    settledTrades = settled.settledTrades();
                    treasuryEmeralds = settled.newTreasuryEmeralds();
                    completedContracts++;
                    if (settled.dividendEarned() > 0 && level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.03);
                        sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.65F, 1.3F);
                    }
                }

                if (!out0.isEmpty()) insertOutput(SLOT_OUT_0, out0);
                if (!out1.isEmpty()) insertOutput(SLOT_OUT_1, out1);

                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.25, 0.15, 0.25, 0.02);
                }
                level.playSound(null, pos,
                        kind == StationKind.MARKET_STALL ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_CELEBRATE,
                        SoundSource.BLOCKS, 0.6f, 1.1f);
                syncToClient();
                dirty = false;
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
            setChanged();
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
            output.putInt("upkeep_ticks", upkeepTicks);
            output.putInt("settled_trades", settledTrades);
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
            upkeepTicks = Math.max(0, input.getIntOr("upkeep_ticks", 0));
            settledTrades = Math.max(0, input.getIntOr("settled_trades", 0));
        }
    }
}
