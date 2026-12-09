package com.syaru.advancedassemblycomputing.integration;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import cn.dancingsnow.neoecoae.api.me.ECOFastPathFacade;
import com.syaru.advancedassemblycomputing.config.AACConfig;
import com.syaru.ae2craftingoptimizer.v3.api.v5.AcoBatchAccountingMode;
import com.syaru.ae2craftingoptimizer.v3.api.v5.AcoBatchPreparation;
import com.syaru.ae2craftingoptimizer.v3.api.v5.AcoBatchReceipt;
import com.syaru.ae2craftingoptimizer.v3.api.v5.AcoBatchRequest;
import com.syaru.ae2craftingoptimizer.v3.api.v5.AcoBatchTargetSpi;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.level.Level;

/**
 * ACO v5 契約 3（一括受け渡し）を Neo ECO 20.5.10 本体の一括クラフト
 * {@link ECOFastPathFacade#prepareAllocated} へ橋渡しする。
 *
 * <p>ACO は確定した一括分の材料を CPU 在庫から差し引き、電力も自分で課金する。そのため本アダプターは
 * Neo ECO へ「材料は呼び出し側で確保済み」の形で渡し、Neo ECO 側の電力予約は何もしない予約で応じる。
 * 完成品は Neo ECO のパターンバスからネットワークへ戻り、ACO はそれを通常の返却として待つ。
 */
public final class AacV5BatchAdapter implements AcoBatchTargetSpi {
    public static final String ID = "advanced_assembly_computing:neoeco_fastpath";
    public static final AacV5BatchAdapter INSTANCE = new AacV5BatchAdapter();

    /** ACO が電力を課金済みのため、Neo ECO 側では何も引かない予約。 */
    private static final ECOFastPathFacade.Reservation NO_OP_RESERVATION = new ECOFastPathFacade.Reservation() {
        @Override
        public void commit() {
        }

        @Override
        public void refund() {
        }
    };
    private static final ECOFastPathFacade.EnergyAccount ACO_CHARGED = power -> NO_OP_RESERVATION;

    private AacV5BatchAdapter() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int priority() {
        return 100;
    }

    @Override
    public AcoBatchAccountingMode accountingMode() {
        return AcoBatchAccountingMode.SINGLE_PHYSICAL_OPERATION;
    }

    @Override
    public boolean supports(Object provider, Object pattern, Object target) {
        return AACConfig.acoBatchEnabled()
                && provider instanceof ICraftingProvider craftingProvider
                && pattern instanceof IPatternDetails details
                && ECOFastPathFacade.supportsNativeProvider(craftingProvider)
                && exactInputs(details);
    }

    @Override
    public BigInteger limitExecutions(AcoBatchRequest request) {
        ECOFastPathFacade.PreparedBatch batch = prepareBatch(request);
        return batch == null ? BigInteger.ZERO : BigInteger.valueOf(batch.craftCount());
    }

    @Override
    public Optional<AcoBatchPreparation> prepare(AcoBatchRequest request) {
        ECOFastPathFacade.PreparedBatch batch = prepareBatch(request);
        if (batch == null || BigInteger.valueOf(batch.craftCount()).compareTo(request.offeredExecutions()) != 0) {
            return Optional.empty();
        }
        IPatternDetails details = (IPatternDetails) request.pattern();
        BigInteger accepted = request.offeredExecutions();
        return Optional.of(new AcoBatchPreparation(
                request.transactionId(),
                accepted,
                digest(details, accepted),
                aggregateInputs(details, accepted),
                aggregateOutputs(details, accepted),
                batch));
    }

    @Override
    public AcoBatchReceipt commit(AcoBatchRequest request, AcoBatchPreparation preparation) {
        boolean submitted = preparation.adapterData() instanceof ECOFastPathFacade.PreparedBatch batch
                && batch.submit(ACO_CHARGED);
        return new AcoBatchReceipt(
                preparation.transactionId(),
                preparation.payloadDigest(),
                submitted ? AcoBatchReceipt.State.READY : AcoBatchReceipt.State.CANCELLED,
                Map.of(),
                submitted ? "" : "Neo ECO rejected the prepared batch");
    }

    /** ACO の申し出件数を設定上限で切り、Neo ECO に受け入れ可能な件数で一括を用意させる。 */
    private static ECOFastPathFacade.PreparedBatch prepareBatch(AcoBatchRequest request) {
        if (!(request.provider() instanceof ICraftingProvider provider)
                || !(request.pattern() instanceof IPatternDetails details)
                || !(request.level() instanceof Level level)) {
            return null;
        }
        long offered = request.offeredExecutions().min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
        long maxCount = Math.min(offered, AACConfig.maximumAcoBatchExecutions());
        if (maxCount <= 0) {
            return null;
        }
        return ECOFastPathFacade.prepareAllocated(
                provider, details, inputsPerExecution(details), maxCount, level, request.transactionId());
    }

    /** ACO の FlatPattern と同じく、各入力枠の最初の候補を 1 回分の材料とする。 */
    private static KeyCounter[] inputsPerExecution(IPatternDetails details) {
        IPatternDetails.IInput[] inputs = details.getInputs();
        KeyCounter[] counters = new KeyCounter[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            GenericStack first = inputs[i].getPossibleInputs()[0];
            counters[i] = new KeyCounter();
            counters[i].add(first.what(), first.amount() * inputs[i].getMultiplier());
        }
        return counters;
    }

    /** 置き換え候補なし・容器返却なしの入力だけで構成されたパターンか。 */
    private static boolean exactInputs(IPatternDetails details) {
        for (IPatternDetails.IInput input : details.getInputs()) {
            GenericStack[] options = input.getPossibleInputs();
            if (options.length != 1 || input.getRemainingKey(options[0].what()) != null) {
                return false;
            }
        }
        return details.getInputs().length > 0;
    }

    private static Map<Object, BigInteger> aggregateInputs(IPatternDetails details, BigInteger executions) {
        Map<Object, BigInteger> totals = new LinkedHashMap<>();
        for (IPatternDetails.IInput input : details.getInputs()) {
            GenericStack first = input.getPossibleInputs()[0];
            add(totals, first.what(), BigInteger.valueOf(first.amount())
                    .multiply(BigInteger.valueOf(input.getMultiplier())).multiply(executions));
        }
        return totals;
    }

    private static Map<Object, BigInteger> aggregateOutputs(IPatternDetails details, BigInteger executions) {
        Map<Object, BigInteger> totals = new LinkedHashMap<>();
        for (GenericStack output : details.getOutputs()) {
            add(totals, output.what(), BigInteger.valueOf(output.amount()).multiply(executions));
        }
        return totals;
    }

    private static void add(Map<Object, BigInteger> totals, AEKey key, BigInteger amount) {
        totals.merge(key, amount, BigInteger::add);
    }

    private static String digest(IPatternDetails details, BigInteger executions) {
        return ID + ':' + Integer.toHexString(details.hashCode()) + ':' + executions;
    }
}
