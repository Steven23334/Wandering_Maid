package com.github.steven23334.tlm_wandering_maid.network;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidSavedData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

/** Client -> server: change the per-player "build camp after expulsion" toggle. */
public record UpdateWanderingMaidCampBuildC2SPacket(boolean enabled) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UpdateWanderingMaidCampBuildC2SPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    TlmWanderingMaidMod.MOD_ID, "update_wandering_maid_camp_build"));

    public static final StreamCodec<FriendlyByteBuf, UpdateWanderingMaidCampBuildC2SPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public void encode(FriendlyByteBuf buf, UpdateWanderingMaidCampBuildC2SPacket pkt) {
                    buf.writeBoolean(pkt.enabled);
                }

                @Override
                public @NotNull UpdateWanderingMaidCampBuildC2SPacket decode(FriendlyByteBuf buf) {
                    return new UpdateWanderingMaidCampBuildC2SPacket(buf.readBoolean());
                }
            };

    public static void handle(UpdateWanderingMaidCampBuildC2SPacket message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.getServer() != null) {
                WanderingMaidSavedData.get(player.getServer().overworld())
                        .setCampBuildAfterExpel(player.getUUID(), message.enabled);
                WanderingMaidSync.send(player);
            }
        });
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
