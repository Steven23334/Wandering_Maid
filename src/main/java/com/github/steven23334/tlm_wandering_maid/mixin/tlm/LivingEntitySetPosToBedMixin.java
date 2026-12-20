package com.github.steven23334.tlm_wandering_maid.mixin.tlm;

import com.github.steven23334.tlm_wandering_maid.common.block.MaidSleepingBagBlock;
import com.github.steven23334.tlm_wandering_maid.init.ModBlocks;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla sets every sleeping entity to {@code bedY + 0.6875} in
 * {@code setPosToBed}. TLM's {@code EntityMaid#onMaidSleep} then overrides that
 * with its own maid-bed height every tick (see {@link EntityMaidSleepMixin}),
 * and the client also calls {@code setPosToBed} when the synced sleeping
 * position changes. Use the bag's own top face for all of those initial
 * position writes so the maid never snaps to, or settles at, a bed height that
 * is wrong for this 3/16-high block.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySetPosToBedMixin {
    @Inject(method = "setPosToBed", at = @At("HEAD"), cancellable = true)
    private void tlm_wandering_maid$setBagSleepPos(BlockPos pos, CallbackInfo ci) {
        if ((Object) this instanceof EntityMaid maid) {
            BlockState state = maid.level().getBlockState(pos);
            if (state.is(ModBlocks.MAID_SLEEPING_BAG.get())) {
                maid.setPos(pos.getX() + 0.5, MaidSleepingBagBlock.getSleepY(pos), pos.getZ() + 0.5);
                ci.cancel();
            }
        }
    }
}
