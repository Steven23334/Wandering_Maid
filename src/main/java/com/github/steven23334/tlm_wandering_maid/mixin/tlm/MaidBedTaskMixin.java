package com.github.steven23334.tlm_wandering_maid.mixin.tlm;

import com.github.steven23334.tlm_wandering_maid.common.block.MaidSleepingBagBlock;
import com.github.steven23334.tlm_wandering_maid.init.ModBlocks;
import com.github.steven23334.tlm_wandering_maid.init.ModPoiTypes;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidBedTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.github.tartaricacid.touhoulittlemaid.init.InitPoi;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Teaches TLM's own MaidBedTask to treat the maid sleeping bag as a bed.
 * TLM then performs its normal startSleeping + memory-cleanup flow; the only
 * difference is the sleeping Y position, which is the bag's top face instead
 * of TLM's fixed maid-bed height. The position is also kept pinned by
 * {@link EntityMaidSleepMixin} because TLM re-applies its bed height every tick.
 */
@Mixin(MaidBedTask.class)
public abstract class MaidBedTaskMixin {
    @Inject(method = "findBed", at = @At("HEAD"), cancellable = true, remap = false)
    private void tlm_wandering_maid$findBagBed(ServerLevel level, EntityMaid maid,
                                               CallbackInfoReturnable<BlockPos> cir) {
        BlockPos searchPos = maid.getBrainSearchPos();
        PoiManager poiManager = level.getPoiManager();
        int range = (int) maid.getRestrictRadius();
        Stream<PoiRecord> bags = poiManager.getInRange(
                type -> type.value().equals(ModPoiTypes.MAID_SLEEPING_BAG.get()),
                searchPos, range, PoiManager.Occupancy.ANY);
        Optional<BlockPos> bag = bags
                .map(PoiRecord::getPos)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(maid.blockPosition())));
        if (bag.isPresent()) {
            cir.setReturnValue(bag.get());
            return;
        }
        Stream<PoiRecord> beds = poiManager.getInRange(
                type -> type.value().equals(InitPoi.MAID_BED.get()),
                searchPos, range, PoiManager.Occupancy.ANY);
        cir.setReturnValue(beds
                .map(PoiRecord::getPos)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(maid.blockPosition())))
                .orElse(null));
    }

    @Inject(method = "start", at = @At("HEAD"), cancellable = true, remap = false)
    private void tlm_wandering_maid$startBagSleep(ServerLevel level, EntityMaid maid, long gameTime,
                                                  CallbackInfo ci) {
        BlockPos bedPos = maid.getBrain().getMemory(InitEntities.TARGET_POS.get())
                .map(PositionTracker::currentBlockPosition)
                .orElse(null);
        if (bedPos == null) {
            return;
        }
        BlockState state = level.getBlockState(bedPos);
        if (!state.is(ModBlocks.MAID_SLEEPING_BAG.get())
                || state.getValue(MaidSleepingBagBlock.PART) != BedPart.HEAD
                || state.getValue(MaidSleepingBagBlock.OCCUPIED)) {
            return;
        }
        // TLM's MaidBedTask normally uses pos.y + 0.8 (and then its baseTick
        // pins the maid to the maid bed's 9/16 top). The sleeping bag is only
        // 3/16 high, so place the maid on the bag's own top face instead; the
        // same value is enforced every tick by EntityMaidSleepMixin.
        float yaw = state.getValue(MaidSleepingBagBlock.FACING).getOpposite().toYRot();
        maid.startSleeping(bedPos);
        maid.setPos(bedPos.getX() + 0.5, MaidSleepingBagBlock.getSleepY(bedPos), bedPos.getZ() + 0.5);
        maid.setYRot(yaw);
        maid.setYBodyRot(yaw);
        maid.setYHeadRot(yaw);
        maid.getBrain().eraseMemory(InitEntities.TARGET_POS.get());
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        maid.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        ci.cancel();
    }
}
