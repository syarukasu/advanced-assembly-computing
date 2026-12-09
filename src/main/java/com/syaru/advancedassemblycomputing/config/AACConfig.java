package com.syaru.advancedassemblycomputing.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AACConfig {
    /** Neo ECO 20.5のL9並列コア一基あたりの並列数（256）の4倍。 */
    public static final int DEFAULT_CRAFTER_PARALLEL = 1_024;
    /** Neo ECO 20.5のL9並列コア一基あたりのオーバークロック時並列数（384）の4倍。 */
    public static final int DEFAULT_OVERCLOCKED_CRAFTER_PARALLEL = 1_536;
    /** 一ThreadのNeo ECO電力倍率の既定値。 */
    public static final int DEFAULT_POWER_MULTIPLIER = 1;
    /** Neo ECOが並列数をintで受け取るため、一基あたりの値をここで抑える。 */
    private static final int MAX_CRAFTER_PARALLEL = 1_048_576;
    // 誤設定でdouble電力計算を極端に膨らませない運用上限。
    private static final int MAX_POWER_MULTIPLIER = 1_000_000;

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ENABLE_VECTOR_EXECUTION;
    private static final ForgeConfigSpec.IntValue CRAFTER_PARALLEL;
    private static final ForgeConfigSpec.IntValue OVERCLOCKED_CRAFTER_PARALLEL;
    private static final ForgeConfigSpec.IntValue POWER_MULTIPLIER;
    private static final ForgeConfigSpec.BooleanValue ENABLE_ACO_BATCH;
    private static final ForgeConfigSpec.LongValue MAXIMUM_ACO_BATCH_EXECUTIONS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("vectorCrafting");

        ENABLE_VECTOR_EXECUTION = builder
                .comment(
                        "AACの並列コアをL9より上の性能で動かします。",
                        "falseではAACの設備がNeo ECO L9と同じ並列数で動きます。")
                .define("enableVectorExecution", true);

        CRAFTER_PARALLEL = builder
                .comment(
                        "AAC並列コア一基あたりの作業台並列数です（Neo ECO L9は256）。",
                        "スレッド数の計算はNeo ECO本体が行い、AACはこの値を渡すだけです。")
                .defineInRange("crafterParallel", DEFAULT_CRAFTER_PARALLEL, 1, MAX_CRAFTER_PARALLEL);

        OVERCLOCKED_CRAFTER_PARALLEL = builder
                .comment("オーバークロック時に加わる、AAC並列コア一基あたりの並列数です（Neo ECO L9は384）。")
                .defineInRange(
                        "overclockedCrafterParallel",
                        DEFAULT_OVERCLOCKED_CRAFTER_PARALLEL,
                        1,
                        MAX_CRAFTER_PARALLEL);

        POWER_MULTIPLIER = builder
                .comment("AAC設備のオーバークロック時電力倍率です。")
                .defineInRange("powerMultiplier", DEFAULT_POWER_MULTIPLIER, 1, MAX_POWER_MULTIPLIER);

        builder.pop();

        builder.push("acoBatch");
        ENABLE_ACO_BATCH = builder
                .comment(
                        "ACO 3の一括受け渡し（API v5 契約3）で、Neo ECOのパターンバスへ作業台パターンをまとめて渡します。",
                        "実行はNeo ECO本体の一括経路が行い、完成品はネットワーク経由でACOへ戻ります。",
                        "falseではACOが一回ずつ通常のパターン配送を行います。")
                .define("enabled", true);
        MAXIMUM_ACO_BATCH_EXECUTIONS = builder
                .comment(
                        "一回の受け渡しでNeo ECOへ渡す実行回数の上限です。",
                        "Neo ECO本体が、空きスレッドと数値の上限からさらに小さくします。")
                .defineInRange("maximumExecutionsPerBatch", Long.MAX_VALUE, 1L, Long.MAX_VALUE);
        builder.pop();
        SPEC = builder.build();
    }

    private AACConfig() {
    }

    /** 設定ファイルの読み込み前（登録処理中など）は既定値で答える。 */
    private static boolean loaded() {
        return SPEC.isLoaded();
    }

    /** AAC Vector設備全体のMaster Switch。 */
    public static boolean vectorCraftingEnabled() {
        return !loaded() || ENABLE_VECTOR_EXECUTION.get();
    }

    public static int crafterParallel() {
        return loaded() ? CRAFTER_PARALLEL.get() : DEFAULT_CRAFTER_PARALLEL;
    }

    public static int overclockedCrafterParallel() {
        return loaded() ? OVERCLOCKED_CRAFTER_PARALLEL.get() : DEFAULT_OVERCLOCKED_CRAFTER_PARALLEL;
    }

    public static int powerMultiplier() {
        return loaded() ? POWER_MULTIPLIER.get() : DEFAULT_POWER_MULTIPLIER;
    }

    /** 設定の読み込み前は一括受け渡しをしない（安全側）。 */
    public static boolean acoBatchEnabled() {
        return loaded() && ENABLE_ACO_BATCH.get();
    }

    public static long maximumAcoBatchExecutions() {
        return loaded() ? Math.max(1L, MAXIMUM_ACO_BATCH_EXECUTIONS.get()) : 1L;
    }
}
