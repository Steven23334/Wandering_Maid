package com.github.steven23334.tlm_wandering_maid.compat.client.configbook;

import com.github.steven23334.steven_mod_api.configbook.ConfigBookEntries;
import com.github.steven23334.steven_mod_api.configbook.ConfigBookProvider;
import com.github.steven23334.steven_mod_api.configbook.ConfigCategory;
import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.compat.client.gui.WanderingMaidSkinPoolScreen;
import com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidClientState;
import com.github.steven23334.tlm_wandering_maid.network.RequestWanderingMaidStateC2SPacket;
import com.github.steven23334.tlm_wandering_maid.network.UpdateWanderingMaidCampBuildC2SPacket;
import com.github.steven23334.tlm_wandering_maid.network.UpdateWanderingMaidToggleC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Config book page for this mod.
 *
 * <p>The personal wandering maid toggle and the skin pool entry live on the same
 * page, keeping the personal toggle and skin pool entry together while using Steven's
 * Configuration Book item.</p>
 */
public final class WanderingMaidConfigBookProvider implements ConfigBookProvider {
    public static final String CATEGORY_ID = "wandering_maid";

    @Override
    public String id() {
        return TlmWanderingMaidMod.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("config.tlm_wandering_maid.title");
    }

    @Override
    public Component description() {
        return Component.translatable("config.tlm_wandering_maid.description");
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(Items.CAKE);
    }

    @Override
    public List<ConfigCategory> categories() {
        return List.of(new ConfigCategory(
                CATEGORY_ID,
                Component.translatable("config.tlm_wandering_maid.category.wandering_maid"),
                Component.translatable("config.tlm_wandering_maid.category.wandering_maid.desc"),
                List.of(
                        ConfigBookEntries.bool(
                                Component.translatable("config.tlm_wandering_maid.option.personal_toggle"),
                                Component.translatable("config.tlm_wandering_maid.option.personal_toggle.desc"),
                                WanderingMaidClientState::isEnabled,
                                value -> {
                                    WanderingMaidClientState.setEnabled(value);
                                    PacketDistributor.sendToServer(
                                            new UpdateWanderingMaidToggleC2SPacket(value));
                                }),
                        ConfigBookEntries.bool(
                                Component.translatable("config.tlm_wandering_maid.option.camp_build_after_expel"),
                                Component.translatable("config.tlm_wandering_maid.option.camp_build_after_expel.desc"),
                                WanderingMaidClientState::isCampBuildAfterExpel,
                                value -> {
                                    WanderingMaidClientState.setCampBuildAfterExpel(value);
                                    PacketDistributor.sendToServer(
                                            new UpdateWanderingMaidCampBuildC2SPacket(value));
                                }),
                        ConfigBookEntries.action(
                                Component.translatable("config.tlm_wandering_maid.option.skin_pool"),
                                Component.translatable("config.tlm_wandering_maid.option.skin_pool.desc"),
                                Component.translatable("config.tlm_wandering_maid.option.skin_pool.button"),
                                WanderingMaidConfigBookProvider::openSkinPool))));
    }

    private static void openSkinPool() {
        if (!WanderingMaidClientState.isSynced()) {
            PacketDistributor.sendToServer(new RequestWanderingMaidStateC2SPacket());
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(
                        Component.translatable("message.tlm_wandering_maid.config.syncing"), true);
            }
            return;
        }
        WanderingMaidSkinPoolScreen.open(WanderingMaidClientState.skinPool());
    }
}
