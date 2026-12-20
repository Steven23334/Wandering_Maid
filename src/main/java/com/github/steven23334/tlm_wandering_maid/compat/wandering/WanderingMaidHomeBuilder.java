package com.github.steven23334.tlm_wandering_maid.compat.wandering;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.common.block.MaidSleepingBagBlock;
import com.github.steven23334.tlm_wandering_maid.config.WanderingMaidConfig;
import com.github.steven23334.tlm_wandering_maid.init.ModBlocks;
import com.github.steven23334.tlm_wandering_maid.mixin.accessor.StructureTemplatePaletteAccessor;
import com.github.tartaricacid.touhoulittlemaid.block.BlockMaidBed;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the wandering-maid camp for a self-reliant maid.
 *
 * <p>The camp layout is loaded from the copied Love &amp; Loathe structure
 * template. Its authoring anchor block is stripped, and its chest/barrel are
 * redirected to a book-free supply loot table. Construction is placed block by
 * block without touching any player inventory and resumes from the stored
 * index after a reload.</p>
 */
public final class WanderingMaidHomeBuilder {
    private static final int SIZE = 7;
    private static final int HALF = 3;
    private static final ResourceLocation CAMP_STRUCTURE =
            ResourceLocation.fromNamespaceAndPath(TlmWanderingMaidMod.MOD_ID, "wandering_maid_camp");
    private static final ResourceKey<LootTable> CAMP_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.fromNamespaceAndPath(TlmWanderingMaidMod.MOD_ID,
                            "chests/wandering_maid_camp_supplies"));
    private static final Map<PlanKey, Plan> PLAN_CACHE = new HashMap<>();

    private WanderingMaidHomeBuilder() {
    }

    /** Starts construction if the maid has a home and no build is active/done. */
    static boolean startIfNeeded(ServerLevel level, EntityMaid maid, long gameTime) {
        if (!WanderingMaidData.isCampBuildAllowed(maid)) {
            return false;
        }
        if (WanderingMaidData.isBuildDone(maid)) {
            if (WanderingMaidData.buildOrigin(maid).isPresent()) {
                if (WanderingMaidData.isCampBuild(maid)) {
                    // A completed camp is recorded with its origin; never build twice.
                    return false;
                }
                BlockPos completedOrigin = WanderingMaidData.buildOrigin(maid).orElseThrow();
                if (hasLegacyCampBedding(level, completedOrigin)) {
                    // Old camp built before the camp flag/sleeping bag existed:
                    // keep it and let handleCampSleep replace the carpets.
                    WanderingMaidData.setCampBuild(maid, true);
                    return false;
                }
            }
            // No origin (old "no site" failure) or a legacy house build: clear
            // the old build data and give the maid a camp instead.
            WanderingMaidData.clearBuild(maid);
        } else if (WanderingMaidData.isBuildActive(maid)
                && WanderingMaidData.buildOrigin(maid).isPresent()
                && !WanderingMaidData.isCampBuild(maid)) {
            // Legacy house construction; restart as the Love & Loathe camp.
            WanderingMaidData.clearBuild(maid);
        }
        if (WanderingMaidData.isBuildActive(maid)) {
            return WanderingMaidData.buildOrigin(maid).isPresent();
        }
        if (!WanderingMaidConfig.WANDERING_MAID_SELF_RELIANT_BUILD_HOME.get()) {
            return false;
        }
        BlockPos home = WanderingMaidData.home(maid).orElse(null);
        if (home == null) {
            return false;
        }
        Site site = findBuildSite(level, maid, home);
        if (site == null) {
            TlmWanderingMaidMod.LOGGER.info("No open building site found near {} for self-reliant maid {}",
                    home, maid.getUUID());
            notifyPlayer(level, maid, "message.tlm_wandering_maid.wandering.no_build_site");
            return false;
        }
        TlmWanderingMaidMod.LOGGER.info("Self-reliant maid {} starts building at {} (platform={})",
                maid.getUUID(), site.origin(), site.platform());
        beginBuild(level, maid, site, false, gameTime);
        return true;
    }

    /**
     * Starts repairing a previously built camp after the maid is expelled.
     * {@code rebuild} tears down the blocks that still belong to the old camp
     * first, so the result is a clean camp; otherwise existing intact blocks
     * are kept and only missing/wrong ones are replaced (renovation).
     */
    static void prepareRecovery(ServerLevel level, EntityMaid maid, BlockPos origin,
                                boolean platform, boolean rebuild, long gameTime) {
        if (rebuild) {
            if (level.isLoaded(origin)) {
                clearCamp(level, origin, platform);
            } else {
                // The camp is in an unloaded chunk; clear it on the first tick that can see it.
                WanderingMaidData.setCampClearPending(maid, true);
            }
        }
        beginBuild(level, maid, new Site(origin, platform), !rebuild, gameTime);
    }

    /**
     * Persists a completed camp before the maid's NBT is cleared by adoption.
     * This also migrates camps built before camp records existed.
     */
    static void recordIfBuilt(ServerLevel level, EntityMaid maid) {
        if (!WanderingMaidData.isBuildDone(maid) || !WanderingMaidData.isCampBuild(maid)) {
            return;
        }
        BlockPos origin = WanderingMaidData.buildOrigin(maid).orElse(null);
        if (origin == null) {
            return;
        }
        WanderingMaidSavedData.get(level.getServer().overworld()).setCamp(maid.getUUID(),
                new WanderingMaidSavedData.CampRecord(level.dimension(), origin,
                        WanderingMaidData.isCampPlatform(maid), level.getGameTime()));
    }

    private static void beginBuild(ServerLevel level, EntityMaid maid, Site site,
                                   boolean renovating, long gameTime) {
        BlockPos origin = site.origin();
        WanderingMaidData.setBuildOrigin(maid, origin);
        WanderingMaidData.setCampBuild(maid, true);
        WanderingMaidData.setCampPlatform(maid, site.platform());
        WanderingMaidData.setCampRenovating(maid, renovating);
        WanderingMaidData.setBuildIndex(maid, 0);
        WanderingMaidData.setBuildActive(maid, true);
        WanderingMaidData.setBuildDone(maid, false);
        WanderingMaidData.setBuildNextTick(maid, gameTime + 20L);
        // Move her home point onto the camp so she can walk over and live there.
        BlockPos siteHome = origin.offset(HALF, 1, HALF);
        WanderingMaidData.setHome(maid, siteHome);
        WanderingMaidManager.applySelfReliantHome(level, maid, siteHome);
        PLAN_CACHE.remove(new PlanKey(origin, site.platform()));
    }

    /** Percentage (0-100) of the planned camp blocks that are still intact. */
    static int campIntegrity(ServerLevel level, BlockPos origin, boolean platform) {        Plan plan = plan(level, origin, platform);
        if (plan.placements().isEmpty()) {
            return 0;
        }
        int total = 0;
        int matched = 0;
        for (Placement placement : plan.placements()) {
            if (!level.isLoaded(placement.pos())) {
                continue;
            }
            total++;
            if (level.getBlockState(placement.pos()).equals(placement.state())) {
                matched++;
            }
        }
        return total == 0 ? 0 : (int) Math.round(matched * 100.0 / total);
    }

    /** Removes only blocks that still belong to the old camp (or match its plan). */
    private static void clearCamp(ServerLevel level, BlockPos origin, boolean platform) {
        Plan plan = plan(level, origin, platform);
        for (Placement placement : plan.placements()) {
            if (!level.isLoaded(placement.pos())) {
                continue;
            }
            BlockState existing = level.getBlockState(placement.pos());
            if (existing.equals(placement.state()) || plan.palette().contains(existing.getBlock())) {
                level.setBlock(placement.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    public static boolean isActive(EntityMaid maid) {
        return WanderingMaidData.isBuildActive(maid);
    }

    /**
     * Advances construction. Returns true while the build is still in progress.
     */
    static boolean tick(ServerLevel level, EntityMaid maid, long gameTime) {
        if (!WanderingMaidData.isBuildActive(maid)) {
            return false;
        }
        if (!WanderingMaidConfig.WANDERING_MAID_SELF_RELIANT_BUILD_HOME.get()) {
            // Pause construction; it resumes if the option is enabled again.
            return true;
        }
        BlockPos origin = WanderingMaidData.buildOrigin(maid).orElse(null);
        if (origin == null) {
            WanderingMaidData.setBuildActive(maid, false);
            WanderingMaidData.setBuildDone(maid, true);
            return false;
        }
        if (!level.isLoaded(origin)) {
            return true;
        }
        boolean platform = WanderingMaidData.isCampPlatform(maid);
        if (WanderingMaidData.isCampClearPending(maid)) {
            clearCamp(level, origin, platform);
            WanderingMaidData.setCampClearPending(maid, false);
            // The cached plan was computed against the old camp; recompute after clearing.
            PLAN_CACHE.remove(new PlanKey(origin, platform));
        }

        Plan plan = plan(level, origin, platform);
        int index = WanderingMaidData.buildIndex(maid);
        if (index >= plan.placements().size()) {
            finish(level, maid, origin, gameTime);
            return false;
        }

        // Stand outside the front of the house while building.
        if (gameTime % 20L == 0L) {
            WanderingMaidManager.navigateTo(maid, origin.offset(HALF, 1, -2));
        }
        Placement next = plan.placements().get(index);
        maid.getLookControl().setLookAt(next.pos().getX() + 0.5, next.pos().getY() + 0.5, next.pos().getZ() + 0.5);

        if (gameTime < WanderingMaidData.buildNextTick(maid)) {
            return true;
        }
        PlaceResult result = tryPlace(level, maid, origin, next, plan);
        if (result == PlaceResult.WAITING) {
            WanderingMaidData.setBuildNextTick(maid, gameTime + 10L);
            return true;
        }
        WanderingMaidData.setBuildIndex(maid, index + 1);
        WanderingMaidData.setBuildNextTick(maid,
                gameTime + WanderingMaidConfig.WANDERING_MAID_SELF_RELIANT_BUILD_INTERVAL_TICKS.get());

        if (index + 1 >= plan.placements().size()) {
            finish(level, maid, origin, gameTime);
            return false;
        }
        return true;
    }

    private static PlaceResult tryPlace(ServerLevel level, EntityMaid maid, BlockPos origin,
                                        Placement placement, Plan plan) {
        if (!level.isLoaded(placement.pos())) {
            return PlaceResult.WAITING;
        }
        if (placement.state().getBlock() instanceof BlockMaidBed
                || placement.state().getBlock() instanceof DoorBlock) {
            return tryPlaceMultiBlock(level, maid, origin, placement, plan);
        }
        BlockState existing = level.getBlockState(placement.pos());
        if (existing.equals(placement.state())) {
            return PlaceResult.SKIPPED;
        }
        boolean vegetation = existing.getBlock() instanceof BushBlock || existing.is(BlockTags.LEAVES);
        boolean renovation = WanderingMaidData.isCampRenovating(maid);
        boolean campBlock = plan.palette().contains(existing.getBlock());
        boolean replaceFoundation = placement.replaceSolid()
                && plan.foundationReplaceable().contains(existing.getBlock());
        if (!existing.isAir() && !existing.canBeReplaced() && !vegetation
                && !replaceFoundation
                && !(renovation && campBlock && !existing.hasBlockEntity())) {
            // Don't destroy blocks that are not part of the camp or an allowed foundation.
            return PlaceResult.SKIPPED;
        }
        if (!level.getFluidState(placement.pos()).isEmpty()) {
            return PlaceResult.WAITING;
        }
        if (!placement.state().canSurvive(level, placement.pos())) {
            return PlaceResult.SKIPPED;
        }

        AABB box = new AABB(placement.pos());
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
            if (!(entity instanceof LivingEntity) || entity == maid || !entity.isAlive()) {
                continue;
            }
            // Wait for players/other living entities to move out of the way instead of
            // trapping them inside a newly placed block.
            return PlaceResult.WAITING;
        }
        if (maid.getBoundingBox().intersects(box)) {
            WanderingMaidManager.navigateTo(maid, origin.offset(HALF, 1, -2));
            return PlaceResult.WAITING;
        }

        level.setBlock(placement.pos(), placement.state(), Block.UPDATE_ALL);
        if (placement.state().is(Blocks.CHEST) || placement.state().is(Blocks.BARREL)) {
            applyContainerLoot(level, placement.pos());
        }
        level.playSound(null, placement.pos(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS,
                0.35F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        level.sendParticles(ParticleTypes.CRIT,
                placement.pos().getX() + 0.5, placement.pos().getY() + 0.5, placement.pos().getZ() + 0.5,
                3, 0.2, 0.2, 0.2, 0.0);
        maid.swing(InteractionHand.MAIN_HAND, true);
        return PlaceResult.PLACED;
    }

    private static PlaceResult tryPlaceMultiBlock(ServerLevel level, EntityMaid maid, BlockPos origin,
                                                  Placement placement, Plan plan) {
        BlockState current = placement.state();
        BlockPos firstPos;
        BlockState firstState;
        BlockPos secondPos;
        BlockState secondState;

        if (current.getBlock() instanceof BlockMaidBed) {
            BedPart part = current.getValue(BlockMaidBed.PART);
            Direction facing = current.getValue(BlockMaidBed.FACING);
            if (part == BedPart.FOOT) {
                firstPos = placement.pos();
                firstState = current;
                secondPos = placement.pos().relative(facing);
                secondState = current.setValue(BlockMaidBed.PART, BedPart.HEAD);
            } else {
                firstPos = placement.pos().relative(facing.getOpposite());
                firstState = current.setValue(BlockMaidBed.PART, BedPart.FOOT);
                secondPos = placement.pos();
                secondState = current;
            }
        } else if (current.getBlock() instanceof DoorBlock) {
            DoubleBlockHalf half = current.getValue(DoorBlock.HALF);
            if (half == DoubleBlockHalf.LOWER) {
                firstPos = placement.pos();
                firstState = current;
                secondPos = placement.pos().above();
                secondState = current.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
            } else {
                firstPos = placement.pos().below();
                firstState = current.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
                secondPos = placement.pos();
                secondState = current;
            }
        } else {
            return PlaceResult.SKIPPED;
        }

        if (!level.isLoaded(firstPos) || !level.isLoaded(secondPos)) {
            return PlaceResult.WAITING;
        }
        if (level.getBlockState(firstPos).equals(firstState)
                && level.getBlockState(secondPos).equals(secondState)) {
            return PlaceResult.SKIPPED;
        }
        if (!canPlaceOver(level, firstPos, firstState, maid, plan)
                || !canPlaceOver(level, secondPos, secondState, maid, plan)) {
            return PlaceResult.SKIPPED;
        }
        if (!level.getFluidState(firstPos).isEmpty() || !level.getFluidState(secondPos).isEmpty()) {
            return PlaceResult.WAITING;
        }
        if (!firstState.canSurvive(level, firstPos)) {
            return PlaceResult.SKIPPED;
        }
        if (blockedByLiving(level, maid, origin, firstPos) || blockedByLiving(level, maid, origin, secondPos)) {
            return PlaceResult.WAITING;
        }

        // Avoid neighbour shape updates until both halves exist.
        level.setBlock(firstPos, firstState, Block.UPDATE_CLIENTS);
        if (!secondState.canSurvive(level, secondPos)) {
            level.setBlock(firstPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return PlaceResult.SKIPPED;
        }
        level.setBlock(secondPos, secondState, Block.UPDATE_ALL);
        level.playSound(null, placement.pos(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS,
                0.35F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        level.sendParticles(ParticleTypes.CRIT,
                placement.pos().getX() + 0.5, placement.pos().getY() + 0.5, placement.pos().getZ() + 0.5,
                3, 0.2, 0.2, 0.2, 0.0);
        maid.swing(InteractionHand.MAIN_HAND, true);
        return PlaceResult.PLACED;
    }

    private static boolean canPlaceOver(ServerLevel level, BlockPos pos, BlockState target,
                                        EntityMaid maid, Plan plan) {
        BlockState existing = level.getBlockState(pos);
        if (existing.equals(target) || existing.isAir() || existing.canBeReplaced()) {
            return true;
        }
        if (existing.getBlock() instanceof BushBlock || existing.is(BlockTags.LEAVES)) {
            return true;
        }
        return WanderingMaidData.isCampRenovating(maid)
                && plan.palette().contains(existing.getBlock())
                && !existing.hasBlockEntity();
    }

    private static boolean blockedByLiving(ServerLevel level, EntityMaid maid, BlockPos origin, BlockPos pos) {
        AABB box = new AABB(pos);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
            if (entity instanceof LivingEntity && entity != maid && entity.isAlive()) {
                return true;
            }
        }
        if (maid.getBoundingBox().intersects(box)) {
            WanderingMaidManager.navigateTo(maid, origin.offset(HALF, 1, -2));
            return true;
        }
        return false;
    }

    private static void finish(ServerLevel level, EntityMaid maid, BlockPos origin, long gameTime) {
        BlockPos houseHome = origin.offset(HALF, 1, HALF);
        WanderingMaidData.setHome(maid, houseHome);
        WanderingMaidData.setBuildActive(maid, false);
        WanderingMaidData.setBuildDone(maid, true);
        WanderingMaidData.setCampRenovating(maid, false);
        WanderingMaidData.setCampClearPending(maid, false);
        WanderingMaidData.setNextWanderTick(maid, gameTime + 40L);
        WanderingMaidManager.applySelfReliantHome(level, maid, houseHome);
        PLAN_CACHE.remove(new PlanKey(origin, WanderingMaidData.isCampPlatform(maid)));
        // Keep the record in world data: if the maid is tamed and later expelled,
        // the camp can be checked and restored even though her NBT was cleared.
        WanderingMaidSavedData.get(level.getServer().overworld()).setCamp(maid.getUUID(),
                new WanderingMaidSavedData.CampRecord(level.dimension(), origin,
                        WanderingMaidData.isCampPlatform(maid), gameTime));
        notifyPlayer(level, maid, "message.tlm_wandering_maid.wandering.home_built",
                houseHome.getX(), houseHome.getY(), houseHome.getZ());
    }

    private static void notifyPlayer(ServerLevel level, EntityMaid maid, String key, Object... args) {
        if (!WanderingMaidConfig.WANDERING_MAID_SELF_RELIANT_NOTIFY.get()) {
            return;
        }
        WanderingMaidData.target(maid)
                .map(uuid -> level.getServer().getPlayerList().getPlayer(uuid))
                .ifPresent(player -> player.sendSystemMessage(Component.translatable(key, args)));
    }

    // ============================================================
    // Site selection
    // ============================================================

    private static Site findBuildSite(ServerLevel level, EntityMaid maid, BlockPos home) {
        int radius = WanderingMaidConfig.WANDERING_MAID_SELF_RELIANT_BUILD_SEARCH_RADIUS.get();
        for (int attempt = 0; attempt < 48; attempt++) {
            int dx = maid.getRandom().nextInt(radius * 2 + 1) - radius;
            int dz = maid.getRandom().nextInt(radius * 2 + 1) - radius;
            if (dx * dx + dz * dz < 25) {
                continue;
            }
            Site site = trySite(level, home.offset(dx, 0, dz));
            if (site != null) {
                return site;
            }
        }
        for (int r = 6; r <= radius; r += 2) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8.0;
                int dx = (int) Math.round(Math.cos(angle) * r);
                int dz = (int) Math.round(Math.sin(angle) * r);
                Site site = trySite(level, home.offset(dx, 0, dz));
                if (site != null) {
                    return site;
                }
            }
        }
        // Villages/bases can occupy the configured radius; search farther as a
        // last resort, but only accept genuinely open sites. Existing blocks
        // are never bulldozed to make room.
        int fallbackRadius = Math.max(radius, 96);
        for (int r = radius + 2; r <= fallbackRadius; r += 2) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8.0;
                int dx = (int) Math.round(Math.cos(angle) * r);
                int dz = (int) Math.round(Math.sin(angle) * r);
                Site site = trySite(level, home.offset(dx, 0, dz));
                if (site != null) {
                    return site;
                }
            }
        }
        return null;
    }

    /**
     * Validates a site using the same rule the player asked for: the camp
     * footprint (7x7) plus 3 blocks of clearance on every side (13x13), with
     * enough vertical room for the 6-block-tall camp. The ground does not have
     * to be perfectly flat or made of a particular block: if it is not flat
     * grass/dirt the camp is raised onto a platform instead of replacing it.
     */
    private static Site trySite(ServerLevel level, BlockPos center) {
        int baseFloor = topGroundY(level, center.getX(), center.getZ(),
                center.getY() + 4, center.getY() - 6);
        if (baseFloor == Integer.MIN_VALUE) {
            return null;
        }
        int originX = center.getX() - HALF;
        int originZ = center.getZ() - HALF;
        int margin = 3;
        int minX = originX - margin;
        int maxX = originX + SIZE - 1 + margin;
        int minZ = originZ - margin;
        int maxZ = originZ + SIZE - 1 + margin;
        if (baseFloor <= level.getMinBuildHeight() || baseFloor + 10 >= level.getMaxBuildHeight()) {
            return null;
        }
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(minX, baseFloor, minZ))
                || !level.getWorldBorder().isWithinBounds(
                        new BlockPos(maxX, baseFloor + 6, maxZ))) {
            return null;
        }

        Set<Block> replaceable = foundationReplaceable();
        int minGround = Integer.MAX_VALUE;
        int maxGround = Integer.MIN_VALUE;
        boolean allReplaceable = true;
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                int wx = originX + x;
                int wz = originZ + z;
                int ground = topGroundY(level, wx, wz, baseFloor + 4, baseFloor - 5);
                if (ground == Integer.MIN_VALUE) {
                    return null;
                }
                BlockState groundState = level.getBlockState(new BlockPos(wx, ground, wz));
                minGround = Math.min(minGround, ground);
                maxGround = Math.max(maxGround, ground);
                allReplaceable &= replaceable.contains(groundState.getBlock());
            }
        }
        if (minGround == Integer.MAX_VALUE || maxGround - minGround > 3) {
            return null;
        }
        boolean flush = minGround == maxGround && allReplaceable;
        int originY = flush ? maxGround : maxGround + 1;
        if (originY + 7 >= level.getMaxBuildHeight()) {
            return null;
        }

        // 13x13 clear volume: the camp footprint plus 3 blocks in every direction.
        // Margin columns only need clearance above the ground; the camp columns
        // may start at the foundation level (grass/dirt is replaceable there).
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean insideCamp = x >= originX && x < originX + SIZE
                        && z >= originZ && z < originZ + SIZE;
                int startY = insideCamp ? originY : originY + 1;
                for (int y = startY; y <= originY + 5; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.isLoaded(pos)) {
                        return null;
                    }
                    if (!level.getFluidState(pos).isEmpty()) {
                        return null;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.canBeReplaced()
                            || state.getBlock() instanceof BushBlock) {
                        continue;
                    }
                    if (insideCamp && y == originY && replaceable.contains(state.getBlock())) {
                        // The foundation is allowed to replace grass/dirt.
                        continue;
                    }
                    return null;
                }
            }
        }
        return new Site(new BlockPos(originX, originY, originZ), !flush);
    }

    private static int topGroundY(ServerLevel level, int x, int z, int startY, int minY) {
        for (int y = startY; y >= minY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isLoaded(pos)) {
                return Integer.MIN_VALUE;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.isFaceSturdy(level, pos, Direction.UP)
                    && !state.is(BlockTags.LEAVES)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static Set<Block> foundationReplaceable() {        Set<Block> blocks = new HashSet<>();
        for (String id : WanderingMaidConfig.WANDERING_MAID_CAMP_FOUNDATION_REPLACEABLE.get()) {
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location == null) {
                continue;
            }
            Block block = BuiltInRegistries.BLOCK.get(location);
            if (block != Blocks.AIR) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    // ============================================================
    // Camp plan
    // ============================================================

    private static Plan plan(ServerLevel level, BlockPos origin, boolean platform) {
        return PLAN_CACHE.computeIfAbsent(new PlanKey(origin, platform),
                key -> createCampPlan(level, origin, platform));
    }

    private static Plan createCampPlan(ServerLevel level, BlockPos origin, boolean platform) {
        StructureTemplate template = level.getStructureManager().get(CAMP_STRUCTURE).orElse(null);
        if (template == null) {
            TlmWanderingMaidMod.LOGGER.warn("Missing wandering maid camp structure {}", CAMP_STRUCTURE);
            return new Plan(List.of(), Set.of(), foundationReplaceable());
        }
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.NONE);
        // The template's local layer 1 is its ground layer. Align that layer with
        // the selected floor level, leaving local layer 0 (the authoring anchor)
        // one block below the camp.
        BlockPos templateOrigin = origin.offset(0, -1, 0);
        StructureTemplatePaletteAccessor accessor = (StructureTemplatePaletteAccessor) template;
        if (accessor.tlm_wandering_maid$palettes().isEmpty()) {
            return new Plan(List.of(), Set.of(), foundationReplaceable());
        }
        List<StructureTemplate.StructureBlockInfo> raw =
                accessor.tlm_wandering_maid$palettes().get(0).blocks();
        List<StructureTemplate.StructureBlockInfo> infos = new ArrayList<>(
                StructureTemplate.processBlockInfos(level, templateOrigin, templateOrigin, settings, raw, template));
        infos.removeIf(info -> info.state().isAir());
        infos.sort(Comparator.comparingInt(info -> info.pos().getY()));

        Set<Block> palette = new HashSet<>();
        Set<Block> replaceable = foundationReplaceable();
        List<Placement> plan = new ArrayList<>(infos.size());
        if (platform) {
            addPlatformSupport(level, origin, plan, palette);
        }
        List<Placement> attachments = new ArrayList<>();
        BlockPos sleepHead = origin.offset(3, 1, 1);
        BlockPos sleepFoot = origin.offset(3, 1, 2);
        for (StructureTemplate.StructureBlockInfo info : infos) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(info.state().getBlock());
            if (blockId == null || !blockId.getNamespace().equals("minecraft")) {
                // Drop the Love & Loathe authoring anchor (and any other modded
                // marker); it would spawn the other mod's resident/worldview.
                continue;
            }
            BlockState state = info.state();
            boolean bedding = false;
            if (state.is(Blocks.YELLOW_CARPET)) {
                if (info.pos().equals(sleepHead)) {
                    state = sleepingBag(BedPart.HEAD);
                    bedding = true;
                } else if (info.pos().equals(sleepFoot)) {
                    state = sleepingBag(BedPart.FOOT);
                    bedding = true;
                }
            }
            boolean replaceSolid = info.pos().getY() <= origin.getY() || bedding;
            Placement placement = new Placement(info.pos(), state, replaceSolid);
            palette.add(state.getBlock());
            if (isAttachment(state)) {
                attachments.add(placement);
            } else {
                plan.add(placement);
            }
        }
        plan.sort(Comparator.comparingInt(placement -> placement.pos().getY()));
        if (platform) {
            addPlatformAccess(level, origin, plan, palette);
        }
        attachments.sort(Comparator.comparingInt(placement -> placement.pos().getY()));
        plan.addAll(attachments);
        return new Plan(plan, palette, replaceable);
    }

    /** Fills the air under a raised foundation down to the existing ground. */
    private static void addPlatformSupport(ServerLevel level, BlockPos origin,
                                           List<Placement> plan, Set<Block> palette) {
        Block filler = configuredBlock(
                WanderingMaidConfig.WANDERING_MAID_CAMP_PLATFORM_FILLER.get(), Blocks.DIRT);
        palette.add(filler);
        BlockState fillState = filler.defaultBlockState();
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                int wx = origin.getX() + x;
                int wz = origin.getZ() + z;
                int groundY = groundBelow(level, wx, origin.getY() - 1, wz);
                if (groundY == Integer.MIN_VALUE) {
                    continue;
                }
                for (int y = origin.getY() - 1; y > groundY; y--) {
                    BlockPos pos = new BlockPos(wx, y, wz);
                    if (level.isLoaded(pos)
                            && (level.getBlockState(pos).isAir()
                                || level.getBlockState(pos).canBeReplaced())) {
                        plan.add(new Placement(pos, fillState, false));
                    }
                }
            }
        }
    }

    /** Adds a climbable stair/slab at the front edge of a raised foundation. */
    private static void addPlatformAccess(ServerLevel level, BlockPos origin,
                                          List<Placement> plan, Set<Block> palette) {
        Block stairBlock = configuredBlock(
                WanderingMaidConfig.WANDERING_MAID_CAMP_PLATFORM_STAIRS.get(), Blocks.COBBLESTONE_STAIRS);
        Block slabBlock = configuredBlock(
                WanderingMaidConfig.WANDERING_MAID_CAMP_PLATFORM_SLAB.get(), Blocks.COBBLESTONE_SLAB);
        if (!(stairBlock instanceof StairBlock)) {
            stairBlock = Blocks.COBBLESTONE_STAIRS;
        }
        if (!(slabBlock instanceof SlabBlock)) {
            slabBlock = Blocks.COBBLESTONE_SLAB;
        }
        palette.add(stairBlock);
        palette.add(slabBlock);
        Block filler = configuredBlock(
                WanderingMaidConfig.WANDERING_MAID_CAMP_PLATFORM_FILLER.get(), Blocks.DIRT);
        BlockState stair = stairState(stairBlock);
        BlockState slab = slabState(slabBlock);
        int x = origin.getX() + HALF;
        int z = origin.getZ() - 1;
        BlockPos stairPos = new BlockPos(x, origin.getY(), z);
        BlockPos slabPos = new BlockPos(x, origin.getY(), z - 1);
        int frontGround = groundBelow(level, x, origin.getY() - 1, z);
        if (frontGround == Integer.MIN_VALUE || origin.getY() - frontGround > 1) {
            // A cliff or a drop in front of the platform: skip the access blocks.
            return;
        }
        plan.add(new Placement(stairPos, stair, false));
        int slabGround = groundBelow(level, x, origin.getY() - 1, z - 1);
        if (slabGround != Integer.MIN_VALUE && origin.getY() - slabGround <= 1) {
            plan.add(new Placement(slabPos, slab, false));
        }
        // Support the access blocks above the surrounding ground if it is lower.
        if (level.isLoaded(stairPos.below()) && level.getBlockState(stairPos.below()).isAir()) {
            plan.add(new Placement(stairPos.below(), filler.defaultBlockState(), false));
        }
    }

    private static BlockState stairState(Block block) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(StairBlock.FACING)) {
            state = state.setValue(StairBlock.FACING, Direction.SOUTH);
        }
        if (state.hasProperty(StairBlock.HALF)) {
            state = state.setValue(StairBlock.HALF, Half.BOTTOM);
        }
        if (state.hasProperty(StairBlock.SHAPE)) {
            state = state.setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        }
        if (state.hasProperty(StairBlock.WATERLOGGED)) {
            state = state.setValue(StairBlock.WATERLOGGED, false);
        }
        return state;
    }

    private static BlockState slabState(Block block) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(SlabBlock.TYPE)) {
            state = state.setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        }
        if (state.hasProperty(SlabBlock.WATERLOGGED)) {
            state = state.setValue(SlabBlock.WATERLOGGED, false);
        }
        return state;
    }

    private static Block configuredBlock(String id, Block fallback) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            return fallback;
        }
        Block block = BuiltInRegistries.BLOCK.get(location);
        return block == Blocks.AIR ? fallback : block;
    }

    /** Topmost sturdy ground at or below {@code startY}, or MIN_VALUE if none. */
    private static int groundBelow(ServerLevel level, int x, int startY, int z) {
        for (int y = startY; y >= startY - 4; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isLoaded(pos)) {
                return Integer.MIN_VALUE;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.isFaceSturdy(level, pos, Direction.UP)
                    && !state.is(BlockTags.LEAVES)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static BlockState sleepingBag(BedPart part) {
        return ModBlocks.MAID_SLEEPING_BAG.get().defaultBlockState()
                .setValue(MaidSleepingBagBlock.FACING, Direction.NORTH)
                .setValue(MaidSleepingBagBlock.PART, part);
    }

    private static boolean hasLegacyCampBedding(ServerLevel level, BlockPos origin) {
        BlockPos head = origin.offset(3, 1, 1);
        BlockPos foot = origin.offset(3, 1, 2);
        BlockState headState = level.getBlockState(head);
        BlockState footState = level.getBlockState(foot);
        return (headState.is(Blocks.YELLOW_CARPET) && footState.is(Blocks.YELLOW_CARPET))
                || (headState.is(ModBlocks.MAID_SLEEPING_BAG.get())
                    && footState.is(ModBlocks.MAID_SLEEPING_BAG.get()));
    }

    private static boolean isAttachment(BlockState state) {
        return state.getBlock() instanceof LanternBlock
                || state.getBlock() instanceof TrapDoorBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.BannerBlock;
    }

    private static void applyContainerLoot(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(CAMP_LOOT, level.getRandom().nextLong());
        }
    }

    private record Placement(BlockPos pos, BlockState state, boolean replaceSolid) {
    }

    private record Site(BlockPos origin, boolean platform) {
    }

    private record PlanKey(BlockPos origin, boolean platform) {
    }

    private record Plan(List<Placement> placements, Set<Block> palette, Set<Block> foundationReplaceable) {
    }

    private enum PlaceResult {
        PLACED,
        SKIPPED,
        WAITING
    }
}
