package com.github.steven23334.tlm_wandering_maid.mixin.accessor;

import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(StructureTemplate.class)
public interface StructureTemplatePaletteAccessor {
    @Accessor("palettes")
    List<StructureTemplate.Palette> tlm_wandering_maid$palettes();
}
