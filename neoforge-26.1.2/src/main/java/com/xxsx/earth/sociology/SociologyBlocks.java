package com.xxsx.earth.sociology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;

public final class SociologyBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EarthSociology.MODID);

    public static final DeferredBlock<Block> TOWN_CHARTER_BOARD = BLOCKS.registerBlock(
            "town_charter_board", TownCharterBoardBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.5f, 5.0f).sound(SoundType.WOOD).requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> GUILD_COUNTER = BLOCKS.registerBlock(
            "guild_counter", GuildCounterBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.8f, 5.5f).sound(SoundType.WOOD).requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> MARKET_STALL = BLOCKS.registerBlock(
            "market_stall", MarketStallBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.2f, 4.5f).sound(SoundType.WOOD).requiresCorrectToolForDrops());

    private SociologyBlocks() {}

    static int countNearbyVillagers(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(24.0)).size();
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
            return new SociologyBlockEntities.TownCharterBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide()) return null;
            return type == SociologyBlockEntities.TOWN_CHARTER_BE.get()
                    ? (lvl, p, st, be) -> SociologyBlockEntities.TownCharterBlockEntity.serverTick(
                            lvl, p, st, (SociologyBlockEntities.TownCharterBlockEntity) be)
                    : null;
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!(level.getBlockEntity(pos) instanceof SociologyBlockEntities.TownCharterBlockEntity be)) return InteractionResult.PASS;
            if (stack.is(SociologyItems.CHARTER_SEAL.get())) {
                if (!player.isCreative()) stack.shrink(1);
                int tier = be.addProsperity(25);
                level.setBlock(pos, state.setValue(TIER, tier), 3);
                playFx(level, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, ParticleTypes.HAPPY_VILLAGER);
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.charter_upgraded_v2",
                        tier, be.prosperity(), be.treasuryEmeralds()));
                return InteractionResult.SUCCESS;
            }
            if (stack.is(SociologyItems.GUILD_CONTRACT.get())) {
                if (!player.isCreative()) stack.shrink(1);
                int tier = be.recordContract();
                level.setBlock(pos, state.setValue(TIER, tier), 3);
                playFx(level, pos, SoundEvents.VILLAGER_CELEBRATE, ParticleTypes.ENCHANT);
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.charter_contract_logged",
                        be.completedContracts(), be.prosperity(), be.treasuryEmeralds()));
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.EMERALD) && !player.isShiftKeyDown()) {
                int added = be.depositTreasury(1);
                if (added > 0) {
                    if (!player.isCreative()) stack.shrink(1);
                    playFx(level, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, ParticleTypes.HAPPY_VILLAGER);
                    player.sendOverlayMessage(Component.translatable("message.earth_sociology.treasury_deposited", be.treasuryEmeralds()));
                    return InteractionResult.SUCCESS;
                }
            }
            if (player.isShiftKeyDown() && be.treasuryEmeralds() > 0) {
                int taken = be.withdrawTreasury(16);
                giveOrDrop(player, new ItemStack(Items.EMERALD, taken));
                playFx(level, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, ParticleTypes.HAPPY_VILLAGER);
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.treasury_withdrawn", taken));
                return InteractionResult.SUCCESS;
            }
            int villagers = countNearbyVillagers(level, pos);
            player.sendOverlayMessage(Component.translatable("message.earth_sociology.charter_live_status",
                    state.getValue(TIER), be.prosperity(), villagers, be.treasuryEmeralds(), be.completedContracts()));
            return InteractionResult.CONSUME;
        }
    }

    public static final class GuildCounterBlock extends Block {
        public GuildCounterBlock(Properties props) { super(props); }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            int villagers = countNearbyVillagers(level, pos);
            if (villagers <= 0) {
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.need_villagers"));
                return InteractionResult.CONSUME;
            }
            if (stack.is(Items.IRON_INGOT) || stack.is(Items.COPPER_INGOT) || stack.is(Items.BREAD) || stack.is(Items.BOOK)) {
                if (stack.getCount() >= 8) {
                    stack.shrink(8);
                    int guilds = EarthCoreApi.sociology().allGuilds().size();
                    giveOrDrop(player, new ItemStack(SociologyItems.GUILD_CONTRACT.get(), 1));
                    playFx(level, pos, SoundEvents.VILLAGER_CELEBRATE, ParticleTypes.HAPPY_VILLAGER);
                    player.sendOverlayMessage(Component.translatable("message.earth_sociology.guild_fulfilled_v2", villagers, guilds));
                    return InteractionResult.SUCCESS;
                }
            }
            if (stack.is(SociologyItems.GUILD_CONTRACT.get()) && player.getOffhandItem().is(Items.EMERALD)) {
                stack.shrink(1);
                player.getOffhandItem().shrink(1);
                giveOrDrop(player, new ItemStack(SociologyItems.DIPLOMATIC_TOKEN.get(), 1));
                playFx(level, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, ParticleTypes.ENCHANT);
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.guild_token_awarded"));
                return InteractionResult.SUCCESS;
            }
            player.sendOverlayMessage(Component.translatable("message.earth_sociology.guild_hint",
                    EarthCoreApi.sociology().allGuilds().size()));
            return InteractionResult.CONSUME;
        }
    }

    public static final class MarketStallBlock extends Block {
        public MarketStallBlock(Properties props) { super(props); }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            int villagers = countNearbyVillagers(level, pos);
            int guilds = EarthCoreApi.sociology().allGuilds().size();
            int prosperity = SociologyMath.computeProsperityGain(guilds, villagers, 1.2) * 5;
            if (villagers <= 0) {
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.need_villagers"));
                return InteractionResult.CONSUME;
            }
            if (stack.is(SociologyItems.DIPLOMATIC_TOKEN.get()) && player.getOffhandItem().is(Items.PAPER)) {
                stack.shrink(1);
                player.getOffhandItem().shrink(1);
                giveOrDrop(player, new ItemStack(SociologyItems.CHARTER_SEAL.get(), 1));
                playFx(level, pos, SoundEvents.VILLAGER_YES, ParticleTypes.HAPPY_VILLAGER);
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.market_seal_issued", villagers));
                return InteractionResult.SUCCESS;
            }
            if (stack.is(Items.EMERALD)) {
                stack.shrink(1);
                giveOrDrop(player, new ItemStack(Items.BREAD, 4));
                giveOrDrop(player, new ItemStack(Items.TORCH, 8));
                playFx(level, pos, SoundEvents.VILLAGER_TRADE, ParticleTypes.HAPPY_VILLAGER);
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.market_supplies"));
                return InteractionResult.SUCCESS;
            }
            player.sendOverlayMessage(Component.translatable("message.earth_sociology.market_hint", prosperity));
            return InteractionResult.CONSUME;
        }
    }

    static void giveOrDrop(Player player, ItemStack reward) {
        if (!player.getInventory().add(reward)) player.drop(reward, false);
    }

    static void playFx(Level level, BlockPos pos, net.minecraft.sounds.SoundEvent sound,
                       net.minecraft.core.particles.SimpleParticleType particle) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8f, 1.05f);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.02);
        }
    }
}
