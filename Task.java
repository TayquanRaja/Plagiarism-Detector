import java.io.Serializable;
import java.util.HashSet;

public class Task implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String taskId;
    private String docNameA;
    private String docNameB;
    private HashSet<String> wordsA;
    private HashSet<String> wordsB;
    private int taskIndex;
    private String taskType;
    
    // Constructor for regular tasks (document pairs)
    public Task(String taskId, String docNameA, String docNameB, 
                HashSet<String> wordsA, HashSet<String> wordsB, int taskIndex) {
        this.taskId = taskId;
        this.docNameA = docNameA;
        this.docNameB = docNameB;
        this.wordsA = wordsA;
        this.wordsB = wordsB;
        this.taskIndex = taskIndex;
        this.taskType = "PLAGIARISM";
    }
    
    // Constructor for internet tasks - NOTE: docNameB is null, and taskType is last parameter
    public Task(String taskId, String docNameA, HashSet<String> wordsA, 
                int taskIndex, String taskType) {
        this.taskId = taskId;
        this.docNameA = docNameA;
        this.docNameB = null;
        this.wordsA = wordsA;
        this.wordsB = new HashSet<>();
        this.taskIndex = taskIndex;
        this.taskType = taskType;  // "INTERNET"
    }
    
    // Getters
    public String getTaskId() { return taskId; }
    public String getDocNameA() { return docNameA; }
    public String getDocNameB() { return docNameB; }
    public HashSet<String> getWordsA() { return wordsA; }
    public HashSet<String> getWordsB() { return wordsB; }
    public int getTaskIndex() { return taskIndex; }
    public String getTaskType() { return taskType; }
}