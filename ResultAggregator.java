
// ResultAggregator.java - Aggregates results from workers
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ResultAggregator {
    private Map<String, Double> resultMatrix;
    private Map<String, Set<String>> commonWordsMap;
    private Map<String, Long> workerPerformance;
    private int expectedResults;
    private int receivedResults;
    private Map<String, String> workerAssignments = new ConcurrentHashMap<>();
    private Map<String, Integer> workerTaskCounts =
        new ConcurrentHashMap<>();
    public ResultAggregator(int expectedResults) {
        this.resultMatrix = new ConcurrentHashMap<>();
        this.commonWordsMap = new ConcurrentHashMap<>();
        this.workerPerformance = new HashMap<>();
        this.expectedResults = expectedResults;
        this.receivedResults = 0;
    }
    
    public synchronized void addResult(Result result) {
        resultMatrix.put(result.getPairKey(), result.getSimilarity());
        commonWordsMap.put(result.getPairKey(), result.getCommonWords());
        workerAssignments.put(result.getPairKey(), result.getWorkerId());
        workerPerformance.put(result.getWorkerId(), 
            workerPerformance.getOrDefault(result.getWorkerId(), 0L) + result.getProcessingTimeMs());
       
        receivedResults++;
        workerTaskCounts.put(
                result.getWorkerId(),
                workerTaskCounts.getOrDefault(
                        result.getWorkerId(), 0
                ) + 1
);
    }
    public Map<String, String> getWorkerAssignments() { return workerAssignments; }
    public boolean isComplete() {
        return receivedResults >= expectedResults;
    }
    
    public int getProgress() {
        return expectedResults > 0 ? (receivedResults * 100 / expectedResults) : 0;
    }
    
    public Map<String, Double> getResultMatrix() { return resultMatrix; }
    public Map<String, Set<String>> getCommonWordsMap() { return commonWordsMap; }
    public int getReceivedResults() { return receivedResults; }
    public int getExpectedResults() { return expectedResults; }
    public Map<String, Double> getLoadDistribution() {

    Map<String, Double> distribution =
            new HashMap<>();

    int total = receivedResults;

    for (String workerId : workerTaskCounts.keySet()) {

        int completed =
                workerTaskCounts.get(workerId);

        double percent =
                (completed * 100.0) / total;

        distribution.put(workerId, percent);
    }

    return distribution;
}
    
}
