package com.xxsx.earth.sociology;

import com.xxsx.earth.sociology.SociologyBlockEntities.SociologyStationBlockEntity;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * All 3 Earth: Sociology v0.4.0 civic stations implement EntityBlock + Vanilla+ MenuProvider GUI.
 */
public final class SociologyBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EarthSociology.MODID);

    public static final DeferredBlock<Block> TOWN_CHARTER_BOARD = BLOCKS.registerBlock(
            "town_charter_board",
            TownCharterBoardBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD)
    );

    public static final DeferredBlock<Block> GUILD_COUNTER = BLOCKS.registerBlock(
            "guild_counter",
            GuildCounterBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD)
    );

    public static final DeferredBlock<Block> MARKET_STALL = BLOCKS.registerBlock(
            "market_stall",
            MarketStallBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.2f).sound(SoundType.WOOD)
    );

    private SociologyBlocks() {}

    static int countNearbyVillagers(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(24.0)).size();
    }

    private static InteractionResult openStationMenu(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
            sp.openMenu(be, buf -> buf.writeBlockPos(pos));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private static void dropStationContents(Level level, BlockPos pos, Block block) {
        if (level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
            Containers.dropContents(level, pos, (Container) be);
            level.updateNeighbourForOutputSignal(pos, block);
        }
    }

    public static final class TownCharterBoardBlock extends Block implements EntityBlock {
        public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 4);

        public TownCharterBoardBlock(Properties props) {
            super(props);
            this.registerDefaultState(this.stateDefinition.any().setValue(TIER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(TIER);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SociologyStationBlockEntity(SociologyBlockEntities.TOWN_CHARTER_BE.get(), pos, state, StationKind.TOWN_CHARTER_BOARD);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide()) return null;
            return type == SociologyBlockEntities.TOWN_CHARTER_BE.get()
                    ? (lvl, p, st, be) -> SociologyStationBlockEntity.serverTick(lvl, p, st, (SociologyStationBlockEntity) be)
                    : null;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return openStationMenu(level, pos, player);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(SociologyItems.CIVIC_LEDGER.get())) {
                if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                    int villagers = countNearbyVillagers(level, pos);
                    player.sendOverlayMessage(Component.translatable("message.earth_sociology.charter_live_status",
                            state.getValue(TIER), be.prosperity(), villagers, be.treasuryEmeralds(), be.completedContracts()));
                    level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7f, 1.0f);
                }
                return InteractionResult.SUCCESS;
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            dropStationContents(level, pos, this);
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        }
    }

    public static final class GuildCounterBlock extends Block implements EntityBlock {
        public GuildCounterBlock(Properties props) { super(props); }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SociologyStationBlockEntity(SociologyBlockEntities.GUILD_COUNTER_BE.get(), pos, state, StationKind.GUILD_COUNTER);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide()) return null;
            return type == SociologyBlockEntities.GUILD_COUNTER_BE.get()
                    ? (lvl, p, st, be) -> SociologyStationBlockEntity.serverTick(lvl, p, st, (SociologyStationBlockEntity) be)
                    : null;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return openStationMenu(level, pos, player);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            return openStationMenu(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            dropStationContents(level, pos, this);
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        }
    }

    public static final class MarketStallBlock extends Block implements EntityBlock {
        public MarketStallBlock(Properties props) { super(props); }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SociologyStationBlockEntity(SociologyBlockEntities.MARKET_STALL_BE.get(), pos, state, StationKind.MARKET_STALL);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide()) return null;
            return type == SociologyBlockEntities.MARKET_STALL_BE.get()
                    ? (lvl, p, st, be) -> SociologyStationBlockEntity.serverTick(lvl, p, st, (SociologyStationBlockEntity) be)
                    : null;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return openStationMenu(level, pos, player);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            return openStationMenu(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            dropStationContents(level, pos, this);
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        }
    }
}
