package com.github.steven23334.tlm_wandering_maid;

import com.github.steven23334.tlm_wandering_maid.config.WanderingMaidConfig;
import com.github.steven23334.tlm_wandering_maid.init.InitAttachTypes;
import com.github.steven23334.tlm_wandering_maid.network.NetworkRegistryHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(TlmWanderingMaidMod.MOD_ID)
public class TlmWanderingMaidMod {
    public static final String MOD_ID = "tlm_wandering_maid";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public TlmWanderingMaidMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, WanderingMaidConfig.SPEC,
                MOD_ID + "-Config.toml");

        InitAttachTypes.init(modEventBus);
        modEventBus.addListener(NetworkRegistryHandler::register);

        NeoForge.EVENT_BUS.register(new com.github.steven23334.tlm_wandering_maid.compat.wandering.WanderingMaidManager());
        NeoForge.EVENT_BUS.register(new com.github.steven23334.tlm_wandering_maid.compat.trade.TradingMaidManager());

        LOGGER.info("✅ TLM Wandering Maid mod 初始化完成！");
    }
}