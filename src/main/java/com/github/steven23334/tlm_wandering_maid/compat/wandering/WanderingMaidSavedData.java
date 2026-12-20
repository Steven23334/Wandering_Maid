package com.github.steven23334.tlm_wandering_maid.compat.wandering;

import com.github.steven23334.tlm_wandering_maid.config.WanderingMaidConfig; // ★ 新增导入
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class WanderingMaidSavedData extends SavedData {
    public static final String DATA_NAME = "tlm_wandering_maid_wandering";

    /** ★ per-player 计时器：玩家 UUID → 下次允许触发事件的 gameTime */
    private final Map<UUID, Long> nextAttemptTicks = new HashMap<>();
    private final Map<UUID, List<String>> skinPools = new HashMap<>();

    // ★ 将原来的 Set<UUID> disabledPlayers 替换为 Map 记录玩家明确的选择
    private final Map<UUID, Boolean> playerToggles = new HashMap<>();

    /** Completed camp records, keyed by the maid's UUID so they survive taming/expulsion. */
    private final Map<UUID, CampRecord> camps = new HashMap<>();

    /** Per-player "allow camp building after expulsion" overrides. */
    private final Map<UUID, Boolean> campBuildAfterExpelToggles = new HashMap<>();

    /** A camp that was fully built for a maid, kept across adoption so expulsion can restore it. */
    public record CampRecord(ResourceKey<Level> dimension, BlockPos origin, boolean platform, long builtAt) {
    }

    public static WanderingMaidSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(WanderingMaidSavedData::new,
                        WanderingMaidSavedData::load,
                        null),
                DATA_NAME);
    }

    public static WanderingMaidSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        WanderingMaidSavedData data = new WanderingMaidSavedData();

        // 兼容旧存档：曾经写过的单值 "NextAttemptTick" 被忽略（无 per-player 归属，只能丢弃）
        // 新版写 "NextAttemptTicks" 列表
        ListTag attempts = tag.getList("NextAttemptTicks", Tag.TAG_COMPOUND);
        for (int i = 0; i < attempts.size(); i++) {
            CompoundTag entry = attempts.getCompound(i);
            if (entry.hasUUID("Player")) {
                data.nextAttemptTicks.put(entry.getUUID("Player"), entry.getLong("Tick"));
            }
        }

        ListTag pools = tag.getList("SkinPools", Tag.TAG_COMPOUND);
        for (int i = 0; i < pools.size(); i++) {
            CompoundTag entry = pools.getCompound(i);
            if (!entry.hasUUID("Player")) {
                continue;
            }
            ListTag models = entry.getList("Models", Tag.TAG_STRING);
            List<String> ids = new ArrayList<>();
            for (int j = 0; j < models.size(); j++) {
                ids.add(models.getString(j));
            }
            data.skinPools.put(entry.getUUID("Player"), ids);
        }

        // ★ 1. 读取新版玩家选择记录
        ListTag toggles = tag.getList("PlayerToggles", Tag.TAG_COMPOUND);
        for (int i = 0; i < toggles.size(); i++) {
            CompoundTag entry = toggles.getCompound(i);
            if (entry.hasUUID("Player")) {
                data.playerToggles.put(entry.getUUID("Player"), entry.getBoolean("Enabled"));
            }
        }

        // ★ 2. 兼容旧存档中的黑名单（如果读到旧的黑名单，说明玩家当时是关闭的）
        ListTag disabled = tag.getList("DisabledPlayers", Tag.TAG_COMPOUND);
        for (int i = 0; i < disabled.size(); i++) {
            CompoundTag entry = disabled.getCompound(i);
            if (entry.hasUUID("Player")) {
                // 旧存档里在黑名单 = 明确关闭
                data.playerToggles.put(entry.getUUID("Player"), false);
            }
        }

        // Camp records are deliberately not cleared when a maid is adopted, so a later
        // expulsion can find and restore the camp she left behind.
        ListTag campTags = tag.getList("Camps", Tag.TAG_COMPOUND);
        for (int i = 0; i < campTags.size(); i++) {
            CompoundTag entry = campTags.getCompound(i);
            if (!entry.hasUUID("Maid")) {
                continue;
            }
            ResourceLocation dimensionId = ResourceLocation.tryParse(entry.getString("Dimension"));
            if (dimensionId == null || !entry.contains("Origin", Tag.TAG_LONG)) {
                continue;
            }
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
            data.camps.put(entry.getUUID("Maid"), new CampRecord(
                    dimension, BlockPos.of(entry.getLong("Origin")), entry.getBoolean("Platform"),
                    entry.getLong("BuiltAt")));
        }

        ListTag campToggles = tag.getList("CampBuildAfterExpel", Tag.TAG_COMPOUND);
        for (int i = 0; i < campToggles.size(); i++) {
            CompoundTag entry = campToggles.getCompound(i);
            if (entry.hasUUID("Player")) {
                data.campBuildAfterExpelToggles.put(entry.getUUID("Player"), entry.getBoolean("Enabled"));
            }
        }

        return data;
    }

    @Override
    public @NotNull CompoundTag save(CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        ListTag attempts = new ListTag();
        nextAttemptTicks.forEach((uuid, tick) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", uuid);
            entry.putLong("Tick", tick);
            attempts.add(entry);
        });
        tag.put("NextAttemptTicks", attempts);

        ListTag pools = new ListTag();
        skinPools.forEach((player, models) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", player);
            ListTag modelTags = new ListTag();
            models.forEach(id -> modelTags.add(StringTag.valueOf(id)));
            entry.put("Models", modelTags);
            pools.add(entry);
        });
        tag.put("SkinPools", pools);

        // ★ 3. 保存新版玩家选择记录
        ListTag toggles = new ListTag();
        playerToggles.forEach((uuid, enabled) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", uuid);
            entry.putBoolean("Enabled", enabled);
            toggles.add(entry);
        });
        tag.put("PlayerToggles", toggles);

        // 注意：不再写入 DisabledPlayers，因为已经迁移到了 PlayerToggles 中

        ListTag campTags = new ListTag();
        camps.forEach((maid, record) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Maid", maid);
            entry.putString("Dimension", record.dimension().location().toString());
            entry.putLong("Origin", record.origin().asLong());
            entry.putBoolean("Platform", record.platform());
            entry.putLong("BuiltAt", record.builtAt());
            campTags.add(entry);
        });
        tag.put("Camps", campTags);

        ListTag campToggles = new ListTag();
        campBuildAfterExpelToggles.forEach((uuid, enabled) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", uuid);
            entry.putBoolean("Enabled", enabled);
            campToggles.add(entry);
        });
        tag.put("CampBuildAfterExpel", campToggles);

        return tag;
    }

    /** 读某个玩家的下次触发时刻；没记录过返回 0。 */
    public long nextAttemptTick(UUID player) {
        return nextAttemptTicks.getOrDefault(player, 0L);
    }

    /** 写某个玩家的下次触发时刻。 */
    public void setNextAttemptTick(UUID player, long value) {
        nextAttemptTicks.put(player, value);
        setDirty();
    }

    /** 清理某个玩家的记录（可选：玩家被 ban / 永久移除时可调用）。 */
    public void clearNextAttempt(UUID player) {
        if (nextAttemptTicks.remove(player) != null) {
            setDirty();
        }
    }

    public List<String> skinPool(UUID player) {
        return List.copyOf(skinPools.getOrDefault(player, List.of()));
    }

    public void setSkinPool(UUID player, Collection<String> models) {
        Set<String> distinct = new LinkedHashSet<>(models);
        if (distinct.isEmpty()) {
            skinPools.remove(player);
        } else {
            skinPools.put(player, List.copyOf(distinct));
        }
        setDirty();
    }

    /**
     * 获取玩家个人开关状态：
     * 如果玩家手动设置过，返回玩家的设置；
     * 否则，返回服务端配置文件里的默认值。
     */
    public boolean isEnabledFor(UUID player) {
        Boolean toggle = playerToggles.get(player);
        if (toggle != null) {
            return toggle;
        }
        return WanderingMaidConfig.WANDERING_MAID_DEFAULT_ENABLED.get();
    }

    /**
     * 设置玩家个人开关状态并保存
     */
    public void setEnabledFor(UUID player, boolean enabled) {
        playerToggles.put(player, enabled);
        setDirty();
    }

    /** The last fully built camp for this maid, if any. Records survive adoption. */
    public Optional<CampRecord> camp(UUID maid) {
        return Optional.ofNullable(camps.get(maid));
    }

    public void setCamp(UUID maid, CampRecord record) {
        camps.put(maid, record);
        setDirty();
    }

    public void removeCamp(UUID maid) {
        if (camps.remove(maid) != null) {
            setDirty();
        }
    }

    /**
     * Whether the player allows the mod to check and restore/build a camp after
     * expelling a maid. Defaults to the server-side config value.
     */
    public boolean isCampBuildAfterExpel(UUID player) {
        Boolean toggle = campBuildAfterExpelToggles.get(player);
        if (toggle != null) {
            return toggle;
        }
        return WanderingMaidConfig.WANDERING_MAID_CAMP_BUILD_AFTER_EXPEL_DEFAULT.get();
    }

    public void setCampBuildAfterExpel(UUID player, boolean enabled) {
        campBuildAfterExpelToggles.put(player, enabled);
        setDirty();
    }
}