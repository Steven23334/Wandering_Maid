package com.github.steven23334.tlm_wandering_maid.network;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** Client -> server: request the player's wandering maid settings (used when the config book opens). */
public record RequestWanderingMaidStateC2SPacket() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestWanderingMaidStateC2SPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    TlmWanderingMaidMod.MOD_ID, "request_wandering_maid_state"));

    public static final StreamCodec<FriendlyByteBuf, RequestWanderingMaidStateC2SPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public void encode(FriendlyByteBuf buf, RequestWanderingMaidStateC2SPacket pkt) {
                }

                @Override
                public @NotNull RequestWanderingMaidStateC2SPacket decode(FriendlyByteBuf buf) {
                    return new RequestWanderingMaidStateC2SPacket();
                }
            };

    public static void handle(RequestWanderingMaidStateC2SPacket message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                WanderingMaidSync.send(player);
            }
        });
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
