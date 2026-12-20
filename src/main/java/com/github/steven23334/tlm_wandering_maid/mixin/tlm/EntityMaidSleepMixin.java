package com.github.steven23334.tlm_wandering_maid.mixin.tlm;

import com.github.steven23334.tlm_wandering_maid.common.block.MaidSleepingBagBlock;
import com.github.steven23334.tlm_wandering_maid.init.ModBlocks;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The real source of the floating maid: TLM's {@code EntityMaid#onMaidSleep}
 * runs every {@code baseTick} (on both sides) and pins any sleeping maid to
 * {@code sleepingPos.y + 0.5625}, which is the top of TLM's own 9/16-high maid
 * bed. Our sleeping bag only occupies the bottom 3/16 of its block, so that
 * clamp left the maid hovering 0.375 blocks above the bag.
 * <p>
 * For bag sleepers we reproduce TLM's sleep bookkeeping (position, zero
 * movement, silent) with the bag's own top face and cancel the vanilla TLM
 * clamp. Sleepers in TLM maid beds keep TLM's original behaviour untouched.
 */
@Mixin(EntityMaid.class)
public abstract class EntityMaidSleepMixin {
    @Inject(method = "onMaidSleep", at = @At("HEAD"), cancellable = true, remap = false)
    private void tlm_wandering_maid$keepBagSleepPosition(CallbackInfo ci) {
        EntityMaid maid = (EntityMaid) (Object) this;
        if (!maid.isSleeping()) {
            return;
        }
        BlockPos pos = maid.getSleepingPos().orElse(null);
        if (pos == null) {
            return;
        }
        BlockState state = maid.level().getBlockState(pos);
        if (!state.is(ModBlocks.MAID_SLEEPING_BAG.get())) {
            return;
        }
        maid.setPos(pos.getX() + 0.5, MaidSleepingBagBlock.getSleepY(pos), pos.getZ() + 0.5);
        maid.setDeltaMovement(Vec3.ZERO);
        if (!maid.isSilent()) {
            maid.setSilent(true);
        }
        ci.cancel();
    }
}
