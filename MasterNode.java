import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class MasterNode {
    private int masterPort;
    private TaskDistributor taskDistributor;
    private ResultAggregator resultAggregator;
    private WorkerHealthMonitor healthMonitor;
    private Map<String, WorkerInfo> workers;
    private ServerSocket serverSocket;
    private ExecutorService clientHandlerPool;
    private boolean isRunning;
    
    // Internet results tracking
    private Map<String, Double> internetResultsMap = new ConcurrentHashMap<>();
    private Map<String, InternetResult> internetResultsWithWorkers = new ConcurrentHashMap<>();
    private int expectedInternetResults = 0;
    private int receivedInternetResults = 0;
    private CountDownLatch internetLatch;
    
    private Map<String, WorkerMetrics> workerMetricsMap = new ConcurrentHashMap<>();
    Map<String, List<Double>> cpuHistoryMap = new HashMap<>();
    Map<String, List<Double>> ramHistoryMap = new HashMap<>();
    Map<String, Double> loadMap = new HashMap<>();

    public Map<String, WorkerMetrics> getWorkerMetricsMap() {
        return workerMetricsMap;
    }
    
    // Returns ONLY similarity scores (for backward compatibility)
    public Map<String, Double> getInternetResultsMap() {
        return internetResultsMap;
    }
    
    // Returns FULL results with worker info
    public Map<String, InternetResult> getInternetResultsWithWorkers() {
        return new HashMap<>(internetResultsWithWorkers);
    }
    
    public MasterNode(int port, String distributionStrategy) {
        this.masterPort = port;
        this.taskDistributor = new TaskDistributor(distributionStrategy);
        this.workers = new ConcurrentHashMap<>();
        this.clientHandlerPool = Executors.newCachedThreadPool();
        this.isRunning = false;
        
        this.healthMonitor = new WorkerHealthMonitor(taskDistributor, new WorkerHealthMonitor.HealthCallback() {
            @Override
            public void onWorkerFailed(String workerId) {
                System.out.println("⚠️ Worker " + workerId + " failed! Redistributing tasks...");
            }
            
            @Override
            public void onWorkerRecovered(String workerId) {
                System.out.println("✅ Worker " + workerId + " recovered!");
            }
            
            @Override
            public void onHeartbeatReceived(String workerId) {
                // Heartbeat received
            }
        });
    }
    
    public CountDownLatch getInternetLatch() {
        return internetLatch;
    }
    
    public void start() throws IOException {
        serverSocket = new ServerSocket(masterPort);
        isRunning = true;
        
        System.out.println("🚀 Master Node started on port " + masterPort);
        System.out.println("📡 Waiting for workers to connect...");
        
        while (isRunning) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("✅ Worker connected from: " + clientSocket.getInetAddress());
                new Thread(new ClientHandler(clientSocket)).start();
            } catch (IOException e) {
                if (isRunning) {
                    e.printStackTrace();
                }
            }
        }
    }
    
    public void stop() {
        isRunning = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        clientHandlerPool.shutdown();
        if (healthMonitor != null) {
            healthMonitor.stop();
        }
    }
    
    public void distributeInternetSearchTasks(List<Task> tasks) {
        expectedInternetResults = tasks.size();
        receivedInternetResults = 0;
        internetResultsMap.clear();
        internetResultsWithWorkers.clear();
        internetLatch = new CountDownLatch(tasks.size());
        
        taskDistributor.addTasks(tasks);
        Map<WorkerInfo, List<Task>> assignments = taskDistributor.distributeTasks();
        
        for (Map.Entry<WorkerInfo, List<Task>> entry : assignments.entrySet()) {
            WorkerInfo worker = entry.getKey();
            List<Task> workerTasks = entry.getValue();
            
            try {
                ObjectOutputStream out = worker.getOut();
                if (out != null) {
                    synchronized (worker.getSocket()) {
                        out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_INTERNET_TASK, workerTasks));
                        out.flush();
                    }
                    System.out.println("🌐 Sent " + workerTasks.size() + " internet tasks to " + worker.getWorkerId());
                }
            } catch (IOException e) {
                System.err.println("Failed to send internet tasks to " + worker.getWorkerId());
            }
        }
    }
    
    public void distributePlagiarismTask(Map<String, HashSet<String>> documents, 
                                      double suspiciousThreshold, 
                                      double plagiarismThreshold) {
        List<String> docNames = new ArrayList<>(documents.keySet());
        List<Task> tasks = new ArrayList<>();
        int taskId = 0;
        
        for (int i = 0; i < docNames.size(); i++) {
            for (int j = i + 1; j < docNames.size(); j++) {
                Task task = new Task(
                    "TASK_" + (taskId++),
                    docNames.get(i),
                    docNames.get(j),
                    documents.get(docNames.get(i)),
                    documents.get(docNames.get(j)),
                    taskId
                );
                tasks.add(task);
            }
        }
        
        int totalPairs = tasks.size();
        resultAggregator = new ResultAggregator(totalPairs);
        
        // Handle single worker case - assign ALL tasks
        if (workers.size() == 1) {
            WorkerInfo singleWorker = workers.values().iterator().next();
            try {
                ObjectOutputStream out = singleWorker.getOut();
                if (out != null) {
                    synchronized (singleWorker.getSocket()) {
                        out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_TASK_ASSIGNMENT, tasks));
                        out.flush();
                    }
                    System.out.println("📤 Assigned ALL " + tasks.size() + " tasks to " + singleWorker.getWorkerId());
                } else {
                    System.err.println("⚠️ No output stream for worker");
                }
            } catch (IOException e) {
                System.err.println("Failed to send tasks: " + e.getMessage());
            }
            return;
        }
        
        // Multiple workers - use TaskDistributor
        taskDistributor.addTasks(tasks);
        Map<WorkerInfo, List<Task>> assignments = taskDistributor.distributeTasks();
        
        for (Map.Entry<WorkerInfo, List<Task>> entry : assignments.entrySet()) {
            WorkerInfo worker = entry.getKey();
            List<Task> workerTasks = entry.getValue();
            
            try {
                ObjectOutputStream out = worker.getOut();
                if (out == null) {
                    System.err.println("⚠️ No output stream for " + worker.getWorkerId() + ", skipping");
                    continue;
                }
                synchronized (worker.getSocket()) {
                    out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_TASK_ASSIGNMENT, workerTasks));
                    out.flush();
                }
                System.out.println("📤 Assigned " + workerTasks.size() + " tasks to " + worker.getWorkerId());
            } catch (IOException e) {
                System.err.println("Failed to send tasks to " + worker.getWorkerId() + ": " + e.getMessage());
                if (healthMonitor != null) {
                    healthMonitor.updateHeartbeat(worker.getWorkerId());
                }
            }
        }
    }
    
    public ResultAggregator getResultAggregator() { 
        return resultAggregator; 
    }
    
    public Map<String, WorkerInfo> getWorkers() { 
        return workers; 
    }
    
    private class ClientHandler implements Runnable {
        private Socket socket;
        private String workerId;
        private ObjectOutputStream out;
        private ObjectInputStream in;
        
        public ClientHandler(Socket socket) {
            this.socket = socket;
        }
        
        @Override
        public void run() {
            try {
                // Create streams with proper order
                out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                in = new ObjectInputStream(socket.getInputStream());
                
                while (isRunning) {
                    NetworkProtocol message = (NetworkProtocol) in.readObject();
                    
                    if (message == null) continue;
                    
                    switch (message.getType()) {
                        case NetworkProtocol.MSG_REGISTER_WORKER:
                            this.workerId = (String) message.getData();
                            
                            WorkerInfo worker = new WorkerInfo(
                                workerId, 
                                socket.getInetAddress().getHostAddress(),
                                socket.getPort(),
                                socket
                            );
                            worker.setOut(out);
                            workers.put(workerId, worker);
                            taskDistributor.addWorker(worker);
                            if (healthMonitor != null) {
                                healthMonitor.addWorker(worker);
                            }

                            synchronized (socket) {
                                out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_WORKER_STATUS, "REGISTERED"));
                                out.flush();
                            }
                            System.out.println("✅ Worker registered: " + workerId);
                            break;
                            
                        case NetworkProtocol.MSG_HEARTBEAT:
                            Object data = message.getData();
                            if (data instanceof WorkerMetrics) {
                                WorkerMetrics metrics = (WorkerMetrics) data;
                                WorkerInfo workerInfo = workers.get(workerId);
                                if (workerInfo != null) {
                                    workerInfo.setAvgCpu(metrics.cpuUsagePercent);
                                    workerInfo.setPeakCpu(Math.max(workerInfo.getPeakCpu(), metrics.cpuUsagePercent));
                                    workerInfo.setUsedRam(metrics.usedMemory / 1024.0 / 1024.0);
                                    workerInfo.setFreeRam(metrics.freeMemory / 1024.0 / 1024.0);
                                    workerInfo.setLoadPercent(metrics.cpuUsagePercent);
                                }

                                cpuHistoryMap.putIfAbsent(metrics.workerId, new ArrayList<>());
                                ramHistoryMap.putIfAbsent(metrics.workerId, new ArrayList<>());
                                cpuHistoryMap.get(metrics.workerId).add(metrics.cpuUsagePercent);
                                ramHistoryMap.get(metrics.workerId).add(metrics.usedMemory / 1024.0 / 1024.0);
                                workerMetricsMap.put(metrics.workerId, metrics);

                                if (healthMonitor != null) {
                                    healthMonitor.updateHeartbeat(metrics.workerId);
                                }
                            } else if (healthMonitor != null) {
                                healthMonitor.updateHeartbeat(workerId);
                            }
                            break;
                            
                        case NetworkProtocol.MSG_TASK_RESULT:
                            Result result = (Result) message.getData();
                            if (resultAggregator != null) {
                                resultAggregator.addResult(result);
                                taskDistributor.markTaskCompleted(result.getTaskId(), workerId);
                                
                                Map<String, Double> dist = resultAggregator.getLoadDistribution();
                                for (WorkerInfo w : workers.values()) {
                                    try {
                                        ObjectOutputStream workerOut = w.getOut();
                                        if (workerOut != null) {
                                            synchronized (w.getSocket()) {
                                                workerOut.writeObject(new NetworkProtocol(NetworkProtocol.MSG_LOAD_DISTRIBUTION, dist));
                                                workerOut.flush();
                                            }
                                        }
                                    } catch (IOException e) {
                                        System.err.println("Failed to send load distribution to " + w.getWorkerId());
                                    }
                                }
                            }
                            break;
                            
                        case NetworkProtocol.MSG_INTERNET_RESULT:
                            Object internetData = message.getData();
                            if (internetData instanceof InternetResult) {
                                InternetResult internetResult = (InternetResult) internetData;
                                
                                // Store both the simple map and full result map
                                internetResultsMap.put(internetResult.getDocName(), internetResult.getSimilarity());
                                internetResultsWithWorkers.put(internetResult.getDocName(), internetResult);
                                receivedInternetResults++;
                                
                                System.out.println("🌐 Internet result " + receivedInternetResults
                                    + "/" + expectedInternetResults
                                    + " — " + internetResult.getDocName()
                                    + " = " + String.format("%.2f", internetResult.getSimilarity()) + "%"
                                    + " (from worker: " + internetResult.getWorkerId() + ")");
                                
                                if (internetLatch != null) internetLatch.countDown();
                            }
                            break;
                            
                        case NetworkProtocol.MSG_SHUTDOWN:
                            System.out.println("👋 Worker " + workerId + " shutting down");
                            return;
                    }
                }
            } catch (EOFException e) {
                System.out.println("📴 Worker " + workerId + " disconnected normally");
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("⚠️ Lost connection to worker: " + workerId + " - " + e.getMessage());
            } finally {
                if (workerId != null) {
                    if (healthMonitor != null) {
                        healthMonitor.removeWorker(workerId);
                    }
                    workers.remove(workerId);
                }
                try { 
                    if (socket != null) socket.close(); 
                } catch (IOException ignored) {}
            }
        }
    }
}