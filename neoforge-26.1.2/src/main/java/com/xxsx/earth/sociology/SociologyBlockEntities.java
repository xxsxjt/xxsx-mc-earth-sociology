package com.xxsx.earth.sociology;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Persistent BlockEntity for Town Charter Board (Earth: Sociology v0.2.0).
 */
public final class SociologyBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EarthSociology.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TownCharterBlockEntity>> TOWN_CHARTER_BE =
            BLOCK_ENTITY_TYPES.register("town_charter_board", () -> new BlockEntityType<>(
                    TownCharterBlockEntity::new, SociologyBlocks.TOWN_CHARTER_BOARD.get()));

    private SociologyBlockEntities() {}

    public static final class TownCharterBlockEntity extends BlockEntity {
        private int prosperity;
        private int treasuryEmeralds;
        private int completedContracts;

        public TownCharterBlockEntity(BlockPos pos, BlockState state) {
            super(TOWN_CHARTER_BE.get(), pos, state);
        }

        public int prosperity() { return prosperity; }
        public int treasuryEmeralds() { return treasuryEmeralds; }
        public int completedContracts() { return completedContracts; }

        public int addProsperity(int delta) {
            this.prosperity = Math.max(0, Math.min(500, this.prosperity + delta));
            setChanged();
            return SociologyMath.tierIndexForProsperity(this.prosperity);
        }

        public int recordContract() {
            this.completedContracts++;
            int tier = addProsperity(15);
            this.treasuryEmeralds = Math.min(999, this.treasuryEmeralds + SociologyMath.treasuryDividendForTier(tier));
            setChanged();
            return tier;
        }

        public int withdrawTreasury(int maxTake) {
            int taken = Math.min(maxTake, this.treasuryEmeralds);
            this.treasuryEmeralds -= taken;
            setChanged();
            return taken;
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, TownCharterBlockEntity be) {
            if (level.getGameTime() % 100 != 0) return;
            int villagers = SociologyBlocks.countNearbyVillagers(level, pos);
            int targetTier = SociologyMath.tierIndexForProsperity(be.prosperity + villagers * 4);
            if (state.getValue(SociologyBlocks.TownCharterBoardBlock.TIER) != targetTier) {
                level.setBlock(pos, state.setValue(SociologyBlocks.TownCharterBoardBlock.TIER, targetTier), 3);
            }
            if (targetTier >= 2 && level instanceof ServerLevel sl) {
                AABB zone = new AABB(pos).inflate(24.0);
                for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, zone, ServerPlayer::isAlive)) {
                    sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 0, true, false, true));
                    if (targetTier >= 3) {
                        sp.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 200, 0, true, false, true));
                    }
                }
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.01);
            }
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putInt("prosperity", prosperity);
            output.putInt("treasury_emeralds", treasuryEmeralds);
            output.putInt("completed_contracts", completedContracts);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            prosperity = Math.max(0, input.getIntOr("prosperity", 0));
            treasuryEmeralds = Math.max(0, input.getIntOr("treasury_emeralds", 0));
            completedContracts = Math.max(0, input.getIntOr("completed_contracts", 0));
        }
    }
}
