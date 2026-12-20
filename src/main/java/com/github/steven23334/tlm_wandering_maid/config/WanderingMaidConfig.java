package com.github.steven23334.tlm_wandering_maid.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class WanderingMaidConfig {
    public static final ModConfigSpec SPEC;

    // ===== Master switches =====
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_ENABLED;
    public static final ModConfigSpec.BooleanValue WANDERING_TRADER_MAID_TRADE_ENABLED;

    // ===== Wandering maid =====
    public static final ModConfigSpec.IntValue WANDERING_MAID_INTERVAL_MINUTES;
    public static final ModConfigSpec.IntValue WANDERING_MAID_SPAWN_CHANCE;
    public static final ModConfigSpec.IntValue WANDERING_MAID_COUNT;
    public static final ModConfigSpec.IntValue WANDERING_MAID_MAX_ALIVE;
    /** ★ Added: whether rejected wandering maids are cleaned up automatically. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_REJECTED_CLEANUP_ENABLED;
    /** ★ Added: how many seconds a rejected wandering maid is kept before cleanup. */
    public static final ModConfigSpec.IntValue WANDERING_MAID_REJECTED_CLEANUP_DELAY_SECONDS;
    /** ★ Added: whether rejected wandering maids settle and live on their own. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_SELF_RELIANT_ENABLED;
    /** ★ Added: maximum wander distance from a self-reliant maid's home. */
    public static final ModConfigSpec.IntValue WANDERING_MAID_SELF_RELIANT_HOME_RADIUS;
    /** ★ Added: maximum number of self-reliant maids in the world. */
    public static final ModConfigSpec.IntValue WANDERING_MAID_SELF_RELIANT_MAX_ALIVE;
    /** ★ Added: whether players are told where a wandering maid settled. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_SELF_RELIANT_NOTIFY;
    /** ★ Added: whether rejected/self-reliant maids can be re-tamed with cake. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_SELF_RELIANT_TAMEABLE;
    /** ★ Added: whether released/expelled maids enter the settlement flow. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_RELEASED_SETTLE;
    /** ★ Added: whether self-reliant maids build a small house. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_SELF_RELIANT_BUILD_HOME;
    /** ★ Added: ticks between house block placements. */
    public static final ModConfigSpec.IntValue WANDERING_MAID_SELF_RELIANT_BUILD_INTERVAL_TICKS;
    /** ★ Added: radius searched for a flat building site. */
    public static final ModConfigSpec.IntValue WANDERING_MAID_SELF_RELIANT_BUILD_SEARCH_RADIUS;
    /** Camp integrity below this percentage is rebuilt instead of renovated. */
    public static final ModConfigSpec.IntValue WANDERING_MAID_CAMP_INTEGRITY_THRESHOLD_PERCENT;
    /** Blocks the camp foundation may replace when building on natural ground. */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WANDERING_MAID_CAMP_FOUNDATION_REPLACEABLE;
    /** Block used to fill the gap under a platform foundation. */
    public static final ModConfigSpec.ConfigValue<String> WANDERING_MAID_CAMP_PLATFORM_FILLER;
    /** Stairs used to climb onto a raised platform foundation. */
    public static final ModConfigSpec.ConfigValue<String> WANDERING_MAID_CAMP_PLATFORM_STAIRS;
    /** Slab used next to the platform stairs. */
    public static final ModConfigSpec.ConfigValue<String> WANDERING_MAID_CAMP_PLATFORM_SLAB;
    /** Default for the per-player "build camp after expulsion" config-book toggle. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_CAMP_BUILD_AFTER_EXPEL_DEFAULT;
    /** ★ Added: whether adopting a wandering maid grants a random gift. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_ADOPT_GIFT_ENABLED;
    /** ★ Added: whether killing a wandering maid grants extra random drops. */
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_DEATH_DROP_ENABLED;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WANDERING_MAID_DROP_BLACKLIST;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WANDERING_MAID_DROP_WHITELIST;
    public static final ModConfigSpec.BooleanValue WANDERING_MAID_DEFAULT_ENABLED;

    // ===== Wandering trader maid trade (outer group) =====
    public static final ModConfigSpec.IntValue WANDERING_TRADER_MAID_TRADE_WEIGHT;
    public static final ModConfigSpec.IntValue WANDERING_TRADER_MAID_TRADE_PRICE_MIN;
    public static final ModConfigSpec.IntValue WANDERING_TRADER_MAID_TRADE_PRICE_MAX;
    public static final ModConfigSpec.BooleanValue WANDERING_TRADER_MAID_FREE_ON_TRADER_DEATH;
    public static final ModConfigSpec.IntValue WANDERING_TRADER_MAID_TRADE_RESTOCK_TIMES;

    // ===== Maid sale rewards (inner group, nested in the trade group) =====
    public static final ModConfigSpec.ConfigValue<String> WANDERING_TRADER_MAID_SELL_REWARD_MAIN_ITEM;
    public static final ModConfigSpec.IntValue WANDERING_TRADER_MAID_SELL_REWARD_MAIN_COUNT;
    public static final ModConfigSpec.BooleanValue WANDERING_TRADER_MAID_SELL_REWARD_MAIN_ONLY_IF_MISSING;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WANDERING_TRADER_MAID_SELL_REWARD_EXTRA_ITEMS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        // ===== Master switches =====
        builder.comment("Master switches")
                .translation("tlm_wandering_maid.configuration.masterSwitches")
                .push("master_switches");

        WANDERING_MAID_ENABLED = builder
                .comment("Master switch for the wandering maid feature. When disabled, wandering maids no longer spawn automatically, "
                        + "but the /tlm_wandering_maid wanderingmaid spawn command still works. Existing wandering maids are unaffected, "
                        + "keep running their state machines, and can still be interacted with and adopted.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidEnabled")
                .define("wanderingMaidEnabled", true);

        WANDERING_TRADER_MAID_TRADE_ENABLED = builder
                .comment("Master switch for wandering trader maid trading. When disabled, no new stock maids are generated, "
                        + "no extra trader offers are added, and the Maid Trade button is hidden. "
                        + "Existing stock maids and already injected trade offers remain in the world.")
                .translation("tlm_wandering_maid.configuration.wanderingTraderMaidTradeEnabled")
                .define("wanderingTraderMaidTradeEnabled", true);

        builder.pop();

        // ===== Wandering maid =====
        builder.comment("Wandering maid event settings")
                .translation("tlm_wandering_maid.configuration.wanderingMaid")
                .push("wandering_maid");

        WANDERING_MAID_DEFAULT_ENABLED = builder
                .comment("Whether the wandering maid event is enabled by default for new players. "
                        + "Players can change it individually on the Wandering Maid page of Steven's Configuration Book.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidDefaultEnabled")
                .define("defaultEnabled", true);

        WANDERING_MAID_INTERVAL_MINUTES = builder
                .comment("How often, in minutes, to attempt a wandering maid event for each player (0-60; "
                        + "0 disables automatic events, while command-triggered events are unaffected).")
                .translation("tlm_wandering_maid.configuration.wanderingMaidInterval")
                .defineInRange("spawnIntervalMinutes", 5, 0, 60);

        WANDERING_MAID_SPAWN_CHANCE = builder
                .comment("Chance (0-100%) that a wandering maid event actually spawns when the timer fires. "
                        + "Rolled independently for each player.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSpawnChance")
                .defineInRange("spawnChancePercent", 25, 0, 100);

        WANDERING_MAID_COUNT = builder
                .comment("Number of maids spawned per player per wandering maid event (1-10).")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCount")
                .defineInRange("maidsPerPlayer", 1, 1, 10);

        WANDERING_MAID_MAX_ALIVE = builder
                .comment("Global cap on simultaneously unsettled wandering maids (1-1024). "
                        + "Settled self-reliant maids do not count toward this cap. "
                        + "Automatic events stop spawning at the cap; the /tlm_wandering_maid wanderingmaid spawn command ignores it.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidMaxAlive")
                .defineInRange("maxAliveMaids", 12, 1, 1024);

        WANDERING_MAID_REJECTED_CLEANUP_ENABLED = builder
                .comment("Whether rejected (REJECTED) wandering maids are removed automatically. "
                        + "Only used when selfReliantEnabled is false. "
                        + "true: removed after the configured delay; false: they stay in the world (old behavior).")
                .translation("tlm_wandering_maid.configuration.wanderingMaidRejectedCleanupEnabled")
                .define("rejectedCleanupEnabled", true);

        WANDERING_MAID_REJECTED_CLEANUP_DELAY_SECONDS = builder
                .comment("How many seconds a rejected wandering maid is kept before removal (0-600; 0 removes immediately). "
                        + "Only applies when rejectedCleanupEnabled is true and selfReliantEnabled is false.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidRejectedCleanupDelaySeconds")
                .defineInRange("rejectedCleanupDelaySeconds", 30, 0, 600);

        WANDERING_MAID_SELF_RELIANT_ENABLED = builder
                .comment("Whether rejected wandering maids settle nearby and live on their own instead of being removed. "
                        + "true: they stay in the world, receive a home point, wander around it, and cannot be interacted with; "
                        + "false: the rejectedCleanupEnabled behavior above is used.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantEnabled")
                .define("selfReliantEnabled", true);

        WANDERING_MAID_SELF_RELIANT_HOME_RADIUS = builder
                .comment("Maximum distance a self-reliant wandering maid may wander from her home (1-64).")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantHomeRadius")
                .defineInRange("selfReliantHomeRadius", 12, 1, 64);

        WANDERING_MAID_SELF_RELIANT_MAX_ALIVE = builder
                .comment("Maximum number of self-reliant wandering maids kept in the world (1-128). "
                        + "When the cap is reached, new rejected maids use the cleanup behavior instead.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantMaxAlive")
                .defineInRange("selfReliantMaxAlive", 8, 1, 128);

        WANDERING_MAID_SELF_RELIANT_NOTIFY = builder
                .comment("Whether to notify the target player with the home coordinates when a wandering maid settles.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantNotify")
                .define("selfReliantNotify", true);

        WANDERING_MAID_SELF_RELIANT_TAMEABLE = builder
                .comment("Whether a rejected/self-reliant wandering maid can be tamed again by right-clicking her "
                        + "with her configured Touhou Little Maid taming item (MaidTamedItem or #maid_tamed_item; cake by default).")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantTameable")
                .define("selfReliantTameable", true);

        WANDERING_MAID_RELEASED_SETTLE = builder
                .comment("Whether maids released by Love & Loathe's expel button or Maid Expel's release button "
                        + "enter the self-reliant settlement flow. If the self-reliant cap is reached, they become ordinary wild maids.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidReleasedSettle")
                .define("releasedMaidSettle", true);

        WANDERING_MAID_SELF_RELIANT_BUILD_HOME = builder
                .comment("Whether self-reliant maids build the Love & Loathe wandering camp near their home point over time. "
                        + "The authoring anchor and the diary book are removed, and no player items are consumed. "
                        + "Set false to disable automatic construction.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantBuildHome")
                .define("selfReliantBuildHome", true);

        WANDERING_MAID_SELF_RELIANT_BUILD_INTERVAL_TICKS = builder
                .comment("Ticks between each house block placement (1-200). Lower values build faster.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantBuildIntervalTicks")
                .defineInRange("selfReliantBuildIntervalTicks", 10, 1, 200);

        WANDERING_MAID_SELF_RELIANT_BUILD_SEARCH_RADIUS = builder
                .comment("Radius around the home point to search for a suitable camp site (6-32). "
                        + "A site needs the 7x7 camp footprint plus a 3-block clear margin on every side "
                        + "(13x13) and enough vertical room; a wider fallback search is attempted if none is found.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidSelfReliantBuildSearchRadius")
                .defineInRange("selfReliantBuildSearchRadius", 12, 6, 32);

        WANDERING_MAID_CAMP_INTEGRITY_THRESHOLD_PERCENT = builder
                .comment("When a previously built camp is found after a maid is expelled, camps below this "
                        + "percentage of intact planned blocks are torn down and rebuilt; camps at or above it "
                        + "are renovated in place (0-100).")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCampIntegrityThreshold")
                .defineInRange("campIntegrityThresholdPercent", 70, 0, 100);

        WANDERING_MAID_CAMP_FOUNDATION_REPLACEABLE = builder
                .comment("Blocks that the camp foundation is allowed to replace when the site is otherwise "
                        + "open. Existing blocks not in this list are never replaced; the builder raises the "
                        + "camp onto a new platform instead when the ground is not replaceable. "
                        + "Default: grass/dirt only.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCampFoundationReplaceable")
                .defineListAllowEmpty("campFoundationReplaceable",
                        List.of("minecraft:grass_block", "minecraft:dirt", "minecraft:coarse_dirt"),
                        () -> "minecraft:grass_block",
                        value -> value instanceof String);

        WANDERING_MAID_CAMP_PLATFORM_FILLER = builder
                .comment("Block used to fill the gap between an existing uneven ground and a raised platform "
                        + "foundation. Only air is filled; existing blocks are never replaced.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCampPlatformFiller")
                .define("campPlatformFiller", "minecraft:dirt");

        WANDERING_MAID_CAMP_PLATFORM_STAIRS = builder
                .comment("Stair block placed at the front of a raised platform so the maid and player can "
                        + "climb onto it.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCampPlatformStairs")
                .define("campPlatformStairs", "minecraft:cobblestone_stairs");

        WANDERING_MAID_CAMP_PLATFORM_SLAB = builder
                .comment("Slab block placed next to the platform stairs as a landing step.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCampPlatformSlab")
                .define("campPlatformSlab", "minecraft:cobblestone_slab");

        WANDERING_MAID_CAMP_BUILD_AFTER_EXPEL_DEFAULT = builder
                .comment("Default state of the per-player 'build camp after expulsion' checkbox in Steven's "
                        + "Configuration Book. Players can override it individually in the book.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidCampBuildAfterExpelDefault")
                .define("campBuildAfterExpelDefault", true);

        WANDERING_MAID_ADOPT_GIFT_ENABLED = builder
                .comment("Whether adopting (taking in) a wandering maid grants a random gift. "
                        + "false: adoption gifts are fully disabled and no items are given; "
                        + "the drop whitelist/blacklist below no longer apply to adoption gifts.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidAdoptGiftEnabled")
                .define("adoptGiftEnabled", true);

        WANDERING_MAID_DEATH_DROP_ENABLED = builder
                .comment("Whether a wandering maid drops extra random items when killed by a player. "
                        + "false: extra death drops are fully disabled (the maid's normal drops are unaffected); "
                        + "the drop whitelist/blacklist below no longer apply to death drops.")
                .translation("tlm_wandering_maid.configuration.wanderingMaidDeathDropEnabled")
                .define("deathDropEnabled", true);

        WANDERING_MAID_DROP_BLACKLIST = builder
                .comment("Item blacklist for wandering maid death drops and adoption gifts. Use full item IDs such as minecraft:bedrock; "
                        + "entries can be added freely; the blacklist takes precedence over the whitelist. "
                        + "Only applies while the adoption gift and death drop switches above are enabled.")
                .translation("tlm_wandering_maid.configuration.wanderingDropBlacklist")
                .defineListAllowEmpty("dropBlacklist", List::of, () -> "minecraft:bedrock", value -> value instanceof String);

        WANDERING_MAID_DROP_WHITELIST = builder
                .comment("Item whitelist for wandering maid death drops and adoption gifts. "
                        + "When empty, all items not in the blacklist are allowed; when non-empty, only these items are chosen, "
                        + "for example minecraft:diamond. Only applies while the adoption gift and death drop switches above are enabled.")
                .translation("tlm_wandering_maid.configuration.wanderingDropWhitelist")
                .defineListAllowEmpty("dropWhitelist", List::of, () -> "minecraft:bedrock", value -> value instanceof String);

        builder.pop();

        // ===== Wandering trader maid trade (outer group) =====
        builder.comment("Wandering trader maid trade settings")
                .translation("tlm_wandering_maid.configuration.wanderingTraderTrade")
                .push("wandering_trader_maid_trade");

        WANDERING_TRADER_MAID_TRADE_WEIGHT = builder
                .comment("Weight of stock maids when a wandering trader appears (0-100). 0 disables stock maids while keeping "
                        + "the Maid Trade screen available. This setting has no effect when the master switch is off.")
                .translation("tlm_wandering_maid.configuration.wanderingTraderTradeWeight")
                .defineInRange("stockWeight", 100, 0, 100);

        WANDERING_TRADER_MAID_TRADE_PRICE_MIN = builder
                .comment("Minimum emerald price of stock maids (1-999).")
                .translation("tlm_wandering_maid.configuration.wanderingTraderTradePriceMin")
                .defineInRange("priceMin", 1, 1, 999);

        WANDERING_TRADER_MAID_TRADE_PRICE_MAX = builder
                .comment("Maximum emerald price of stock maids (1-999; must not be lower than the minimum price).")
                .translation("tlm_wandering_maid.configuration.wanderingTraderTradePriceMax")
                .defineInRange("priceMax", 16, 1, 999);

        WANDERING_TRADER_MAID_FREE_ON_TRADER_DEATH = builder
                .comment("Whether stock maids are freed when the wandering trader dies. "
                        + "true: the maid survives, loses its trade marker, and becomes an ownerless free maid; "
                        + "false: the maid is deleted (old behavior). "
                        + "Note: when the trader only leaves (does not die), stock maids are always deleted regardless of this setting.")
                .translation("tlm_wandering_maid.configuration.wanderingTraderMaidFreeOnDeath")
                .define("freeMaidOnTraderDeath", true);

        WANDERING_TRADER_MAID_TRADE_RESTOCK_TIMES = builder
                .comment("Maximum number of restocks per wandering trader (0-99). 0 means no restock after selling out.")
                .translation("tlm_wandering_maid.configuration.wanderingTraderTradeRestockTimes")
                .defineInRange("restockTimes", 1, 0, 99);

        // ===== Maid sale rewards (inner group) =====
        builder.comment("Maid item reward settings")
                .translation("tlm_wandering_maid.configuration.GiveThingsConfig")
                .push("wandering_give_things_config");

        WANDERING_TRADER_MAID_SELL_REWARD_MAIN_ITEM = builder
                .comment("Main reward item ID given after selling a maid, in namespace:path format, "
                        + "for example touhou_little_maid:favorability_tool_full. Leave blank or use an invalid ID to give no main reward.")
                .translation("tlm_wandering_maid.configuration.sellRewardMainItem")
                .define("sellRewardMainItem", "touhou_little_maid:favorability_tool_full");

        WANDERING_TRADER_MAID_SELL_REWARD_MAIN_COUNT = builder
                .comment("Amount of the main reward item (1-64).")
                .translation("tlm_wandering_maid.configuration.sellRewardMainCount")
                .defineInRange("sellRewardMainCount", 1, 1, 64);

        WANDERING_TRADER_MAID_SELL_REWARD_MAIN_ONLY_IF_MISSING = builder
                .comment("Whether the main reward is only given when the player does not already have it. "
                        + "true: skip if the player has it; false: give it every time.")
                .translation("tlm_wandering_maid.configuration.sellRewardMainOnlyIfMissing")
                .define("sellRewardMainOnlyIfMissing", true);

        WANDERING_TRADER_MAID_SELL_REWARD_EXTRA_ITEMS = builder
                .comment("Extra items granted after selling a maid. Each entry uses the format ItemID;minAmount;maxAmount. "
                        + "The range is inclusive; reversed min/max are swapped automatically; both 0 skips the entry; "
                        + "invalid item IDs skip only that entry.")
                .translation("tlm_wandering_maid.configuration.sellRewardExtraItems")
                .defineListAllowEmpty("sellRewardExtraItems",
                        List.of(
                                "minecraft:netherite_ingot;1;3",
                                "minecraft:enchanted_golden_apple;3;8"
                        ),
                        () -> "minecraft:netherite_ingot;1;3",
                        value -> value instanceof String);

        builder.pop();   // Exit the inner group (wandering_give_things_config)
        builder.pop();   // Exit the outer group (wandering_trader_maid_trade)

        SPEC = builder.build();
    }
}
