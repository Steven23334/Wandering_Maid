package com.github.steven23334.tlm_wandering_maid.init;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.common.block.MaidSleepingBagBlock;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(TlmWanderingMaidMod.MOD_ID);

    public static final DeferredBlock<MaidSleepingBagBlock> MAID_SLEEPING_BAG =
            BLOCKS.register("maid_sleeping_bag", MaidSleepingBagBlock::new);

    private ModBlocks() {
    }

    public static void init(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
