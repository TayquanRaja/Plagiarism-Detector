import java.io.Serializable;
import java.util.Set;

public class Result implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String taskId;
    private String pairKey;
    private double similarity;
    private Set<String> commonWords;
    private long processingTimeMs;
    private String workerId;
    private long cpuProcessingTime;  // ← NEW FIELD
    
    public Result(String taskId, String pairKey, double similarity, 
                  Set<String> commonWords, long processingTimeMs, String workerId) {
        this.taskId = taskId;
        this.pairKey = pairKey;
        this.similarity = similarity;
        this.commonWords = commonWords;
        this.processingTimeMs = processingTimeMs;
        this.workerId = workerId;
        this.cpuProcessingTime = 0;
    }
    
    // Getters
    public String getTaskId() { return taskId; }
    public String getPairKey() { return pairKey; }
    public double getSimilarity() { return similarity; }
    public Set<String> getCommonWords() { return commonWords; }
    public long getProcessingTimeMs() { return processingTimeMs; }
    public String getWorkerId() { return workerId; }
    public long getCpuProcessingTime() { return cpuProcessingTime; }
    
    // Setter for CPU time
    public void setCpuProcessingTime(long cpuProcessingTime) { 
        this.cpuProcessingTime = cpuProcessingTime; 
    }
}