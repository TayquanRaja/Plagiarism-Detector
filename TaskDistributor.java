
// TaskDistributor.java - Distributes tasks to workers
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class TaskDistributor {
    private Map<String, WorkerInfo> workers;
    private Queue<Task> pendingTasks;
    private Map<String, Task> assignedTasks;
    private String distributionStrategy; // ROUND_ROBIN, LEAST_LOAD, ADAPTIVE
    
    public TaskDistributor(String strategy) {
        this.workers = new HashMap<>();
        this.pendingTasks = new ConcurrentLinkedQueue<>();
        this.assignedTasks = new HashMap<>();
        this.distributionStrategy = strategy;
    }
    
    public void addWorker(WorkerInfo worker) {
        workers.put(worker.getWorkerId(), worker);
    }
    
    public void removeWorker(String workerId) {
        WorkerInfo worker = workers.remove(workerId);
        if (worker != null) {
            // Reassign pending tasks from this worker
            for (String taskId : worker.getAssignedTasks()) {
                if (!worker.getCompletedTasks().contains(taskId)) {
                    Task task = assignedTasks.remove(taskId);
                    if (task != null) {
                        pendingTasks.add(task);
                    }
                }
            }
        }
    }
    
    public void addTasks(List<Task> tasks) {
        pendingTasks.addAll(tasks);
    }
    
    public Map<WorkerInfo, List<Task>> distributeTasks() {
        Map<WorkerInfo, List<Task>> assignment = new HashMap<>();
        
        if (workers.isEmpty() || pendingTasks.isEmpty()) {
            return assignment;
        }
        
        switch(distributionStrategy) {
            case "ROUND_ROBIN":
                assignment = roundRobinDistribution();
                break;
            case "LEAST_LOAD":
                assignment = leastLoadDistribution();
                break;
            case "ADAPTIVE":
                assignment = adaptiveDistribution();
                break;
            default:
                assignment = roundRobinDistribution();
        }
        
        // Update assigned tasks tracking
        for (Map.Entry<WorkerInfo, List<Task>> entry : assignment.entrySet()) {
            WorkerInfo worker = entry.getKey();
            for (Task task : entry.getValue()) {
                worker.getAssignedTasks().add(task.getTaskId());
                assignedTasks.put(task.getTaskId(), task);
                pendingTasks.remove(task);
            }
        }
        
        return assignment;
    }
    
    private Map<WorkerInfo, List<Task>> roundRobinDistribution() {
        Map<WorkerInfo, List<Task>> assignment = new HashMap<>();
        List<WorkerInfo> workerList = new ArrayList<>(workers.values());
        
        if (workerList.isEmpty()) return assignment;
        
        int workerIndex = 0;
        List<Task> tasks = new ArrayList<>(pendingTasks);
        
        for (Task task : tasks) {
            WorkerInfo worker = workerList.get(workerIndex % workerList.size());
            assignment.computeIfAbsent(worker, k -> new ArrayList<>()).add(task);
            workerIndex++;
        }
        
        return assignment;
    }
    
    private Map<WorkerInfo, List<Task>> leastLoadDistribution() {
        Map<WorkerInfo, List<Task>> assignment = new HashMap<>();
        List<Task> tasks = new ArrayList<>(pendingTasks);
        
        for (Task task : tasks) {
            WorkerInfo leastLoaded = null;
            int minLoad = Integer.MAX_VALUE;
            
            for (WorkerInfo worker : workers.values()) {
                if (worker.getStatus().equals("ACTIVE")) {
                    int load = worker.getPendingTasks();
                    if (load < minLoad) {
                        minLoad = load;
                        leastLoaded = worker;
                    }
                }
            }
            
            if (leastLoaded != null) {
                assignment.computeIfAbsent(leastLoaded, k -> new ArrayList<>()).add(task);
            }
        }
        
        return assignment;
    }
    
    private Map<WorkerInfo, List<Task>> adaptiveDistribution() {
        // Adaptive: considers both current load AND historical performance
        Map<WorkerInfo, List<Task>> assignment = new HashMap<>();
        List<Task> tasks = new ArrayList<>(pendingTasks);
        
        for (Task task : tasks) {
            WorkerInfo bestWorker = null;
            double bestScore = Double.MAX_VALUE;
            
            for (WorkerInfo worker : workers.values()) {
                if (worker.getStatus().equals("ACTIVE")) {
                    // Score = pending tasks + (avg processing time factor)
                    double score = worker.getPendingTasks();
                    if (worker.getAverageProcessingTime() > 0) {
                        score += worker.getAverageProcessingTime() / 100.0;
                    }
                    if (score < bestScore) {
                        bestScore = score;
                        bestWorker = worker;
                    }
                }
            }
            
            if (bestWorker != null) {
                assignment.computeIfAbsent(bestWorker, k -> new ArrayList<>()).add(task);
            }
        }
        
        return assignment;
    }
    
    public void markTaskCompleted(String taskId, String workerId) {
        Task task = assignedTasks.remove(taskId);
        if (task != null && workers.containsKey(workerId)) {
            workers.get(workerId).getCompletedTasks().add(taskId);
        }
    }
    
    public int getPendingTaskCount() { return pendingTasks.size(); }
    public int getTotalTasks() { return assignedTasks.size() + pendingTasks.size(); }
}