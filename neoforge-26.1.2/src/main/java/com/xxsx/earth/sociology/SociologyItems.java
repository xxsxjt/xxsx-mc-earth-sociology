package com.xxsx.earth.sociology;

import com.xxsx.earth.sociology.SociologyBlockEntities.SociologyStationBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SociologyItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EarthSociology.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EarthSociology.MODID);

    public static final DeferredItem<net.minecraft.world.item.BlockItem> TOWN_CHARTER_BOARD_ITEM =
            ITEMS.registerSimpleBlockItem("town_charter_board", SociologyBlocks.TOWN_CHARTER_BOARD);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> GUILD_COUNTER_ITEM =
            ITEMS.registerSimpleBlockItem("guild_counter", SociologyBlocks.GUILD_COUNTER);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> MARKET_STALL_ITEM =
            ITEMS.registerSimpleBlockItem("market_stall", SociologyBlocks.MARKET_STALL);

    public static final DeferredItem<Item> CHARTER_SEAL =
            ITEMS.registerSimpleItem("charter_seal", () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> GUILD_CONTRACT =
            ITEMS.registerSimpleItem("guild_contract", () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> CIVIC_LEDGER =
            ITEMS.registerItem("civic_ledger", CivicLedgerItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DIPLOMATIC_TOKEN =
            ITEMS.registerItem("diplomatic_token", DiplomaticTokenItem::new, () -> new Item.Properties().stacksTo(16));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.earth_sociology"))
                    .icon(() -> new ItemStack(CIVIC_LEDGER.get()))
                    .displayItems((params, output) -> {
                        output.accept(TOWN_CHARTER_BOARD_ITEM.get());
                        output.accept(GUILD_COUNTER_ITEM.get());
                        output.accept(MARKET_STALL_ITEM.get());
                        output.accept(CHARTER_SEAL.get());
                        output.accept(GUILD_CONTRACT.get());
                        output.accept(CIVIC_LEDGER.get());
                        output.accept(DIPLOMATIC_TOKEN.get());
                    })
                    .build());

    private SociologyItems() {}

    static boolean isSafeHostileTarget(LivingEntity entity) {
        return SociologyEconomy.isSafeOffensiveTarget(
                entity instanceof Monster,
                entity instanceof Villager,
                entity instanceof IronGolem,
                entity instanceof TamableAnimal ta && ta.isTame(),
                entity instanceof Player
        );
    }

    /**
     * Player-facing Civic Registry Ledger: inspects real nearby settlement villagers & civic stations
     * via compact ActionBar telemetry + 3D world-space directional particles (zero developer debug output).
     */
    public static final class CivicLedgerItem extends Item {
        public CivicLedgerItem(Properties props) { super(props); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            BlockPos origin = player.blockPosition();
            int villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24.0D)).size();

            SociologyStationBlockEntity nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            int stationCount = 0;
            int minChunkX = (origin.getX() - 24) >> 4;
            int maxChunkX = (origin.getX() + 24) >> 4;
            int minChunkZ = (origin.getZ() - 24) >> 4;
            int maxChunkZ = (origin.getZ() + 24) >> 4;

            for (int cx = minChunkX; cx <= maxChunkX; cx++) {
                for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                    if (!level.hasChunk(cx, cz)) continue;
                    for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                        if (be instanceof SociologyStationBlockEntity st) {
                            double dSq = st.getBlockPos().distSqr(origin);
                            if (dSq <= 24.0D * 24.0D) {
                                stationCount++;
                                if (dSq < bestDistSq) {
                                    bestDistSq = dSq;
                                    nearest = st;
                                }
                            }
                        }
                    }
                }
            }

            if (level instanceof ServerLevel sl) {
                sl.playSound(null, origin, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 1.1F);
                if (nearest != null) {
                    BlockPos t = nearest.getBlockPos();
                    double dx = (t.getX() + 0.5D) - player.getX();
                    double dy = (t.getY() + 1.0D) - (player.getEyeY() - 0.15D);
                    double dz = (t.getZ() + 0.5D) - player.getZ();
                    double dist = Math.max(1.0D, Math.sqrt(dx * dx + dy * dy + dz * dz));
                    double len = Math.min(8.0D, dist);
                    for (int i = 1; i <= 8; i++) {
                        double frac = (len * i) / (8.0D * dist);
                        sl.sendParticles(ParticleTypes.END_ROD,
                                player.getX() + dx * frac,
                                (player.getEyeY() - 0.15D) + dy * frac,
                                player.getZ() + dz * frac,
                                1, 0.02D, 0.02D, 0.02D, 0.0D);
                    }
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, t.getX() + 0.5D, t.getY() + 1.15D, t.getZ() + 0.5D, 6, 0.25D, 0.2D, 0.25D, 0.02D);
                } else {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2D, player.getZ(), 6, 0.35D, 0.2D, 0.35D, 0.02D);
                }
            }

            if (nearest != null) {
                player.sendOverlayMessage(Component.translatable(
                        "message.earth_sociology.ledger_summary",
                        villagers,
                        stationCount,
                        Component.translatable(nearest.kind().titleKey()),
                        SociologyEconomy.formatUpkeepClock(nearest.upkeepTicks()),
                        nearest.treasuryEmeralds()
                ).withStyle(ChatFormatting.GOLD));
            } else {
                player.sendOverlayMessage(Component.translatable(
                        "message.earth_sociology.ledger_no_station",
                        villagers
                ).withStyle(ChatFormatting.AQUA));
            }
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 15);
            return InteractionResult.SUCCESS;
        }
    }

    public static final class DiplomaticTokenItem extends Item {
        public DiplomaticTokenItem(Properties props) { super(props); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ItemStack stack = player.getItemInHand(hand);
            AABB allyBox = player.getBoundingBox().inflate(18.0D);
            var villagers = level.getEntitiesOfClass(Villager.class, allyBox);
            var golems = level.getEntitiesOfClass(IronGolem.class, allyBox);
            var hostiles = level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(10.0D))
                    .stream().filter(SociologyItems::isSafeHostileTarget).toList();
            if (villagers.isEmpty() && hostiles.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.diplomatic_inspect", 0));
                return InteractionResult.SUCCESS;
            }
            if (!villagers.isEmpty()) {
                player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 2400, 0));
                for (Villager v : villagers) {
                    v.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 300, 0));
                    v.heal(6.0F);
                }
                for (IronGolem g : golems) {
                    g.heal(10.0F);
                }
            }
            for (Monster m : hostiles) {
                m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
                m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, 1));
            }
            if (level instanceof ServerLevel sl) {
                sl.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9F, 1.15F);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), 18, 1.2, 0.5, 1.2, 0.04);
                sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 12, 1.0, 0.4, 1.0, 0.03);
            }
            ItemStack cooldownItem = stack.copyWithCount(1);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(cooldownItem, 40);
            player.sendOverlayMessage(Component.translatable("message.earth_sociology.diplomatic_inspect", villagers.size()));
            return InteractionResult.SUCCESS;
        }
    }
}
