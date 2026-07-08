import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

public class InternetResult implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String taskId;
    private String docName;
    private double similarity;
    private Set<String> commonWords;
    private long processingTimeMs;
    private String workerId;
    
    public InternetResult(String taskId, String docName, double similarity, 
                          Set<String> commonWords, long processingTimeMs, String workerId) {
        this.taskId = taskId;
        this.docName = docName;
        this.similarity = similarity;
        this.commonWords = commonWords != null ? commonWords : new HashSet<>();
        this.processingTimeMs = processingTimeMs;
        this.workerId = workerId;
    }
    
    // Getters
    public String getTaskId() { return taskId; }
    public String getDocName() { return docName; }
    public double getSimilarity() { return similarity; }
    public Set<String> getCommonWords() { return commonWords; }
    public long getProcessingTimeMs() { return processingTimeMs; }
    public String getWorkerId() { return workerId; }
    
    // Setters (if needed)
    public void setSimilarity(double similarity) { this.similarity = similarity; }
    public void setWorkerId(String workerId) { this.workerId = workerId; }
    
    @Override
    public String toString() {
        return "InternetResult{" +
               "docName='" + docName + '\'' +
               ", similarity=" + similarity +
               ", workerId='" + workerId + '\'' +
               '}';
    }
}