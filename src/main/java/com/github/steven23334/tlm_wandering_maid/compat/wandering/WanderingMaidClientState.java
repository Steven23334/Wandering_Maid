package com.github.steven23334.tlm_wandering_maid.compat.wandering;

import java.util.Collection;
import java.util.List;

/**
 * Client-side cache of the local player's wandering maid settings.
 *
 * <p>This class intentionally has no client-only imports so the sync packet handler
 * can be registered on both sides. The values are filled by the server through
 * {@code SyncWanderingMaidStateS2CPacket} on login and whenever the player changes
 * the toggle or the skin pool.</p>
 */
public final class WanderingMaidClientState {
    private static boolean enabled;
    private static boolean campBuildAfterExpel;
    private static List<String> skinPool = List.of();
    private static boolean synced;

    private WanderingMaidClientState() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isCampBuildAfterExpel() {
        return campBuildAfterExpel;
    }

    public static List<String> skinPool() {
        return skinPool;
    }

    /** Whether the server has sent the player's settings at least once. */
    public static boolean isSynced() {
        return synced;
    }

    /** Local optimistic update; the server confirms it via a sync packet. */
    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /** Local optimistic update; the server confirms it via a sync packet. */
    public static void setCampBuildAfterExpel(boolean value) {
        campBuildAfterExpel = value;
    }

    /** Local update after the skin pool screen saves. */
    public static void setSkinPool(Collection<String> models) {
        skinPool = List.copyOf(models);
    }

    public static void apply(boolean enabledValue, Collection<String> models,
                             boolean campBuildAfterExpelValue) {
        enabled = enabledValue;
        campBuildAfterExpel = campBuildAfterExpelValue;
        skinPool = List.copyOf(models);
        synced = true;
    }

    public static void reset() {
        enabled = false;
        campBuildAfterExpel = false;
        skinPool = List.of();
        synced = false;
    }
}
