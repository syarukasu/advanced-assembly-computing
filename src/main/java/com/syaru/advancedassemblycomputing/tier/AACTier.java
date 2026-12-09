package com.syaru.advancedassemblycomputing.tier;

import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.IECOTier;
import com.syaru.advancedassemblycomputing.config.AACConfig;
import net.minecraft.resources.ResourceLocation;

/**
 * Neo ECOの構造・UI上はL9番号を名乗り、並列コアの並列数だけをL9より大きくするTier。
 *
 * <p>Neo ECO 20.5は並列コアごとのTierからスレッド数を計算するため、AACはこの値を渡すだけで
 * 本体の計算・一括実行に乗る。Vector構造はVector部品だけを受け付ける。</p>
 */
public enum AACTier implements IECOTier {
    VECTOR;

    @Override
    public int getTier() {
        // Neo ECOのUI・構造定義が理解できる最上位番号は3（L9）。
        return ECOTier.L9.getTier();
    }

    @Override
    public int getCrafterParallel() {
        return AACConfig.vectorCraftingEnabled()
                ? AACConfig.crafterParallel()
                : ECOTier.L9.getCrafterParallel();
    }

    @Override
    public int getOverclockedCrafterParallel() {
        return AACConfig.vectorCraftingEnabled()
                ? AACConfig.overclockedCrafterParallel()
                : ECOTier.L9.getOverclockedCrafterParallel();
    }

    @Override
    public boolean supportsComponentTier(IECOTier component) {
        // 番号はL9と同じなので、既定の番号比較ではなく同一Tierだけを部品として認める。
        return component == VECTOR;
    }

    @Override
    public int getOverclockedCrafterQueueMultiply() {
        return ECOTier.L9.getOverclockedCrafterQueueMultiply();
    }

    @Override
    public int getOverclockedCrafterPowerMultiply() {
        /*
         * NeoECO Workerが実際に参照する電力倍率はTier由来。
         * Controller表示だけを書き換えず、実抽出値とConfigを同じ値へ揃える。
         */
        return AACConfig.powerMultiplier();
    }

    @Override
    public int getCPUAccelerators() {
        return ECOTier.L9.getCPUAccelerators();
    }

    @Override
    public int getCPUThreads() {
        return ECOTier.L9.getCPUThreads();
    }

    @Override
    public long getCPUTotalBytes() {
        return ECOTier.L9.getCPUTotalBytes();
    }

    @Override
    public long getStorageTotalBytes() {
        return ECOTier.L9.getStorageTotalBytes();
    }

    @Override
    public long getPowerStorageSize() {
        return ECOTier.L9.getPowerStorageSize();
    }

    @Override
    public ResourceLocation getCPUOverlayTexture() {
        return ECOTier.L9.getCPUOverlayTexture();
    }

    @Override
    public String toString() {
        return "VECTOR";
    }
}
