import javax.swing.*;
import java.util.*;
import java.util.concurrent.*;

public class WorkerHealthMonitor {
    private Map<String, WorkerInfo> workers;
    private TaskDistributor taskDistributor;
    private java.util.Timer heartbeatTimer;  // Explicitly use java.util.Timer
    private int heartbeatInterval = 5000; // 5 seconds
    private int timeoutThreshold = 15000; // 15 seconds without heartbeat = dead
    private HealthCallback callback;
    
    public interface HealthCallback {
        void onWorkerFailed(String workerId);
        void onWorkerRecovered(String workerId);
        void onHeartbeatReceived(String workerId);
    }
    
    public WorkerHealthMonitor(TaskDistributor taskDistributor, HealthCallback callback) {
        this.workers = new HashMap<>();
        this.taskDistributor = taskDistributor;
        this.callback = callback;
        this.heartbeatTimer = new java.util.Timer(true);  // Explicitly use java.util.Timer
    }
    
    public void addWorker(WorkerInfo worker) {
        workers.put(worker.getWorkerId(), worker);
        startMonitoring();
    }
    
    public void removeWorker(String workerId) {
        workers.remove(workerId);
    }
    
    public void updateHeartbeat(String workerId) {
        WorkerInfo worker = workers.get(workerId);
        if (worker != null) {
            worker.setLastHeartbeat(new Date());
            worker.setStatus("ACTIVE");
            if (callback != null) {
                callback.onHeartbeatReceived(workerId);
            }
        }
    }
    
    private void startMonitoring() {
        if (heartbeatTimer != null) {
            heartbeatTimer.cancel();
        }
        heartbeatTimer = new java.util.Timer(true);  // Explicitly use java.util.Timer
        heartbeatTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                checkHealth();
            }
        }, heartbeatInterval, heartbeatInterval);
    }
    
    private void checkHealth() {
        Date now = new Date();
        for (WorkerInfo worker : workers.values()) {
            long timeSinceHeartbeat = now.getTime() - worker.getLastHeartbeat().getTime();
            
            if (timeSinceHeartbeat > timeoutThreshold) {
                if (!worker.getStatus().equals("OFFLINE")) {
                    worker.setStatus("OFFLINE");
                    taskDistributor.removeWorker(worker.getWorkerId());
                    if (callback != null) {
                        callback.onWorkerFailed(worker.getWorkerId());
                    }
                }
            } else if (timeSinceHeartbeat < heartbeatInterval && worker.getStatus().equals("OFFLINE")) {
                worker.setStatus("ACTIVE");
                taskDistributor.addWorker(worker);
                if (callback != null) {
                    callback.onWorkerRecovered(worker.getWorkerId());
                }
            }
        }
    }
    
    public void stop() {
        if (heartbeatTimer != null) {
            heartbeatTimer.cancel();
        }
    }
}