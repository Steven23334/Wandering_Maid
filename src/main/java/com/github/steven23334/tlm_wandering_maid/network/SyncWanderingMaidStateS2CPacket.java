package com.github.steven23334.tlm_wandering_maid.network;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: the local player's wandering maid toggle and skin pool.
 *
 * <p>The config book is opened entirely on the client, so the mod keeps a small
 * client-side cache in sync instead of opening a dedicated server-driven screen.</p>
 */
public record SyncWanderingMaidStateS2CPacket(List<String> selectedModels, boolean enabled,
                                              boolean campBuildAfterExpel)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SyncWanderingMaidStateS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    TlmWanderingMaidMod.MOD_ID, "sync_wandering_maid_state"));

    public static final StreamCodec<FriendlyByteBuf, SyncWanderingMaidStateS2CPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public void encode(FriendlyByteBuf buf, SyncWanderingMaidStateS2CPacket pkt) {
                    buf.writeVarInt(Math.min(pkt.selectedModels.size(), 512));
                    pkt.selectedModels.stream().limit(512).forEach(id -> buf.writeUtf(id, 256));
                    buf.writeBoolean(pkt.enabled);
                    buf.writeBoolean(pkt.campBuildAfterExpel);
                }

                @Override
                public @NotNull SyncWanderingMaidStateS2CPacket decode(FriendlyByteBuf buf) {
                    int size = buf.readVarInt();
                    if (size < 0 || size > 512) {
                        throw new IllegalArgumentException("Invalid wandering maid skin pool size: " + size);
                    }
                    List<String> models = new ArrayList<>(size);
                    for (int i = 0; i < size; i++) {
                        models.add(buf.readUtf(256));
                    }
                    return new SyncWanderingMaidStateS2CPacket(models, buf.readBoolean(), buf.readBoolean());
                }
            };

    public static void handle(SyncWanderingMaidStateS2CPacket message, IPayloadContext context) {
        context.enqueueWork(() ->
                WanderingMaidClientState.apply(message.enabled, message.selectedModels,
                        message.campBuildAfterExpel));
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
