package com.github.steven23334.tlm_wandering_maid.mixin.compat;

import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidManager;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional compatibility with the Maid Expel mod's "release" action.
 * {@code @Pseudo} lets the mixin be skipped when that mod is not installed.
 */
@Pseudo
@Mixin(targets = "com.github.steven23334.maid_expel.network.MaidExpelNetwork")
public abstract class MaidExpelNetworkMixin {
    @Inject(method = "handleExpel", at = @At("TAIL"), remap = false, require = 0)
    private static void tlm_wandering_maid$afterRelease(Player player, int entityId, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer
                && serverPlayer.level().getEntity(entityId) instanceof EntityMaid maid) {
            WanderingMaidManager.onReleasedMaid(serverPlayer, maid, "maid_expel_release");
        }
    }
}
