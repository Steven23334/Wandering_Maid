package com.github.steven23334.tlm_wandering_maid.compat.wandering;

import com.github.steven23334.tlm_wandering_maid.TlmWanderingMaidMod;
import com.github.steven23334.tlm_wandering_maid.init.InitAttachTypes;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.Optional;
import java.util.UUID;

public final class WanderingMaidData {
    private static final String PREFIX = TlmWanderingMaidMod.MOD_ID + ":wandering_maid_";
    private static final String SPECIAL = PREFIX + "special";
    private static final String STATE = PREFIX + "state";
    private static final String TARGET = PREFIX + "target";
    private static final String ARRIVALS = PREFIX + "arrivals";
    private static final String STATE_SINCE = PREFIX + "state_since";
    private static final String LAST_PROGRESS = PREFIX + "last_progress";
    private static final String CLOSEST_DISTANCE = PREFIX + "closest_distance";
    private static final String ACCEPT_AUTHORIZED = PREFIX + "accept_authorized";
    private static final String REJECT_AT = PREFIX + "reject_at";   // ★ 新增
    private static final String HOME = PREFIX + "home";             // ★ 新增
    private static final String NEXT_WANDER = PREFIX + "next_wander"; // ★ 新增
    private static final String BUILD_ACTIVE = PREFIX + "build_active";
    private static final String BUILD_DONE = PREFIX + "build_done";
    private static final String BUILD_ORIGIN = PREFIX + "build_origin";
    private static final String BUILD_INDEX = PREFIX + "build_index";
    private static final String BUILD_NEXT_TICK = PREFIX + "build_next_tick";
    private static final String CAMP_BUILD = PREFIX + "camp_build";
    private static final String CAMP_PLATFORM = PREFIX + "camp_platform";
    private static final String CAMP_RENOVATING = PREFIX + "camp_renovating";
    private static final String CAMP_CLEAR_PENDING = PREFIX + "camp_clear_pending";
    private static final String CAMP_BUILD_ALLOWED = PREFIX + "camp_build_allowed";
    private static final String TAMEABLE = PREFIX + "tameable";
    private static final String ADOPTED_FROM_REJECTION = PREFIX + "adopted_from_rejection";
    private static final String ADOPTED_BY = PREFIX + "adopted_by";
    private static final String ADOPTED_AT = PREFIX + "adopted_at";
    private static final String RELEASED = PREFIX + "released";
    private static final String RELEASE_SOURCE = PREFIX + "release_source";
    private static final String RELEASE_AT = PREFIX + "release_at";
    private static final String RELEASE_RESULT = PREFIX + "release_result";

    private WanderingMaidData() {
    }

    public static void initialize(EntityMaid maid, UUID target, long gameTime) {
        clear(maid);
        CompoundTag tag = maid.getPersistentData();
        tag.putBoolean(SPECIAL, true);
        maid.setData(InitAttachTypes.SYNCED_WANDERING_SPECIAL, true);
        tag.putUUID(TARGET, target);
        tag.putInt(ARRIVALS, 0);
        setState(maid, WanderingMaidState.APPROACHING, gameTime);
    }

    public static boolean isSpecial(EntityMaid maid) {
        return maid.getData(InitAttachTypes.SYNCED_WANDERING_SPECIAL)
                || maid.getPersistentData().getBoolean(SPECIAL);
    }

    public static boolean mayAccept(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(ACCEPT_AUTHORIZED);
    }

    public static void setAcceptAuthorized(EntityMaid maid, boolean authorized) {
        if (authorized) {
            maid.getPersistentData().putBoolean(ACCEPT_AUTHORIZED, true);
        } else {
            maid.getPersistentData().remove(ACCEPT_AUTHORIZED);
        }
    }

    public static Optional<UUID> target(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        return tag.hasUUID(TARGET) ? Optional.of(tag.getUUID(TARGET)) : Optional.empty();
    }

    public static WanderingMaidState state(EntityMaid maid) {
        return WanderingMaidState.parse(maid.getPersistentData().getString(STATE));
    }

    public static void setState(EntityMaid maid, WanderingMaidState state, long gameTime) {
        CompoundTag tag = maid.getPersistentData();
        tag.putString(STATE, state.name());
        tag.putLong(STATE_SINCE, gameTime);
        tag.putLong(LAST_PROGRESS, gameTime);
        tag.putDouble(CLOSEST_DISTANCE, Double.MAX_VALUE);
    }

    public static int arrivals(EntityMaid maid) {
        return maid.getPersistentData().getInt(ARRIVALS);
    }

    public static void incrementArrivals(EntityMaid maid) {
        int value = arrivals(maid) + 1;
        maid.getPersistentData().putInt(ARRIVALS, value);
    }

    public static long stateSince(EntityMaid maid) {
        return maid.getPersistentData().getLong(STATE_SINCE);
    }

    /** 读取「被拒绝的那一刻」的 gameTime；从未拒绝过返回 0。 */
    public static long rejectAt(EntityMaid maid) {
        return maid.getPersistentData().getLong(REJECT_AT);
    }

    /**
     * 标记「被拒绝的那一刻」。幂等：只写入一次，后续调用不覆盖。
     * 这样「主动拒绝」和「自动过期」两条路径共享同一个起点，
     * 跨 LEAVING / REJECTED 两个状态都能正确计时。
     */
    public static void markRejectAt(EntityMaid maid, long gameTime) {
        CompoundTag tag = maid.getPersistentData();
        if (!tag.contains(REJECT_AT, Tag.TAG_LONG)) {
            tag.putLong(REJECT_AT, gameTime);
        }
    }

    /** The home position of a self-reliant wandering maid. */
    public static Optional<BlockPos> home(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        return tag.contains(HOME, Tag.TAG_INT_ARRAY)
                ? NbtUtils.readBlockPos(tag, HOME)
                : Optional.empty();
    }

    public static void setHome(EntityMaid maid, BlockPos pos) {
        maid.getPersistentData().put(HOME, NbtUtils.writeBlockPos(pos));
    }

    public static long nextWanderTick(EntityMaid maid) {
        return maid.getPersistentData().getLong(NEXT_WANDER);
    }

    public static void setNextWanderTick(EntityMaid maid, long gameTime) {
        maid.getPersistentData().putLong(NEXT_WANDER, gameTime);
    }

    public static boolean isBuildActive(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(BUILD_ACTIVE);
    }

    public static void setBuildActive(EntityMaid maid, boolean active) {
        maid.getPersistentData().putBoolean(BUILD_ACTIVE, active);
    }

    public static boolean isBuildDone(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(BUILD_DONE);
    }

    public static void setBuildDone(EntityMaid maid, boolean done) {
        maid.getPersistentData().putBoolean(BUILD_DONE, done);
    }

    public static Optional<BlockPos> buildOrigin(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        return tag.contains(BUILD_ORIGIN, Tag.TAG_INT_ARRAY)
                ? NbtUtils.readBlockPos(tag, BUILD_ORIGIN)
                : Optional.empty();
    }

    public static void setBuildOrigin(EntityMaid maid, BlockPos pos) {
        maid.getPersistentData().put(BUILD_ORIGIN, NbtUtils.writeBlockPos(pos));
    }

    public static int buildIndex(EntityMaid maid) {
        return maid.getPersistentData().getInt(BUILD_INDEX);
    }

    public static void setBuildIndex(EntityMaid maid, int index) {
        maid.getPersistentData().putInt(BUILD_INDEX, index);
    }

    public static long buildNextTick(EntityMaid maid) {
        return maid.getPersistentData().getLong(BUILD_NEXT_TICK);
    }

    public static void setBuildNextTick(EntityMaid maid, long gameTime) {
        maid.getPersistentData().putLong(BUILD_NEXT_TICK, gameTime);
    }

    public static boolean isCampBuild(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(CAMP_BUILD);
    }

    public static void setCampBuild(EntityMaid maid, boolean camp) {
        maid.getPersistentData().putBoolean(CAMP_BUILD, camp);
    }

    public static boolean isCampPlatform(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(CAMP_PLATFORM);
    }

    public static void setCampPlatform(EntityMaid maid, boolean platform) {
        maid.getPersistentData().putBoolean(CAMP_PLATFORM, platform);
    }

    /** Whether the current build is repairing an existing camp instead of raising a new one. */
    public static boolean isCampRenovating(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(CAMP_RENOVATING);
    }

    public static void setCampRenovating(EntityMaid maid, boolean renovating) {
        maid.getPersistentData().putBoolean(CAMP_RENOVATING, renovating);
    }

    /** A rebuild was requested while the camp chunk was unloaded; clear it once loaded. */
    public static boolean isCampClearPending(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(CAMP_CLEAR_PENDING);
    }

    public static void setCampClearPending(EntityMaid maid, boolean pending) {
        maid.getPersistentData().putBoolean(CAMP_CLEAR_PENDING, pending);
    }

    /** Gates all camp construction for this maid (used by the post-expulsion player toggle). */
    public static boolean isCampBuildAllowed(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        return !tag.contains(CAMP_BUILD_ALLOWED) || tag.getBoolean(CAMP_BUILD_ALLOWED);
    }

    public static void setCampBuildAllowed(EntityMaid maid, boolean allowed) {
        maid.getPersistentData().putBoolean(CAMP_BUILD_ALLOWED, allowed);
    }

    public static void clearBuild(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        tag.remove(BUILD_ACTIVE);
        tag.remove(BUILD_DONE);
        tag.remove(BUILD_ORIGIN);
        tag.remove(BUILD_INDEX);
        tag.remove(BUILD_NEXT_TICK);
        tag.remove(CAMP_BUILD);
        tag.remove(CAMP_PLATFORM);
        tag.remove(CAMP_RENOVATING);
        tag.remove(CAMP_CLEAR_PENDING);
    }

    /** Whether the rejected/self-reliant maid can be re-tamed with cake. */
    public static boolean isTameable(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        return !tag.contains(TAMEABLE) || tag.getBoolean(TAMEABLE);
    }

    public static void setTameable(EntityMaid maid, boolean tameable) {
        maid.getPersistentData().putBoolean(TAMEABLE, tameable);
    }

    /** Initializes a released/expelled maid for the settlement flow. */
    public static void initializeReleased(EntityMaid maid, UUID target, long gameTime, String source) {
        clear(maid);
        CompoundTag tag = maid.getPersistentData();
        tag.putBoolean(SPECIAL, true);
        maid.setData(InitAttachTypes.SYNCED_WANDERING_SPECIAL, true);
        tag.putUUID(TARGET, target);
        tag.putInt(ARRIVALS, 0);
        setTameable(maid, true);
        setState(maid, WanderingMaidState.SELF_RELIANT, gameTime);
        markReleased(maid, source, gameTime, "settling");
    }

    /** Records that a rejected/self-reliant maid was re-tamed by a player. */
    public static void markAdopted(EntityMaid maid, UUID player, long gameTime) {
        CompoundTag tag = maid.getPersistentData();
        tag.putBoolean(ADOPTED_FROM_REJECTION, true);
        tag.putUUID(ADOPTED_BY, player);
        tag.putLong(ADOPTED_AT, gameTime);
    }

    public static boolean wasAdoptedFromRejection(EntityMaid maid) {
        return maid.getPersistentData().getBoolean(ADOPTED_FROM_REJECTION);
    }

    /** Records the release/expel source and whether settlement or wild fallback happened. */
    public static void markReleased(EntityMaid maid, String source, long gameTime, String result) {
        CompoundTag tag = maid.getPersistentData();
        tag.putBoolean(RELEASED, true);
        tag.putString(RELEASE_SOURCE, source);
        tag.putLong(RELEASE_AT, gameTime);
        tag.putString(RELEASE_RESULT, result);
    }

    public static String releaseSource(EntityMaid maid) {
        return maid.getPersistentData().getString(RELEASE_SOURCE);
    }

    public static String releaseResult(EntityMaid maid) {
        return maid.getPersistentData().getString(RELEASE_RESULT);
    }

    public static long lastProgress(EntityMaid maid) {
        return maid.getPersistentData().getLong(LAST_PROGRESS);
    }

    public static double closestDistance(EntityMaid maid) {
        return maid.getPersistentData().getDouble(CLOSEST_DISTANCE);
    }

    public static void recordProgress(EntityMaid maid, double distanceSqr, long gameTime) {
        CompoundTag tag = maid.getPersistentData();
        tag.putDouble(CLOSEST_DISTANCE, distanceSqr);
        tag.putLong(LAST_PROGRESS, gameTime);
    }

    public static void clear(EntityMaid maid) {
        CompoundTag tag = maid.getPersistentData();
        maid.setData(InitAttachTypes.SYNCED_WANDERING_SPECIAL, false);
        tag.remove(SPECIAL);
        tag.remove(STATE);
        tag.remove(TARGET);
        tag.remove(ARRIVALS);
        tag.remove(STATE_SINCE);
        tag.remove(LAST_PROGRESS);
        tag.remove(CLOSEST_DISTANCE);
        tag.remove(ACCEPT_AUTHORIZED);
        tag.remove(REJECT_AT);   // ★ 新增
        tag.remove(HOME);        // ★ 新增
        tag.remove(NEXT_WANDER); // ★ 新增
        tag.remove(BUILD_ACTIVE);
        tag.remove(BUILD_DONE);
        tag.remove(BUILD_ORIGIN);
        tag.remove(BUILD_INDEX);
        tag.remove(BUILD_NEXT_TICK);
        tag.remove(CAMP_BUILD);
        tag.remove(CAMP_PLATFORM);
        tag.remove(CAMP_RENOVATING);
        tag.remove(CAMP_CLEAR_PENDING);
        tag.remove(CAMP_BUILD_ALLOWED);
        tag.remove(TAMEABLE);
        tag.remove(ADOPTED_FROM_REJECTION);
        tag.remove(ADOPTED_BY);
        tag.remove(ADOPTED_AT);
        tag.remove(RELEASED);
        tag.remove(RELEASE_SOURCE);
        tag.remove(RELEASE_AT);
        tag.remove(RELEASE_RESULT);
    }
}