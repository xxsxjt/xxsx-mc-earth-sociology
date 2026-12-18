package com.xxsx.earth.sociology;

import net.minecraft.world.inventory.AbstractContainerMenu;
import com.xxsx.earth.sociology.SociologyBlockEntities.SociologyStationBlockEntity;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * All 3 Earth: Sociology v0.5.0 civic stations:
 * - Sculpted 3D non-occluding architectural models with FACING & custom VoxelShapes
 * - Living Town Charter Civic Decree Auras (Tier 1..4) & Metropolis golden shimmer
 */
public final class SociologyBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EarthSociology.MODID);

    public static final DeferredBlock<Block> TOWN_CHARTER_BOARD = BLOCKS.registerBlock(
            "town_charter_board",
            TownCharterBoardBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD).noOcclusion()
                    .lightLevel(s -> s.getValue(TownCharterBoardBlock.TIER) >= 3 ? 9 : 0)
    );
    public static final DeferredBlock<Block> GUILD_COUNTER = BLOCKS.registerBlock(
            "guild_counter",
            GuildCounterBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD).noOcclusion()
    );
    public static final DeferredBlock<Block> MARKET_STALL = BLOCKS.registerBlock(
            "market_stall",
            MarketStallBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.2f).sound(SoundType.WOOD).noOcclusion()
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
        level.updateNeighbourForOutputSignal(pos, block);
    }

    public static final class TownCharterBoardBlock extends Block implements EntityBlock {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 4);
        private static final VoxelShape SHAPE = Block.box(0.5D, 0.0D, 3.0D, 15.5D, 15.5D, 13.0D);

        public TownCharterBoardBlock(Properties props) {
            super(props);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TIER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, TIER);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(TIER, 0);
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(TIER) >= 3 && random.nextFloat() < 0.35F) {
                level.addParticle(ParticleTypes.END_ROD,
                        pos.getX() + 0.2D + random.nextDouble() * 0.6D,
                        pos.getY() + 1.05D,
                        pos.getZ() + 0.2D + random.nextDouble() * 0.6D,
                        0.0D, 0.025D, 0.0D);
            }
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
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide() && level instanceof ServerLevel sl
                        && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                    long now = sl.getGameTime();
                    if (!be.canRally(now)) {
                        player.sendOverlayMessage(Component.translatable("message.earth_sociology.rally_cooldown"));
                        return InteractionResult.SUCCESS;
                    }
                    int liveVillagers = sl.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(32.0D)).size();
                    if (state.getValue(TIER) < 1 && liveVillagers < 1) {
                        player.sendOverlayMessage(Component.translatable("message.earth_sociology.rally_need_town"));
                        sl.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 0.75F);
                        return InteractionResult.SUCCESS;
                    }
                    be.markRally(now);
                    AABB area = new AABB(pos).inflate(32.0D);
                    int mobs = 0;
                    for (Monster m : sl.getEntitiesOfClass(Monster.class, area)) {
                        if (SociologyItems.isSafeHostileTarget(m)) {
                            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                            m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                            mobs++;
                        }
                    }
                    for (Villager v : sl.getEntitiesOfClass(Villager.class, area)) {
                        v.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400, 1));
                        v.heal(6.0F);
                    }
                    for (IronGolem g : sl.getEntitiesOfClass(IronGolem.class, area)) {
                        g.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400, 0));
                        g.heal(10.0F);
                    }
                    for (TamableAnimal pet : sl.getEntitiesOfClass(TamableAnimal.class, area)) {
                        if (pet.isTame()) {
                            pet.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400, 1));
                            pet.heal(6.0F);
                        }
                    }
                    for (Player ally : sl.getEntitiesOfClass(Player.class, area)) {
                        ally.addEffect(new MobEffectInstance(MobEffects.SPEED, 300, 0));
                    }
                    sl.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.2F, 1.0F);
                    sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, 24, 1.0, 0.5, 1.0, 0.05);
                    player.sendOverlayMessage(Component.translatable("message.earth_sociology.rally_bell", mobs));
                }
                return InteractionResult.SUCCESS;
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                if (stack.is(SociologyItems.CIVIC_LEDGER.get())) {
                    sp.sendOverlayMessage(Component.translatable("message.earth_sociology.charter_live_status",
                            state.getValue(TIER), be.prosperity(), be.nearbyVillagers(),
                            be.treasuryEmeralds(), SociologyEconomy.formatUpkeepClock(be.upkeepTicks())).withStyle(ChatFormatting.GOLD));
                    return InteractionResult.SUCCESS;
                }
                if (!sp.isShiftKeyDown() && be.tryDirectFeed(sp, stack)) {
                    return InteractionResult.SUCCESS;
                }
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            dropStationContents(level, pos, this);
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        }
        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            int tier = state.getValue(TIER);
            return Math.min(15, Math.max(0, tier * 4 - 1));
        }

    }

    public static final class GuildCounterBlock extends Block implements EntityBlock {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.5D, 16.0D, 14.5D, 15.5D);

        public GuildCounterBlock(Properties props) {
            super(props);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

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
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide() && level instanceof ServerLevel sl
                        && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                    int policy = be.cycleCivicPolicy();
                    sl.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.9F, 1.15F);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.35, 0.25, 0.35, 0.02);
                    player.sendOverlayMessage(Component.translatable(
                            "message.earth_sociology.policy_upkeep",
                            Component.translatable("message.earth_sociology.policy_" + policy),
                            SociologyEconomy.formatUpkeepClock(be.upkeepTicks())
                    ).withStyle(be.upkeepTicks() > 0 ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
                }
                return InteractionResult.SUCCESS;
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                if (stack.is(SociologyItems.CIVIC_LEDGER.get())) {
                    sp.sendOverlayMessage(Component.translatable("message.earth_sociology.guild_live_status",
                            be.nearbyVillagers(), be.completedContracts(),
                            SociologyEconomy.formatUpkeepClock(be.upkeepTicks())).withStyle(ChatFormatting.GOLD));
                    return InteractionResult.SUCCESS;
                }
                if (!sp.isShiftKeyDown() && be.tryDirectFeed(sp, stack)) {
                    return InteractionResult.SUCCESS;
                }
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            dropStationContents(level, pos, this);
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        }
        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
        }

    }

    public static final class MarketStallBlock extends Block implements EntityBlock {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.5D, 16.0D);

        public MarketStallBlock(Properties props) {
            super(props);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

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
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide() && level instanceof ServerLevel sl
                        && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                    int paid = be.collectDividendEmeralds();
                    if (paid > 0) {
                        ItemStack payout = new ItemStack(Items.EMERALD, paid);
                        if (!player.getInventory().add(payout)) {
                            player.drop(payout, false);
                        }
                        sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.85F, 1.2F);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.35, 0.25, 0.35, 0.03);
                        player.sendOverlayMessage(Component.translatable("message.earth_sociology.dividend_paid", paid));
                    } else {
                        player.sendOverlayMessage(Component.translatable("message.earth_sociology.dividend_progress", be.settledTrades() % SociologyEconomy.TRADES_PER_DIVIDEND, SociologyEconomy.TRADES_PER_DIVIDEND).withStyle(ChatFormatting.YELLOW));
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof SociologyStationBlockEntity be) {
                if (stack.is(SociologyItems.CIVIC_LEDGER.get())) {
                    sp.sendOverlayMessage(Component.translatable("message.earth_sociology.market_live_status",
                            be.nearbyVillagers(), be.settledTrades(), be.treasuryEmeralds(),
                            be.settledTrades() % SociologyEconomy.TRADES_PER_DIVIDEND,
                            SociologyEconomy.TRADES_PER_DIVIDEND).withStyle(ChatFormatting.GOLD));
                    return InteractionResult.SUCCESS;
                }
                if (!sp.isShiftKeyDown() && be.tryDirectFeed(sp, stack)) {
                    return InteractionResult.SUCCESS;
                }
            }
            return openStationMenu(level, pos, player);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
            dropStationContents(level, pos, this);
            super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        }
        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
        }

    }
}
