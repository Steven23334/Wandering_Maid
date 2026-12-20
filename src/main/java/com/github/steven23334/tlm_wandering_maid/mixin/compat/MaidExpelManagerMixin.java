package com.github.steven23334.tlm_wandering_maid.mixin.compat;

import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidManager;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional compatibility with Love &amp; Loathe's "expel" action.
 * {@code @Pseudo} lets the mixin be skipped when that mod is not installed.
 */
@Pseudo
@Mixin(targets = "com.github.JumDa5he.callresponse.compat.emotion.MaidExpelManager")
public abstract class MaidExpelManagerMixin {
    @Inject(method = "expel", at = @At("TAIL"), remap = false, require = 0)
    private static void tlm_wandering_maid$afterExpel(ServerPlayer player, EntityMaid maid, CallbackInfo ci) {
        WanderingMaidManager.onReleasedMaid(player, maid, "love_loathe_expel");
    }
}
