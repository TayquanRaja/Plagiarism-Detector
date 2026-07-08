import java.util.HashSet;
import java.util.Map;

public class ParallelEngine {

    private ComparisonEngine engine;

    private double sequentialTime;
    private double parallelTime;

    public ParallelEngine(ComparisonEngine engine) {
        this.engine = engine;
    }


    
    
    public void execute(Map<String, HashSet<String>> documents,
                    int threads, boolean useSynchronization) throws Exception {

    // ── WARMUP: 3 rounds so JVM fully optimizes before measuring ──
    for (int i = 0; i < 3; i++) {
        engine.setThreadCount(threads);
        engine.reset();
        engine.runParallel(documents);

        engine.setThreadCount(1);
        engine.reset();
        engine.runParallel(documents);
    }

    // ── SEQUENTIAL (measured) ──
    engine.setThreadCount(1);
    engine.reset();
    long startSeq = System.nanoTime();
    engine.runParallel(documents);
    sequentialTime = (System.nanoTime() - startSeq) / 1_000_000.0;

    // ── PARALLEL (measured) ──
    engine.setThreadCount(threads);
    engine.reset();
    long startPar = System.nanoTime();
    if (useSynchronization) engine.runParallel(documents);
    else engine.runParallelWithoutSync(documents);
    parallelTime = (System.nanoTime() - startPar) / 1_000_000.0;

    engine.setThreadCount(threads);
}
    

    public double getSequentialTime() {
        return sequentialTime;
    }

    public double getParallelTime() {
        return parallelTime;
    }
}