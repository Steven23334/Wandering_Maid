package com.github.steven23334.tlm_wandering_maid.compat.client.configbook;

import com.github.steven23334.steven_mod_api.client.configbook.ConfigBookScreen;
import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidClientState;
import com.github.steven23334.tlm_wandering_maid.network.RequestWanderingMaidStateC2SPacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Requests a fresh settings snapshot whenever the config book is opened. */
@EventBusSubscriber(modid = TlmWanderingMaidMod.MOD_ID, value = Dist.CLIENT)
public final class WanderingMaidConfigBookClientEvents {
    private WanderingMaidConfigBookClientEvents() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof ConfigBookScreen) {
            PacketDistributor.sendToServer(new RequestWanderingMaidStateC2SPacket());
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        WanderingMaidClientState.reset();
    }
}
