import java.io.Serializable;

public class WorkerMetrics implements Serializable {
    private static final long serialVersionUID = 1L;
    
    // Basic Info
    public String workerId;
    public long timestamp;
    
    // CPU Metrics
    public double cpuUsagePercent;
    public double peakCpu;
    public double avgCpu;
    public double systemCpuLoad;
    
    // Memory Metrics
    public long usedMemory;
    public long freeMemory;
    public long totalMemory;
    public long maxMemory;
    public double minFreeMemory;
    public double maxUsedMemory;
    
    // Load Metrics
    public double loadPercent;
    
    // System Info
    public int availableProcessors;
    
    public WorkerMetrics() {}
    
    public WorkerMetrics(String workerId) {
        this.workerId = workerId;
        this.timestamp = System.currentTimeMillis();
    }
    
    public double getUsedMemoryMB() {
        return usedMemory / (1024.0 * 1024.0);
    }
    
    public double getFreeMemoryMB() {
        return freeMemory / (1024.0 * 1024.0);
    }
    
    public double getTotalMemoryMB() {
        return totalMemory / (1024.0 * 1024.0);
    }
    
    public double getMaxMemoryMB() {
        return maxMemory / (1024.0 * 1024.0);
    }
    
    @Override
    public String toString() {
        return String.format("WorkerMetrics{id='%s', cpu=%.1f%%, peakCpu=%.1f%%, avgCpu=%.1f%%, ram=%.1fMB, load=%.1f%%}",
            workerId, cpuUsagePercent, peakCpu, avgCpu, getUsedMemoryMB(), loadPercent);
    }
}