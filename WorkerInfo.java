import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Date;
import java.util.List;
import java.util.ArrayList;

public class WorkerInfo {
    private String workerId;
    private String ipAddress;
    private int port;
    private Socket socket;
    private String status; // ACTIVE, BUSY, OFFLINE
    private List<String> assignedTasks;
    private List<String> completedTasks;
    private Date lastHeartbeat;
    private int currentLoad;
    private long averageProcessingTime;

    public double avgCpu;
    public double peakCpu;

    public double usedRam;
    public double freeRam;

    public double loadPercent; 
    public double efficiencyScore;
      private List<Long> cpuHistory = new ArrayList<>();
    private List<Long> ramHistory = new ArrayList<>();
    // Add this field to WorkerInfo class
private ObjectOutputStream out;

// Add these methods
public ObjectOutputStream getOut() { return out; }
public void setOut(ObjectOutputStream out) { this.out = out; }
    public WorkerInfo(String workerId, String ipAddress, int port, Socket socket) {
        this.workerId = workerId;
        this.ipAddress = ipAddress;
        this.port = port;
        this.socket = socket;
        this.status = "ACTIVE";
        this.assignedTasks = new ArrayList<>();
        this.completedTasks = new ArrayList<>();
        this.lastHeartbeat = new Date();
        this.currentLoad = 0;
        this.averageProcessingTime = 0;
         this.avgCpu = 0.0;
        this.peakCpu = 0.0;
        this.usedRam = 0.0;
        this.freeRam = 0.0;
        this.loadPercent = 0.0;
    }
    
    // Getters and Setters
    public String getWorkerId() { return workerId; }
    public String getIpAddress() { return ipAddress; }
    public int getPort() { return port; }
    public Socket getSocket() { return socket; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<String> getAssignedTasks() { return assignedTasks; }
    public List<String> getCompletedTasks() { return completedTasks; }
    public Date getLastHeartbeat() { return lastHeartbeat; }
    public void setLastHeartbeat(Date lastHeartbeat) { this.lastHeartbeat = lastHeartbeat; }
    public int getCurrentLoad() { return currentLoad; }
    public void setCurrentLoad(int currentLoad) { this.currentLoad = currentLoad; }
    public long getAverageProcessingTime() { return averageProcessingTime; }
    public void setAverageProcessingTime(long averageProcessingTime) { 
        this.averageProcessingTime = averageProcessingTime; 
    }
    public void setAvgCpu(double avgCpu) { this.avgCpu = avgCpu; }
public void setPeakCpu(double peakCpu) { this.peakCpu = peakCpu; }
public void setUsedRam(double usedRam) { this.usedRam = usedRam; }
public void setFreeRam(double freeRam) { this.freeRam = freeRam; }
public void setLoadPercent(double loadPercent) { this.loadPercent = loadPercent; }


    public int getPendingTasks() { return assignedTasks.size() - completedTasks.size(); }
    public double getAvgCpu() { return avgCpu; }
    public double getPeakCpu() { return peakCpu; }
    public double getUsedRam() { return usedRam; }
    public double getFreeRam() { return freeRam; }
    public double getLoadPercent() { return loadPercent; }
    
    public void updateMetrics(double cpuUsage, long usedMemory, long freeMemory) {
        // Update CPU metrics
        this.avgCpu = (this.avgCpu * 0.7) + (cpuUsage * 0.3); // Exponential moving average
        if (cpuUsage > this.peakCpu) this.peakCpu = cpuUsage;
        
        // Update RAM metrics
        this.usedRam = usedMemory / (1024.0 * 1024.0); // Convert to MB
        this.freeRam = freeMemory / (1024.0 * 1024.0);
        
        // Update load percentage
        this.loadPercent = cpuUsage;
        
        // Store history (keep last 30 samples)
        cpuHistory.add((long) cpuUsage);
        if (cpuHistory.size() > 30) cpuHistory.remove(0);
        
        ramHistory.add((long) this.usedRam);
        if (ramHistory.size() > 30) ramHistory.remove(0);
    }
}