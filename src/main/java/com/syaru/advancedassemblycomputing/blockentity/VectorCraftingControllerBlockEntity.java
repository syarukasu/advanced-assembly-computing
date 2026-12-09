package com.syaru.advancedassemblycomputing.blockentity;

import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingSystemBlockEntity;
import cn.dancingsnow.neoecoae.multiblock.definition.MultiBlockDefinition;
import com.syaru.advancedassemblycomputing.multiblock.AACMultiBlocks;
import com.syaru.advancedassemblycomputing.registry.AACBlockEntities;
import com.syaru.advancedassemblycomputing.tier.AACTier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Vector構造の制御ブロック。スレッド数・冷却・電力・進捗はNeo ECO 20.5本体が
 * 並列コアのTier（{@link AACTier#VECTOR}）から計算する。
 */
public final class VectorCraftingControllerBlockEntity extends ECOCraftingSystemBlockEntity {
    public VectorCraftingControllerBlockEntity(BlockPos pos, BlockState state) {
        super(AACBlockEntities.VECTOR_CRAFTING_CONTROLLER.get(), pos, state, AACTier.VECTOR);
    }

    @Override
    public MultiBlockDefinition getBuildDefinition() {
        return AACMultiBlocks.craftingSystem();
    }
}
