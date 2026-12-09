package com.syaru.advancedassemblycomputing.integration;

import com.syaru.advancedassemblycomputing.AdvancedAssemblyComputing;
import com.syaru.advancedassemblycomputing.config.AACConfig;
import com.syaru.ae2craftingoptimizer.unified.AcoV5;

/** ACO v5 公開 API の版を確かめ、Neo ECO 一括クラフトへの橋渡しアダプターを登録する。 */
public final class AACIntegrationBootstrap {
    /** 契約 3（一括受け渡し）を含む ACO v5 API。 */
    private static final int REQUIRED_API_VERSION = 5;

    private AACIntegrationBootstrap() {
    }

    public static void initialize() {
        if (AcoV5.API_VERSION < REQUIRED_API_VERSION) {
            throw new IllegalStateException(
                    "AAC requires ACO API v" + REQUIRED_API_VERSION + " but found v" + AcoV5.API_VERSION);
        }
        AcoV5.registerBatchTarget(AacV5BatchAdapter.INSTANCE);
        AdvancedAssemblyComputing.LOGGER.info(
                "AAC ACO integration initialized: adapter={}, acoApi={}, enabled={}, maximumExecutionsPerBatch={}",
                AacV5BatchAdapter.ID,
                AcoV5.API_VERSION,
                AACConfig.acoBatchEnabled(),
                AACConfig.maximumAcoBatchExecutions());
    }
}
