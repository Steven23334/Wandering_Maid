package com.github.steven23334.tlm_wandering_maid.init;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(TlmWanderingMaidMod.MOD_ID);

    public static final DeferredItem<BlockItem> MAID_SLEEPING_BAG =
            ITEMS.register("maid_sleeping_bag", () -> new BlockItem(ModBlocks.MAID_SLEEPING_BAG.get(), new Item.Properties()));

    private ModItems() {
    }

    public static void init(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
