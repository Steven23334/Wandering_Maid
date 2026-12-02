package com.github.steven23334.tlm_wandering_maid;

import com.github.steven23334.steven_mod_api.configbook.ConfigBookRegistry;
import com.github.steven23334.tlm_wandering_maid.compat.client.configbook.WanderingMaidConfigBookProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = TlmWanderingMaidMod.MOD_ID, dist = Dist.CLIENT)
public class TlmWanderingMaidClient {
    public TlmWanderingMaidClient(ModContainer modContainer) {
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        ConfigBookRegistry.register(new WanderingMaidConfigBookProvider());
    }
}
