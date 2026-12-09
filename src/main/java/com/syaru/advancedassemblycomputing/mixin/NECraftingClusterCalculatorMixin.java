package com.syaru.advancedassemblycomputing.mixin;

import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.multiblock.calculator.NECraftingClusterCalculator;
import com.syaru.advancedassemblycomputing.registry.AACBlocks;
import com.syaru.advancedassemblycomputing.tier.AACTier;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Neo ECO 20.5の作業台構造検証で、Vector構造とL9以下の構造の部品を分ける。
 *
 * <p>Vector構造（制御ブロックのTierが{@link AACTier#VECTOR}）はAACワーカーを要求する。
 * 並列コアはNeo ECO本体が制御ブロックTierの{@code supportsComponentTier}で判定し、
 * AACTierはVector部品だけを認める。L9以下の構造はAACワーカーを元から受け付けず、
 * Vector並列コア（番号はL9と同じ）だけをここで除く。</p>
 */
@Mixin(value = NECraftingClusterCalculator.class, remap = false)
public abstract class NECraftingClusterCalculatorMixin {
    private static final String VERIFY_STRUCTURE =
            "verifyStructure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;"
                    + "Lcn/dancingsnow/neoecoae/api/IECOTier;Lnet/minecraft/core/Direction;"
                    + "Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;"
                    + "Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;)Z";

    @Unique
    private boolean aac$validatingVectorStructure;

    @Inject(method = VERIFY_STRUCTURE, at = @At("HEAD"))
    private void aac$detectVectorController(
            ServerLevel level,
            BlockPos controllerPos,
            IECOTier tier,
            Direction d0,
            Direction d1,
            Direction d2,
            Direction d3,
            Direction d4,
            Direction d5,
            Direction d6,
            CallbackInfoReturnable<Boolean> callbackInfo) {
        aac$validatingVectorStructure = tier == AACTier.VECTOR;
    }

    @Inject(method = VERIFY_STRUCTURE, at = @At("RETURN"))
    private void aac$clearVectorValidationState(
            ServerLevel level,
            BlockPos controllerPos,
            IECOTier tier,
            Direction d0,
            Direction d1,
            Direction d2,
            Direction d3,
            Direction d4,
            Direction d5,
            Direction d6,
            CallbackInfoReturnable<Boolean> callbackInfo) {
        aac$validatingVectorStructure = false;
    }

    /** ワーカー列の判定（verifyStructure内の最初のmatchingStateFacing）をVector構造ではAACワーカーへ替える。 */
    @ModifyArg(
            method = VERIFY_STRUCTURE,
            at = @At(
                    value = "INVOKE",
                    target = "Lcn/dancingsnow/neoecoae/multiblock/calculator/NECraftingClusterCalculator;"
                            + "matchingStateFacing(Ljava/util/function/Supplier;Lnet/minecraft/core/Direction;)"
                            + "Ljava/util/function/BiPredicate;",
                    ordinal = 0),
            index = 0)
    private Supplier<? extends Block> aac$selectWorker(Supplier<? extends Block> originalWorker) {
        if (!aac$validatingVectorStructure) {
            return originalWorker;
        }
        return AACBlocks.VECTOR_CRAFTING_WORKER;
    }

    @Inject(
            method = "matchingParallelCore(Lnet/minecraft/world/level/Level;"
                    + "Lcn/dancingsnow/neoecoae/api/IECOTier;Lnet/minecraft/core/Direction;)"
                    + "Ljava/util/function/BiPredicate;",
            at = @At("RETURN"),
            cancellable = true)
    private void aac$keepVectorCoresOutOfLowerTiers(
            Level level,
            IECOTier tier,
            Direction expectedFacing,
            CallbackInfoReturnable<BiPredicate<BlockState, BlockPos>> callbackInfo) {
        if (tier == AACTier.VECTOR) {
            return;
        }
        BiPredicate<BlockState, BlockPos> original = callbackInfo.getReturnValue();
        callbackInfo.setReturnValue(
                (state, pos) -> !state.is(AACBlocks.VECTOR_CRAFTING_PARALLEL_CORE.get()) && original.test(state, pos));
    }
}
