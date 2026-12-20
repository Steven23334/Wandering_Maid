package com.github.steven23334.tlm_wandering_maid.network;

import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidSavedData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the full wandering maid settings snapshot to a player. */
public final class WanderingMaidSync {
    private WanderingMaidSync() {
    }

    public static void send(ServerPlayer player) {
        if (player.getServer() == null) {
            return;
        }
        WanderingMaidSavedData data = WanderingMaidSavedData.get(player.getServer().overworld());
        PacketDistributor.sendToPlayer(player, new SyncWanderingMaidStateS2CPacket(
                data.skinPool(player.getUUID()),
                data.isEnabledFor(player.getUUID()),
                data.isCampBuildAfterExpel(player.getUUID())));
    }
}
