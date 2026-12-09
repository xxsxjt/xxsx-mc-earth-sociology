package com.xxsx.earth.sociology;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

    public static final class CivicLedgerItem extends Item {
        public CivicLedgerItem(Properties props) { super(props); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            int guilds = EarthCoreApi.sociology().allGuilds().size();
            int decrees = EarthCoreApi.sociology().allDecrees().size();
            int pantheons = EarthCoreApi.pantheons().all().size();
            int villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24.0)).size();
            player.sendOverlayMessage(Component.translatable(
                    "message.earth_sociology.ledger_summary", guilds, decrees, villagers, pantheons));
            return InteractionResult.SUCCESS;
        }
    }

    public static final class DiplomaticTokenItem extends Item {
        public DiplomaticTokenItem(Properties props) { super(props); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            ItemStack stack = player.getItemInHand(hand);
            var villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(18.0));
            var hostiles = level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(10.0));
            if (villagers.isEmpty() && hostiles.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("message.earth_sociology.diplomatic_inspect", 0));
                return InteractionResult.SUCCESS;
            }
            if (!villagers.isEmpty()) {
                player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 2400, 0));
                for (Villager v : villagers) {
                    v.heal(6.0F);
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
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(stack, 40);
            player.sendOverlayMessage(Component.translatable("message.earth_sociology.diplomatic_inspect", villagers.size()));
            return InteractionResult.SUCCESS;
        }
    }
}
