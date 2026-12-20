package com.github.steven23334.tlm_wandering_maid.init;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.common.block.MaidSleepingBagBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.stream.Collectors;

public final class ModPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, TlmWanderingMaidMod.MOD_ID);

    public static final DeferredHolder<PoiType, PoiType> MAID_SLEEPING_BAG =
            POI_TYPES.register("maid_sleeping_bag", () -> new PoiType(
                    ModBlocks.MAID_SLEEPING_BAG.get().getStateDefinition().getPossibleStates().stream()
                            .filter(state -> state.getValue(MaidSleepingBagBlock.PART) == BedPart.HEAD)
                            .collect(Collectors.toSet()),
                    0,
                    1));

    private ModPoiTypes() {
    }

    public static void init(IEventBus eventBus) {
        POI_TYPES.register(eventBus);
    }
}
