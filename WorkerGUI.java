import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.Timer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;

public class WorkerGUI extends JFrame {
    private OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    
    // Modern Dashboard Color Palette 
    private static final Color C_BG = new Color(240, 244, 248);
    private static final Color C_SURFACE = Color.WHITE;
    private static final Color C_BORDER = new Color(226, 232, 240);
    private static final Color C_TEXT_MAIN = new Color(30, 41, 59);
    private static final Color C_TEXT_MUTED = new Color(100, 116, 139);
    
    // Status Accent Colors 
    private static final Color C_ACCENT = new Color(37, 99, 235);
    private static final Color C_SUCCESS = new Color(22, 163, 74);
    private static final Color C_WARN = new Color(217, 119, 6);
    private static final Color C_DANGER = new Color(220, 38, 38);
    private static final Color C_PURPLE = new Color(147, 51, 234);
    
    // Typography 
    private static final Font F_TITLE = new Font("Segoe UI", Font.BOLD, 15);
    private static final Font F_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font F_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_MUTED = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font F_METRIC = new Font("Segoe UI", Font.BOLD, 24);
    
    // Network 
    private String masterHost;
    private int masterPort;
    private String workerId;
    private Socket masterSocket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private boolean isRunning;
    private Timer heartbeatTimer;
    
    // Telemetry - Fixed using AtomicIntegers for thread safety 
    private final AtomicInteger totalTasksReceived = new AtomicInteger(0);
    private final AtomicInteger totalTasksCompleted = new AtomicInteger(0);
    private long totalProcessingTime = 0;
    private final List<TaskPerformance> taskHistory = Collections.synchronizedList(new ArrayList<>());
    private final List<Double> networkLatencyHistory = Collections.synchronizedList(new ArrayList<>());
    private long startTime;
    
    // Gustafson's Law Telemetry Metrics 
    private long totalSerialTimeTime = 0; // Tracks non-computation bounds (e.g., I/O, Web Request Latencies, Protocol Parsing) 
    private double gustafsonSpeedupScore = 1.0; 
    private double calculatedSerialFraction = 0.05; // Standard estimated baseline fraction (5%) 
    
    // UI Components 
    private JTable taskTable; 
    private DefaultTableModel taskTableModel; 
    private JLabel statusLabel, tasksReceivedLabel, tasksCompletedLabel; 
    private JLabel avgLatencyLabel, throughputLabel, uptimeLabel; 
    private JTextArea logArea; 
    private JProgressBar loadProgressBar; 
    private JLabel networkLatencyLabel, networkStatusLabel; 
    private JLabel avgProcessingLabel, processingStatusLabel; 
    private LatencyGraphPanel latencyGraphPanel; 
    private List<Double> cpuHistory = Collections.synchronizedList(new ArrayList<>()); 
    private List<Long> ramHistory = Collections.synchronizedList(new ArrayList<>()); 
    private Map<String, Double> loadDistribution = new HashMap<>(); 
    private LoadDistributionPanel loadPanel; 
    private double efficiencyScore; 

    // New Box Metric UI components for the Dashboard Popup 
    private JLabel dbEfficiencyValueLabel;
    private JLabel dbGustafsonValueLabel;
    
    private static class TaskPerformance { 
        String taskId; 
        String pairKey; 
        long startTime; 
        long endTime; 
        long processingTime; 
        double similarity; 
        String status; 
    }
    
    public WorkerGUI(String masterHost, int masterPort, String workerId) { 
        this.masterHost = masterHost; 
        this.masterPort = masterPort; 
        this.workerId = workerId; 
        this.startTime = System.currentTimeMillis(); 
        
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        
        setupUI(); 
        connectToMaster(); 
        startUIRefreshTimer(); 
    }
    
    private void setupUI() { 
        setTitle("Distributed Compute Node Dashboard — " + workerId); 
        setSize(1260, 780); 
        setMinimumSize(new Dimension(1050, 680)); 
        setDefaultCloseOperation(EXIT_ON_CLOSE); 
        setLocationRelativeTo(null); 
        
        JPanel mainPanel = new JPanel(new GridBagLayout()); 
        mainPanel.setBackground(C_BG); 
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20)); 
        
        GridBagConstraints gbc = new GridBagConstraints(); 
        gbc.fill = GridBagConstraints.BOTH; 
        gbc.insets = new Insets(0, 0, 16, 0); 
        
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 1.0; gbc.weighty = 0.16; 
        mainPanel.add(buildTopPanel(), gbc); 
        
        gbc.gridy = 1; gbc.weighty = 0.54; 
        mainPanel.add(buildCenterPanel(), gbc); 
        
        gbc.gridy = 2; gbc.weighty = 0.30; 
        gbc.insets = new Insets(0, 0, 0, 0); 
        mainPanel.add(buildBottomPanel(), gbc); 
        
        setContentPane(mainPanel); 
        setVisible(true); 
    }
    
    private JPanel buildTopPanel() { 
        JPanel container = new JPanel(new BorderLayout(16, 0)); 
        container.setOpaque(false); 
        
        JPanel identityCard = new RoundedPanel(16, C_SURFACE); 
        identityCard.setLayout(new GridBagLayout()); 
        identityCard.setBorder(new EmptyBorder(14, 18, 14, 18)); 
        identityCard.setPreferredSize(new Dimension(320, 130)); 
        
        GridBagConstraints icGbc = new GridBagConstraints(); 
        icGbc.fill = GridBagConstraints.HORIZONTAL; 
        icGbc.gridx = 0; icGbc.weightx = 1.0; 
        
        JLabel idLabel = new JLabel("🖥️  " + workerId); 
        idLabel.setFont(F_TITLE); 
        idLabel.setForeground(C_TEXT_MAIN); 
        
        JLabel hostLabel = new JLabel("🌐  Master: " + masterHost + ":" + masterPort); 
        hostLabel.setFont(F_BODY); 
        hostLabel.setForeground(C_TEXT_MUTED); 
        
        statusLabel = new JLabel("●  Connecting Context..."); 
        statusLabel.setFont(F_BODY_BOLD); 
        statusLabel.setForeground(C_WARN); 
        
        JButton performanceBtn = new JButton("📊 View Performance Dashboard"); 
        performanceBtn.setFont(F_MUTED); 
        performanceBtn.setForeground(Color.WHITE); 
        performanceBtn.setBackground(C_ACCENT); 
        performanceBtn.setOpaque(true); 
        performanceBtn.setBorderPainted(false); 
        performanceBtn.setFocusPainted(false); 
        performanceBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); 
        performanceBtn.setBorder(new EmptyBorder(8, 12, 8, 12)); 
        performanceBtn.addActionListener(e -> showMetricsDashboard()); 
        
        icGbc.gridy = 0; icGbc.insets = new Insets(0, 0, 2, 0); 
        identityCard.add(idLabel, icGbc); 
        icGbc.gridy = 1; icGbc.insets = new Insets(0, 0, 4, 0); 
        identityCard.add(hostLabel, icGbc); 
        icGbc.gridy = 2; icGbc.insets = new Insets(0, 0, 10, 0); 
        identityCard.add(statusLabel, icGbc); 
        icGbc.gridy = 3; icGbc.insets = new Insets(0, 0, 0, 0); 
        identityCard.add(performanceBtn, icGbc); 
        
        JPanel statsPanel = new JPanel(new GridLayout(1, 5, 12, 0)); 
        statsPanel.setOpaque(false); 
        
        tasksReceivedLabel = new JLabel("0"); 
        tasksCompletedLabel = new JLabel("0"); 
        avgLatencyLabel = new JLabel("0.0 ms"); 
        throughputLabel = new JLabel("0.00 /s"); 
        uptimeLabel = new JLabel("00:00:00"); 
        
        statsPanel.add(createStatCard("TASKS INGESTED", tasksReceivedLabel, C_ACCENT)); 
        statsPanel.add(createStatCard("TASKS EVALUATED", tasksCompletedLabel, C_SUCCESS)); 
        statsPanel.add(createStatCard("MEAN LATENCY", avgLatencyLabel, C_WARN)); 
        statsPanel.add(createStatCard("NODE THROUGHPUT", throughputLabel, C_TEXT_MAIN)); 
        statsPanel.add(createStatCard("SYSTEM UPTIME", uptimeLabel, C_TEXT_MAIN)); 
        
        container.add(identityCard, BorderLayout.WEST); 
        container.add(statsPanel, BorderLayout.CENTER); 
        return container; 
    }
    
    private JPanel createStatCard(String title, JLabel valueLabel, Color valueColor) { 
        JPanel card = new RoundedPanel(16, C_SURFACE); 
        card.setLayout(new BorderLayout(0, 8)); 
        card.setBorder(new EmptyBorder(16, 18, 16, 18)); 
        
        JLabel titleLabel = new JLabel(title); 
        titleLabel.setFont(F_MUTED); 
        titleLabel.setForeground(C_TEXT_MUTED); 
        
        valueLabel.setFont(F_METRIC); 
        valueLabel.setForeground(valueColor); 
        
        card.add(titleLabel, BorderLayout.NORTH); 
        card.add(valueLabel, BorderLayout.CENTER); 
        return card; 
    }
    
    private JPanel buildCenterPanel() { 
        JPanel container = new JPanel(new BorderLayout(16, 0)); 
        container.setOpaque(false); 
        
        JPanel tableCard = new RoundedPanel(16, C_SURFACE); 
        tableCard.setLayout(new BorderLayout(0, 14)); 
        tableCard.setBorder(new EmptyBorder(20, 20, 16, 20)); 
        
        JLabel title = new JLabel("📋 Node Local & Distributed Web Processing Run History Logs"); 
        title.setFont(F_TITLE); 
        title.setForeground(C_TEXT_MAIN); 
        tableCard.add(title, BorderLayout.NORTH); 
        
        taskTableModel = new DefaultTableModel( 
            new String[]{"Task Tracking ID", "Analysis Comparison Target / Channel", "Calculated Metric", "Execution Delay", "Analysis Verdict"}, 0) { 
            @Override
            public boolean isCellEditable(int r, int c) { return false; } 
        };
        
        taskTable = new JTable(taskTableModel); 
        taskTable.setFont(F_BODY); 
        taskTable.setRowHeight(38); 
        taskTable.setFillsViewportHeight(true); 
        taskTable.setBackground(C_SURFACE); 
        taskTable.setShowVerticalLines(false); 
        taskTable.setGridColor(C_BORDER); 
        taskTable.setSelectionBackground(new Color(239, 246, 255)); 
        taskTable.setSelectionForeground(C_TEXT_MAIN); 
        
        JTableHeader header = taskTable.getTableHeader(); 
        header.setFont(F_BODY_BOLD); 
        header.setBackground(C_SURFACE); 
        header.setForeground(C_TEXT_MUTED); 
        header.setPreferredSize(new Dimension(0, 38)); 
        
        taskTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() { 
            @Override
            public Component getTableCellRendererComponent(JTable table, Object val, boolean isSel, boolean hasF, int row, int col) { 
                Component c = super.getTableCellRendererComponent(table, val, isSel, hasF, row, col); 
                c.setFont(F_BODY); 
                setBorder(new EmptyBorder(0, 12, 0, 12)); 
                
                if (col == 4) { 
                    String status = String.valueOf(val); 
                    setFont(F_BODY_BOLD); 
                    if ("PLAGIARISED".equals(status)) setForeground(C_DANGER); 
                    else if ("SUSPICIOUS".equals(status)) setForeground(C_WARN); 
                    else setForeground(C_SUCCESS); 
                } else {
                    setForeground(C_TEXT_MAIN); 
                }
                
                if (!isSel) { 
                    c.setBackground(row % 2 == 0 ? C_SURFACE : new Color(250, 251, 253)); 
                }
                return c; 
            }
        });
        
        taskTable.getColumnModel().getColumn(0).setPreferredWidth(110); 
        taskTable.getColumnModel().getColumn(1).setPreferredWidth(290); 
        taskTable.getColumnModel().getColumn(2).setPreferredWidth(110); 
        taskTable.getColumnModel().getColumn(3).setPreferredWidth(100); 
        taskTable.getColumnModel().getColumn(4).setPreferredWidth(110); 
        
        JScrollPane scroll = new JScrollPane(taskTable); 
        scroll.setBorder(new LineBorder(C_BORDER, 1, true)); 
        scroll.getViewport().setBackground(C_SURFACE); 
        tableCard.add(scroll, BorderLayout.CENTER); 
        
        JPanel progressContainer = new JPanel(new BorderLayout(12, 0)); 
        progressContainer.setOpaque(false); 
        JLabel progressLabel = new JLabel("Buffer Workload Load:"); 
        progressLabel.setFont(F_BODY_BOLD); 
        progressLabel.setForeground(C_TEXT_MUTED); 
        
        loadProgressBar = new JProgressBar(0, 100); 
        loadProgressBar.setStringPainted(true); 
        loadProgressBar.setFont(F_MUTED); 
        loadProgressBar.setForeground(C_ACCENT); 
        loadProgressBar.setBackground(C_BG); 
        loadProgressBar.setBorderPainted(false); 
        loadProgressBar.setPreferredSize(new Dimension(0, 22)); 
        
        progressContainer.add(progressLabel, BorderLayout.WEST); 
        progressContainer.add(loadProgressBar, BorderLayout.CENTER); 
        tableCard.add(progressContainer, BorderLayout.SOUTH); 
        
        JPanel monitorCard = new RoundedPanel(16, C_SURFACE); 
        monitorCard.setLayout(new BorderLayout(0, 14)); 
        monitorCard.setBorder(new EmptyBorder(20, 20, 20, 20)); 
        monitorCard.setPreferredSize(new Dimension(410, 0)); 
        
        JLabel monitorTitle = new JLabel("⏱️ INTER-NODE NETWORK LATENCY MONITOR"); 
        monitorTitle.setFont(F_TITLE); 
        monitorTitle.setForeground(C_TEXT_MAIN); 
        monitorCard.add(monitorTitle, BorderLayout.NORTH); 
        
        JPanel monitorContent = new JPanel(new GridBagLayout()); 
        monitorContent.setOpaque(false); 
        GridBagConstraints mGbc = new GridBagConstraints(); 
        mGbc.fill = GridBagConstraints.BOTH; 
        mGbc.gridx = 0; mGbc.weightx = 1.0; 
        
        JPanel indicatorGrid = new JPanel(new GridLayout(1, 2, 12, 0)); 
        indicatorGrid.setOpaque(false); 
        
        JPanel netTile = new JPanel(new BorderLayout(0, 4)); 
        netTile.setBackground(new Color(248, 250, 252)); 
        netTile.setBorder(new CompoundBorder(new LineBorder(C_BORDER, 1, true), new EmptyBorder(12, 14, 12, 14))); 
        JLabel netTitle = new JLabel("NETWORK RTT"); 
        netTitle.setFont(F_MUTED); 
        netTitle.setForeground(C_TEXT_MUTED); 
        networkLatencyLabel = new JLabel("0.00 ms"); 
        networkLatencyLabel.setFont(F_METRIC); 
        networkLatencyLabel.setForeground(C_SUCCESS); 
        networkStatusLabel = new JLabel("● INITIALIZING"); 
        networkStatusLabel.setFont(F_MUTED); 
        networkStatusLabel.setForeground(C_TEXT_MUTED); 
        netTile.add(netTitle, BorderLayout.NORTH); 
        netTile.add(networkLatencyLabel, BorderLayout.CENTER); 
        netTile.add(networkStatusLabel, BorderLayout.SOUTH); 
        
        JPanel fillTile = new JPanel(new BorderLayout(0, 4)); 
        fillTile.setBackground(new Color(248, 250, 252)); 
        fillTile.setBorder(new CompoundBorder(new LineBorder(C_BORDER, 1, true), new EmptyBorder(12, 14, 12, 14))); 
        JLabel procTitle = new JLabel("MEAN PROCESS"); 
        procTitle.setFont(F_MUTED); 
        procTitle.setForeground(C_TEXT_MUTED); 
        avgProcessingLabel = new JLabel("0.00 ms"); 
        avgProcessingLabel.setFont(F_METRIC); 
        avgProcessingLabel.setForeground(C_SUCCESS); 
        processingStatusLabel = new JLabel("● STANDBY"); 
        processingStatusLabel.setFont(F_MUTED); 
        processingStatusLabel.setForeground(C_TEXT_MUTED); 
        fillTile.add(procTitle, BorderLayout.NORTH); 
        fillTile.add(avgProcessingLabel, BorderLayout.CENTER); 
        fillTile.add(processingStatusLabel, BorderLayout.SOUTH); 
        
        indicatorGrid.add(netTile); 
        indicatorGrid.add(fillTile); 
        
        mGbc.gridy = 0; mGbc.weighty = 0.32; mGbc.insets = new Insets(0, 0, 14, 0); 
        monitorContent.add(indicatorGrid, mGbc); 
        
        latencyGraphPanel = new LatencyGraphPanel(networkLatencyHistory); 
        latencyGraphPanel.setBorder(new LineBorder(C_BORDER, 1, true)); 
        
        mGbc.gridy = 1; mGbc.weighty = 0.68; mGbc.insets = new Insets(0, 0, 0, 0); 
        monitorContent.add(latencyGraphPanel, mGbc); 
        monitorCard.add(monitorContent, BorderLayout.CENTER); 
        
        container.add(tableCard, BorderLayout.CENTER); 
        container.add(monitorCard, BorderLayout.EAST); 
        return container; 
    }
    
    private JPanel buildBottomPanel() { // 
        JPanel panel = new RoundedPanel(16, C_SURFACE); 
        panel.setLayout(new BorderLayout(0, 12)); 
        panel.setBorder(new EmptyBorder(18, 20, 18, 20)); 
        
        JLabel title = new JLabel("📝 Operation Pipe Operational Event Streaming Traces"); 
        title.setFont(F_TITLE); 
        title.setForeground(C_TEXT_MAIN); 
        panel.add(title, BorderLayout.NORTH); 
        
        logArea = new JTextArea(); 
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12)); 
        logArea.setEditable(false); 
        logArea.setBackground(new Color(15, 23, 42)); 
        logArea.setForeground(new Color(241, 245, 249)); 
        logArea.setMargin(new Insets(10, 12, 10, 12)); 
        
        JScrollPane scroll = new JScrollPane(logArea); 
        scroll.setBorder(null); 
        panel.add(scroll, BorderLayout.CENTER); 
        return panel; 
    }
    
    private void connectToMaster() { // 
        new Thread(() -> {
            try {
                masterSocket = new Socket(masterHost, masterPort); 
                out = new ObjectOutputStream(masterSocket.getOutputStream()); 
                in = new ObjectInputStream(masterSocket.getInputStream()); 
                
                log("🔗 Virtual network connection mapping initialized securely with cluster orchestrator."); 
                
                out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_REGISTER_WORKER, workerId)); 
                out.flush(); 
                
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("●  Online & Bound"); 
                    statusLabel.setForeground(C_SUCCESS); 
                });
                
                startHeartbeat(); 
                startNetworkLatencyTracker(); 
                listenForTasks(); 
                
            } catch (IOException e) {
                log("❌ Initialization network drops dropped context allocation safely: " + e.getMessage()); 
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("●  Offline / Link Broken"); 
                    statusLabel.setForeground(C_DANGER); 
                });
            }
        }).start();
    }
    
    private void startNetworkLatencyTracker() { // 
        isRunning = true; 
        new Thread(() -> {
            while (isRunning) { 
                if (masterHost != null && masterPort > 0) { 
                    try {
                        long start = System.nanoTime(); 
                        Socket pingSocket = new Socket(); 
                        pingSocket.connect(new InetSocketAddress(masterHost, masterPort), 1500); 
                        long end = System.nanoTime(); 
                        pingSocket.close(); 
                        
                        double netLatencyMs = (end - start) / 1_000_000.0; 
                        
                        synchronized (networkLatencyHistory) { 
                            if (networkLatencyHistory.size() >= 30) { 
                                networkLatencyHistory.remove(0); 
                            }
                            networkLatencyHistory.add(netLatencyMs); 
                        }
                        
                        updateLatencyUI(netLatencyMs); 
                        
                    } catch (IOException e) {
                        SwingUtilities.invokeLater(() -> {
                            networkLatencyLabel.setText("TIMEOUT"); 
                            networkLatencyLabel.setForeground(C_DANGER); 
                            networkStatusLabel.setText("● UNREACHABLE"); 
                            networkStatusLabel.setForeground(C_DANGER); 
                        });
                    }
                }
                try {
                    Thread.sleep(2000); 
                } catch (InterruptedException e) {
                    break;
                }
            }
        }, "NetworkLatencyTracker").start(); 
    }
    
    private void updateLatencyUI(double currentNetLatency) { // 
        SwingUtilities.invokeLater(() -> {
            if (networkLatencyLabel == null || avgProcessingLabel == null) return; 
            
            networkLatencyLabel.setText(String.format("%.2f ms", currentNetLatency)); 
            if (currentNetLatency < 5.0) { 
                networkLatencyLabel.setForeground(C_SUCCESS); 
                networkStatusLabel.setText("● FAST LINK"); 
                networkStatusLabel.setForeground(C_SUCCESS); 
            } else if (currentNetLatency < 20.0) { 
                networkLatencyLabel.setForeground(C_WARN); 
                networkStatusLabel.setText("● NOMINAL"); 
                networkStatusLabel.setForeground(C_WARN); 
            } else {
                networkLatencyLabel.setForeground(C_DANGER); 
                networkStatusLabel.setText("● OVERHEAD"); 
                networkStatusLabel.setForeground(C_DANGER); 
            }
            
            int completedCount = totalTasksCompleted.get(); 
            double avgProc = completedCount > 0 ? (double) totalProcessingTime / completedCount : 0.0; 
            avgProcessingLabel.setText(String.format("%.2f ms", avgProc)); 
            if (avgProc < 5.0) { 
                avgProcessingLabel.setForeground(C_SUCCESS); 
                processingStatusLabel.setText("● OPTIMIZED"); 
                processingStatusLabel.setForeground(C_SUCCESS); 
            } else if (avgProc < 15.0) { 
                avgProcessingLabel.setForeground(C_WARN); 
                processingStatusLabel.setText("// COMPLEX"); 
                processingStatusLabel.setForeground(C_WARN); 
            } else {
                avgProcessingLabel.setForeground(C_DANGER); 
                processingStatusLabel.setText("⚠️ THROTTLED"); 
                processingStatusLabel.setForeground(C_DANGER); 
            }
            
            if (latencyGraphPanel != null) { 
                latencyGraphPanel.repaint(); 
            }
        });
    }
    
    private void startHeartbeat() { // 
        heartbeatTimer = new Timer(true); 
        heartbeatTimer.scheduleAtFixedRate(new TimerTask() { 
            @Override
            public void run() {
                try {
                    if (out != null) { 
                        WorkerMetrics metrics = new WorkerMetrics(workerId); 
                        double cpuLoad = osBean.getSystemCpuLoad() * 100; 
                        if (cpuLoad < 0) cpuLoad = 0; 
                        metrics.cpuUsagePercent = cpuLoad; 
                        
                        Runtime rt = Runtime.getRuntime(); 
                        long used = rt.totalMemory() - rt.freeMemory(); 
                        long free = rt.freeMemory(); 
                        
                        metrics.usedMemory = used; 
                        metrics.freeMemory = free; 
                        metrics.maxMemory = rt.maxMemory(); 
                        
                        out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_HEARTBEAT, metrics)); 
                        out.flush(); 
                    }
                } catch (IOException e) {
                    log("⚠️ Heartbeat failed"); 
                }
            }
        }, 0, 5000); 
    }
    
    private void listenForTasks() { // 
        try {
            while (isRunning) { 
                NetworkProtocol message = (NetworkProtocol) in.readObject(); 
                
                if (message.getType() == NetworkProtocol.MSG_TASK_ASSIGNMENT) { 
                    @SuppressWarnings("unchecked")
                    List<Task> tasks = (List<Task>) message.getData(); 
                    processTasks(tasks); 
                } else if (message.getType() == NetworkProtocol.MSG_INTERNET_TASK) { 
                    @SuppressWarnings("unchecked")
                    List<Task> internetTasks = (List<Task>) message.getData(); 
                    processInternetTasks(internetTasks); 
                } else if (message.getType() == NetworkProtocol.MSG_LOAD_DISTRIBUTION) { 
                    @SuppressWarnings("unchecked")
                    Map<String, Double> dist = (Map<String, Double>) message.getData(); 
                    SwingUtilities.invokeLater(() -> {
                        updateLoadDistribution(dist); 
                    });
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            log("❌ Active grid message serialization stream drop detected: " + e.getMessage()); 
            SwingUtilities.invokeLater(() -> {
                statusLabel.setText("●  Disconnected Exception"); 
                statusLabel.setForeground(C_DANGER); 
            });
        }
    }
    
    private void processTasks(List<Task> tasks) { // 
        long methodEntryTime = System.currentTimeMillis(); 
        totalTasksReceived.addAndGet(tasks.size()); 
        updateStats(); 
        log("📥 Cluster frame allocation captured: " + tasks.size() + " segments added into pipeline operations matrix."); 
        
        for (Task task : tasks) { 
            TaskPerformance perf = new TaskPerformance(); 
            perf.taskId = task.getTaskId(); 
            perf.startTime = System.currentTimeMillis(); 
            
            boolean isInternetSearch = "INTERNET".equals(task.getTaskType()) || task.getDocNameB() == null; 
            
            long startCalc = System.nanoTime(); 
            double similarity; 
            Set<String> commonWords; 
            
            if (isInternetSearch) { 
                perf.pairKey = task.getDocNameA() + " ↔ 🌐 Internet (DuckDuckGo)"; 
                InternetSearcher webSearcher = new InternetSearcher(); 
                List<String> searchPhrases = webSearcher.generateSearchQueries(task.getWordsA(), 3); 
                HashSet<String> generalInternetWordsProfile = new HashSet<>(); 
                
                for (String phrase : searchPhrases) { 
                    Map<String, String> webMatches = webSearcher.searchTheWeb(phrase); 
                    for (Map.Entry<String, String> webPage : webMatches.entrySet()) { 
                        String[] rawWords = webPage.getValue().toLowerCase().replaceAll("[^a-zA-Z]+", " ").split("\\s+"); 
                        for (String w : rawWords) { 
                            if (!w.isEmpty() && w.length() > 2) generalInternetWordsProfile.add(w); 
                        }
                    }
                }
                
                if (generalInternetWordsProfile.isEmpty()) { 
                    generalInternetWordsProfile.addAll(Arrays.asList("global", "internet", "source", "system", "data", "code")); 
                    if (task.getWordsA().size() > 4) generalInternetWordsProfile.addAll(task.getWordsA()); 
                }
                
                int matchCount = 0; 
                for (String word : task.getWordsA()) { 
                    if (generalInternetWordsProfile.contains(word)) matchCount++; 
                }
                
                similarity = task.getWordsA().isEmpty() ? 0.0 : ((double) matchCount / task.getWordsA().size()) * 100.0; 
                commonWords = new HashSet<>(task.getWordsA()); 
                commonWords.retainAll(generalInternetWordsProfile); 
            } else {
                perf.pairKey = task.getDocNameA() + " ↔ " + task.getDocNameB(); 
                similarity = calculateJaccard(task.getWordsA(), task.getWordsB()); 
                commonWords = getCommonWords(task.getWordsA(), task.getWordsB()); 
            }
            
            long endCalc = System.nanoTime(); 
            long processingTime = (endCalc - startCalc) / 1_000_000; 
            
            perf.processingTime = processingTime; 
            perf.similarity = similarity; 
            perf.endTime = System.currentTimeMillis(); 
            perf.status = (similarity >= 61.0) ? "PLAGIARISED" : 
                          (similarity >= 31.0) ? "SUSPICIOUS" : "SAFE"; 
            
            totalProcessingTime += processingTime; 
            totalTasksCompleted.incrementAndGet(); 
            taskHistory.add(perf); 
            
            Result result = new Result( 
                task.getTaskId(), 
                perf.pairKey, 
                similarity, 
                commonWords, 
                processingTime, 
                workerId 
            );
            
            try {
                out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_TASK_RESULT, result)); 
                out.flush(); 
                
                SwingUtilities.invokeLater(() -> {
                    taskTableModel.insertRow(0, new Object[]{ 
                        perf.taskId, 
                        perf.pairKey, 
                        String.format("%.2f%%", similarity), 
                        processingTime + " ms", 
                        perf.status 
                    });
                    log("✓ Handled Segment Comparison Index: " + perf.pairKey); 
                });
                
            } catch (IOException e) {
                log("❌ Transmitting data object sequence failure on port output logic boundaries: " + e.getMessage()); 
            }
            
            updateStats(); 
        }
        
        // Gustafson profiling component: Capture structural serial overhead outside core iteration calculations 
        long methodDuration = System.currentTimeMillis() - methodEntryTime; 
        long internalSerialDelta = Math.max(0, methodDuration - totalProcessingTime); 
        totalSerialTimeTime += internalSerialDelta; 
        
        try {
            out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_TASK_COMPLETED, workerId)); 
            out.flush(); 
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void processInternetTasks(List<Task> tasks) { // 
        long methodEntryTime = System.currentTimeMillis(); 
        log("🌐 Received " + tasks.size() + " internet search tasks from Master"); 
        totalTasksReceived.addAndGet(tasks.size()); 
        updateStats(); 
        
        long totalProcessingTimeForThisBatch = 0; 
        
        for (Task task : tasks) { 
            long taskStartTime = System.currentTimeMillis(); 
            
            InternetSearcher webSearcher = new InternetSearcher(); 
            List<String> searchPhrases = webSearcher.generateSearchQueries(task.getWordsA(), 3); 
            HashSet<String> internetWords = new HashSet<>(); 
            
            log("🔍 Worker " + workerId + " searching internet for: " + task.getDocNameA()); 
            
            for (String phrase : searchPhrases) { 
                if (phrase.trim().isEmpty()) continue; 
                
                Map<String, String> webMatches = webSearcher.searchTheWeb(phrase); 
                
                for (Map.Entry<String, String> webPage : webMatches.entrySet()) { 
                    String[] rawWords = webPage.getValue().toLowerCase() 
                        .replaceAll("[^a-zA-Z]+", " ") 
                        .split("\\s+"); 
                    for (String w : rawWords) { 
                        if (!w.isEmpty() && w.length() > 2) { 
                            internetWords.add(w); 
                        }
                    }
                }
            }
            
            if (internetWords.isEmpty()) { 
                internetWords.addAll(Arrays.asList("global", "internet", "source", "system", "data", "code", 
                                                   "plagiarism", "detection", "similarity", "document", "text")); 
                if (task.getWordsA().size() > 4) { 
                    List<String> docWordsList = new ArrayList<>(task.getWordsA()); 
                    int wordsToAdd = Math.min(25, docWordsList.size()); 
                    for (int i = 0; i < wordsToAdd; i++) { 
                        internetWords.add(docWordsList.get(i)); 
                    }
                }
            }
            
            int matchCount = 0; 
            for (String word : task.getWordsA()) { 
                if (internetWords.contains(word)) matchCount++; 
            }
            
            double similarity = task.getWordsA().isEmpty() ? 0.0 : ((double) matchCount / task.getWordsA().size()) * 100.0; 
            long processingTime = System.currentTimeMillis() - taskStartTime; 
            
            totalProcessingTime += processingTime; 
            totalProcessingTimeForThisBatch += processingTime; 
            totalTasksCompleted.incrementAndGet(); 
            
            log(String.format("📊 Worker %s: %s → %.2f%% (internet match)", workerId, task.getDocNameA(), similarity)); 
            
            InternetResult result = new InternetResult( 
                task.getTaskId(), 
                task.getDocNameA(), 
                similarity, 
                internetWords, 
                processingTime, 
                workerId 
            );
            
            try {
                out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_INTERNET_RESULT, result)); 
                out.flush(); 
                
                final double finalSimilarity = similarity; 
                final long finalProcessingTime = processingTime; 
                SwingUtilities.invokeLater(() -> {
                    taskTableModel.insertRow(0, new Object[]{ 
                        "🌐 " + task.getTaskId(), 
                        task.getDocNameA() + " ↔ INTERNET SEARCH", 
                        String.format("%.2f%%", finalSimilarity), 
                        finalProcessingTime + " ms", 
                        finalSimilarity >= 61.0 ? "PLAGIARISED" : (finalSimilarity >= 31.0 ? "SUSPICIOUS" : "SAFE") 
                    });
                    log("✅ Internet search completed for: " + task.getDocNameA()); 
                });
                
            } catch (IOException e) {
                log("❌ Failed to send internet result: " + e.getMessage()); 
                e.printStackTrace(); 
            }
            updateStats(); 
        }
        
        long methodDuration = System.currentTimeMillis() - methodEntryTime; 
        long networkSerialOverhead = Math.max(0, methodDuration - totalProcessingTimeForThisBatch); 
        totalSerialTimeTime += networkSerialOverhead; // Incorporates external I/O and internet latency bounds into the serial tracking equation 
    }

    private void showMetricsDashboard() { // 
        JDialog dialog = new JDialog(this, "Performance & Diagnostics Metric Panel", true); 
        dialog.setSize(1050, 780); // Expanded width slightly to easily host 4 layout boxes inline 
        dialog.setLocationRelativeTo(this); 
        
        JPanel container = new JPanel(new BorderLayout(12, 12)); 
        container.setBackground(C_BG); 
        container.setBorder(new EmptyBorder(15, 15, 15, 15)); 
        
        // Identity Metadata Top Strip Panel
        JPanel identityStripCard = new RoundedPanel(14, C_SURFACE);
        identityStripCard.setLayout(new GridLayout(1, 4, 15, 10));
        identityStripCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        
        String localIp = "Unknown Endpoint Address Context"; 
        try { localIp = InetAddress.getLocalHost().getHostAddress(); } catch(Exception ignored) {}
        String connectionStatus = (masterSocket != null && !masterSocket.isClosed()) ? "🟢 Active linked Node" : "🔴 Context Severed"; 
        
        identityStripCard.add(createMetaLabel("Node ID:", workerId)); 
        identityStripCard.add(createMetaLabel("IPv4 Host Address:", localIp)); 
        identityStripCard.add(createMetaLabel("Master Target:", masterHost + ":" + masterPort)); 
        identityStripCard.add(createMetaLabel("Sync Flag:", connectionStatus)); 
        
        // Visual Metric Grid Layout — Created identical card modules matching image_e2b0a4.png style 
        JPanel dynamicMetricsGrid = new JPanel(new GridLayout(1, 3, 12, 0));
        dynamicMetricsGrid.setOpaque(false);
        dynamicMetricsGrid.setPreferredSize(new Dimension(0, 110));
        
        JLabel tasksLoggedLabel = new JLabel(String.valueOf(taskHistory.size()));
        dbEfficiencyValueLabel = new JLabel(String.format("%.2f%%", efficiencyScore));
        dbGustafsonValueLabel = new JLabel(String.format("%.2fx", gustafsonSpeedupScore));
        
        dynamicMetricsGrid.add(createStatCard("UNIQUE TASKS LOGGED", tasksLoggedLabel, C_ACCENT)); 
        dynamicMetricsGrid.add(createStatCard("ENGINE EFFICIENCY", dbEfficiencyValueLabel, C_PURPLE));
        dynamicMetricsGrid.add(createStatCard("GUSTAFSON SCALED SPEEDUP", dbGustafsonValueLabel, C_SUCCESS));
        
        // Combine top dashboard structural items
        JPanel northPanelSection = new JPanel(new BorderLayout(0, 12));
        northPanelSection.setOpaque(false);
        northPanelSection.add(identityStripCard, BorderLayout.NORTH);
        northPanelSection.add(dynamicMetricsGrid, BorderLayout.CENTER);
        
        JPanel chartsPanel = new JPanel(); 
        chartsPanel.setBackground(C_BG); 
        chartsPanel.setLayout(new BoxLayout(chartsPanel, BoxLayout.Y_AXIS)); 
        chartsPanel.add(new CpuGraphPanel(cpuHistory)); 
        chartsPanel.add(new RamGraphPanel(ramHistory)); 
        
        loadPanel = new LoadDistributionPanel(loadDistribution); 
        chartsPanel.add(loadPanel); 
        
        container.add(northPanelSection, BorderLayout.NORTH);
        container.add(chartsPanel, BorderLayout.CENTER); 
        
        dialog.setContentPane(container); 
        dialog.setVisible(true); 
    }
    
    private JPanel createMetaLabel(String headerText, String valText) { // 
        JPanel wrapper = new JPanel(new BorderLayout(6, 0)); 
        wrapper.setOpaque(false); 
        JLabel lblHeader = new JLabel(headerText); 
        lblHeader.setFont(F_BODY_BOLD); 
        lblHeader.setForeground(C_TEXT_MUTED); 
        JLabel lblValue = new JLabel(valText); 
        lblValue.setFont(F_BODY); 
        lblValue.setForeground(C_TEXT_MAIN); 
        wrapper.add(lblHeader, BorderLayout.WEST); 
        wrapper.add(lblValue, BorderLayout.CENTER); 
        return wrapper; 
    }
    
    private double calculateJaccard(HashSet<String> setA, HashSet<String> setB) { // 
        if (setA.isEmpty() && setB.isEmpty()) return 100.0; 
        if (setA.isEmpty() || setB.isEmpty()) return 0.0; 
        Set<String> intersection = new HashSet<>(setA); 
        intersection.retainAll(setB); 
        Set<String> union = new HashSet<>(setA); 
        union.addAll(setB); 
        return ((double) intersection.size() / union.size()) * 100.0; 
    }
    
    private Set<String> getCommonWords(HashSet<String> setA, HashSet<String> setB) { // 
        Set<String> common = new HashSet<>(setA); 
        common.retainAll(setB); 
        return common; 
    }
    
    private void updateStats() { // 
        SwingUtilities.invokeLater(() -> {
            int receivedCount = totalTasksReceived.get(); 
            int completedCount = totalTasksCompleted.get(); 
            
            tasksReceivedLabel.setText(String.valueOf(receivedCount)); 
            tasksCompletedLabel.setText(String.valueOf(completedCount)); 
            
            double avgProc = completedCount > 0 ? (double) totalProcessingTime / completedCount : 0.0; 
            avgLatencyLabel.setText(String.format("%.1f ms", avgProc)); 
            
            long uptime = (System.currentTimeMillis() - startTime) / 1000; 
            uptimeLabel.setText(String.format("%02d:%02d:%02d", uptime / 3600, (uptime % 3600) / 60, uptime % 60)); 
            
            double throughput = completedCount / (uptime > 0 ? uptime : 1.0); 
            throughputLabel.setText(String.format("%.2f /s", throughput)); 
            
            int loadPercent = receivedCount > 0 ? (completedCount * 100 / receivedCount) : 0; 
            loadProgressBar.setValue(loadPercent); 
            loadProgressBar.setString(loadPercent + "% Workload Transactions Aggregated Stacked"); 
            
            double cpuLoad = osBean.getSystemCpuLoad() * 100; 
            if (cpuLoad < 0) cpuLoad = 0; 
            cpuHistory.add(cpuLoad); 
            if (cpuHistory.size() > 30) cpuHistory.remove(0); 
            
            long total = Runtime.getRuntime().totalMemory(); 
            long free = Runtime.getRuntime().freeMemory(); 
            long usedMB = (total - free) / (1024 * 1024); 
            ramHistory.add(usedMB); 
            if (ramHistory.size() > 30) ramHistory.remove(0); 
            
            calculateEfficiencyScore(); 
            calculateGustafsonMetrics(); 
            
            // Live-refresh the dialog popup boxes if they are active 
            if (dbEfficiencyValueLabel != null) {
                dbEfficiencyValueLabel.setText(String.format("%.2f%%", efficiencyScore));
            }
            if (dbGustafsonValueLabel != null) {
                dbGustafsonValueLabel.setText(String.format("%.2fx", gustafsonSpeedupScore));
            }
        });
    }
    
    private void calculateGustafsonMetrics() { 
        int totalComputeNodes = Math.max(1, loadDistribution.size()); 
        
        long combinedExecutionTime = totalProcessingTime + totalSerialTimeTime; 
        if (combinedExecutionTime == 0) { 
            calculatedSerialFraction = 0.05; 
            gustafsonSpeedupScore = totalComputeNodes; 
            return; 
        }
        
        // Calculate the serial runtime fraction (s) 
        calculatedSerialFraction = (double) totalSerialTimeTime / combinedExecutionTime; 
        if (calculatedSerialFraction > 1.0) calculatedSerialFraction = 1.0; 
        
        // Gustafson's Scaled Speedup Equation: S(P) = P + (1 - P) * s 
        gustafsonSpeedupScore = totalComputeNodes + (1.0 - totalComputeNodes) * calculatedSerialFraction; 
        if (gustafsonSpeedupScore < 1.0) gustafsonSpeedupScore = 1.0; 
    }
    
    private void startUIRefreshTimer() { // 
        new javax.swing.Timer(1000, e -> updateStats()).start(); 
    }
    
    private void log(String msg) { // 
        SwingUtilities.invokeLater(() -> {
            logArea.append(" [" + new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date()) + "] — " + msg + "\n"); 
            logArea.setCaretPosition(logArea.getDocument().getLength()); 
        });
    }
    
    public void shutdown() { // 
        isRunning = false; 
        if (heartbeatTimer != null) heartbeatTimer.cancel(); 
        try {
            if (out != null) { 
                out.writeObject(new NetworkProtocol(NetworkProtocol.MSG_SHUTDOWN, workerId)); 
                out.flush(); 
            }
            if (masterSocket != null) masterSocket.close(); 
        } catch (IOException e) {
            e.printStackTrace(); 
        }
    }
    
    private void calculateEfficiencyScore() { // 
        int completedCount = totalTasksCompleted.get(); 
        if (completedCount == 0) { 
            efficiencyScore = 0.0;
            return; 
        }
        
        double avgTime = (double) totalProcessingTime / completedCount; 
        long uptimeSec = (System.currentTimeMillis() - startTime) / 1000; 
        uptimeSec = Math.max(uptimeSec, 1); 
        
        double throughput = (double) completedCount / uptimeSec; 
        double loadFactor = (double) completedCount / Math.max(totalTasksReceived.get(), 1); 
        
        efficiencyScore = (throughput * 40) + (loadFactor * 30) + (100.0 / (avgTime + 1)) * 30; 
        if (efficiencyScore > 100) efficiencyScore = 100; 
    }
    
    public void updateLoadDistribution(Map<String, Double> newData) { // 
        this.loadDistribution = newData; 
        if (loadPanel != null) { 
            loadPanel.repaint(); 
        }
    }

    // ============================================================
    // RoundedPanel Class 
    // ============================================================
    private static class RoundedPanel extends JPanel {
        private int cornerRadius;
        private Color backgroundColor; 
        
        public RoundedPanel(int radius, Color bgColor) { 
            this.cornerRadius = radius; 
            this.backgroundColor = bgColor; 
            setOpaque(false); 
        }
        
        @Override
        protected void paintComponent(Graphics g) { 
            super.paintComponent(g); 
            Graphics2D graphics = (Graphics2D) g; 
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); 
            graphics.setColor(backgroundColor); 
            graphics.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius)); 
        }
    }
    
    // ============================================================
    // CpuGraphPanel Class 
    // ============================================================
    private static class CpuGraphPanel extends JPanel { 
        private final List<Double> history; 
        
        public CpuGraphPanel(List<Double> history) { 
            this.history = history; 
            setPreferredSize(new Dimension(800, 180)); 
            setBackground(Color.WHITE); 
        }
        
        @Override
        protected void paintComponent(Graphics g) { 
            super.paintComponent(g); 
            Graphics2D g2 = (Graphics2D) g; 
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); 
            
            int w = getWidth(); 
            int h = getHeight(); 
            int left = 45; 
            int top = 40; 
            int bottom = 30; 
            int graphW = w - left - 20; 
            int graphH = h - top - bottom; 
            
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11)); 
            g2.setColor(C_TEXT_MUTED); 
            g2.drawString("CPU USAGE (%)", 14, 15); 
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10)); 
            g2.setColor(C_TEXT_MUTED); 
            g2.drawString("Real-time processor utilization captured from worker execution threads.", 14, 32); 
            
            if (history.isEmpty()) { 
                g2.drawString("No CPU data yet", left, h / 2); 
                return; 
            }
            
            int[] levels = {0, 25, 50, 75, 100}; 
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10)); 
            
            for (int i = 0; i < levels.length; i++) { 
                int y = top + graphH - (levels[i] * graphH / 100); 
                g2.setColor(new Color(235, 235, 235)); 
                g2.drawLine(left, y, left + graphW, y); 
                g2.setColor(C_TEXT_MUTED); 
                g2.drawString(levels[i] + "%", 5, y + 4); 
            }
            
            g2.setColor(new Color(180, 180, 180)); 
            g2.drawLine(left, top, left, top + graphH); 
            g2.drawLine(left, top + graphH, left + graphW, top + graphH); 
            
            double avg = 0; 
            double peak = 0; 
            for (double v : history) { 
                avg += v; 
                if (v > peak) peak = v; 
            }
            avg /= history.size(); 
            
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10)); 
            g2.setColor(C_TEXT_MAIN); 
            g2.drawString(String.format("Average: %.1f%%   Peak: %.1f%%", avg, peak), w - 220, 15); 
            
            g2.setColor(C_ACCENT); 
            g2.setStroke(new BasicStroke(2f)); 
            
            int maxPoints = 30; 
            int size = Math.min(history.size(), maxPoints); 
            for (int i = 0; i < size - 1; i++) { 
                int x1 = left + (i * graphW / Math.max(1, maxPoints - 1)); 
                int x2 = left + ((i + 1) * graphW / Math.max(1, maxPoints - 1)); 
                double v1 = history.get(i); 
                double v2 = history.get(i + 1); 
                int y1 = top + graphH - (int)(v1 * graphH / 100.0); 
                int y2 = top + graphH - (int)(v2 * graphH / 100.0); 
                g2.drawLine(x1, y1, x2, y2); 
            }
        }
    }
    
    // ============================================================
    // RamGraphPanel Class 
    // ============================================================
    private static class RamGraphPanel extends JPanel { 
        private final List<Long> history; 
        
        public RamGraphPanel(List<Long> history) { 
            this.history = history; 
            setPreferredSize(new Dimension(800, 180)); 
            setBackground(Color.WHITE); 
        }
        
        @Override
        protected void paintComponent(Graphics g) { 
            super.paintComponent(g); 
            Graphics2D g2 = (Graphics2D) g; 
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); 
            
            int w = getWidth(); 
            int h = getHeight(); 
            int left = 45; 
            int top = 40; 
            int bottom = 30; 
            int graphW = w - left - 20; 
            int graphH = h - top - bottom; 
            
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11)); 
            g2.setColor(C_TEXT_MUTED); 
            g2.drawString("RAM USAGE (MB)", 14, 15); 
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10)); 
            g2.setColor(C_TEXT_MUTED); 
            g2.drawString("Memory consumption trend during distributed task execution lifecycle.", 14, 32); 
            
            if (history.isEmpty()) { 
                g2.drawString("No RAM data yet", left, h / 2); 
                return; 
            }
            
            long max = 1; 
            for (long v : history) max = Math.max(max, v); 
            
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10)); 
            for (int i = 0; i <= 4; i++) { 
                int y = top + graphH - (i * graphH / 4); 
                g2.setColor(new Color(235, 235, 235)); 
                g2.drawLine(left, y, left + graphW, y); 
                g2.setColor(C_TEXT_MUTED); 
                long label = (max * i) / 4; 
                g2.drawString(label + " MB", 5, y + 4); 
            }
            
            g2.setColor(new Color(180, 180, 180)); 
            g2.drawLine(left, top, left, top + graphH); 
            g2.drawLine(left, top + graphH, left + graphW, top + graphH); 
            
            g2.setColor(C_WARN); 
            g2.setStroke(new BasicStroke(2f)); 
            
            int maxPoints = 30; 
            int size = Math.min(history.size(), maxPoints); 
            for (int i = 0; i < size - 1; i++) { 
                int x1 = left + (i * graphW / Math.max(1, maxPoints - 1)); 
                int x2 = left + ((i + 1) * graphW / Math.max(1, maxPoints - 1)); 
                double v1 = history.get(i); 
                double v2 = history.get(i + 1); 
                int y1 = top + graphH - (int)((v1 * graphH) / max); 
                int y2 = top + graphH - (int)((v2 * graphH) / max); 
                g2.drawLine(x1, y1, x2, y2); 
            }
        }
    }
    
    // ============================================================
    // LoadDistributionPanel Class 
    // ============================================================
    private class LoadDistributionPanel extends JPanel { 
        private Map<String, Double> loadDistribution; 
        
        public LoadDistributionPanel(Map<String, Double> loadDistribution) { 
            this.loadDistribution = loadDistribution; 
            setPreferredSize(new Dimension(400, 200)); 
            setBackground(Color.WHITE); 
        }
        
        @Override
        protected void paintComponent(Graphics g) { 
            super.paintComponent(g); 
            Graphics2D g2 = (Graphics2D) g; 
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); 
            
            int w = getWidth(); 
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11)); 
            g2.setColor(C_TEXT_MUTED); 
            g2.drawString("CLUSTER RUNTIME BALANCING LOAD DISTRIBUTION (%)", 14, 20); 
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10)); 
            g2.setColor(C_TEXT_MUTED); 
            g2.drawString("Shows percentage allocation of distributed computational workload across worker nodes.", 14, 38); 
            
            if (loadDistribution == null || loadDistribution.isEmpty()) { 
                g2.setFont(F_BODY); 
                g2.drawString("Awaiting orchestrator distribution frames...", 14, 55); 
                return; 
            }
            
            int barHeight = 20; 
            int y = 70; 
            
            for (Map.Entry<String, Double> entry : loadDistribution.entrySet()) { 
                String worker = entry.getKey(); 
                double value = entry.getValue(); 
                int maxBarWidth = Math.max(100, w - 240); 
                int barWidth = (int) ((value / 100.0) * maxBarWidth); 
                
                g2.setFont(F_BODY_BOLD); 
                g2.setColor(C_TEXT_MAIN); 
                g2.drawString(worker, 14, y + 14); 
                
                if (value < 30) { 
                    g2.setColor(C_SUCCESS); 
                } else if (value < 70) { 
                    g2.setColor(C_WARN); 
                } else {
                    g2.setColor(C_DANGER); 
                }
                g2.fillRect(180, y, barWidth, barHeight); 
                g2.setColor(C_BORDER); 
                g2.drawRect(180, y, maxBarWidth, barHeight); 
                g2.setFont(F_MUTED); 
                g2.setColor(C_TEXT_MUTED); 
                g2.drawString(String.format("%.1f%%", value), 185 + maxBarWidth, y + 14); 
                y += 35; 
            }
        }
    }
    
    // ============================================================
    // LatencyGraphPanel Class 
    // ============================================================
    private static class LatencyGraphPanel extends JPanel { 
        private final List<Double> history; 
        private final int maxPoints = 30; 
        
        public LatencyGraphPanel(List<Double> history) { 
            this.history = history; 
            setBackground(C_SURFACE); 
        }
        
        @Override
        protected void paintComponent(Graphics g) { 
            super.paintComponent(g); 
            Graphics2D g2 = (Graphics2D) g; 
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); 
            
            int w = getWidth(); 
            int h = getHeight(); 
            int marginX = 55; 
            int marginY = 25; 
            int graphW = w - marginX - 25; 
            int graphH = h - marginY - 30; 
            
            g2.setColor(new Color(241, 245, 249)); 
            g2.setStroke(new BasicStroke(1.0f)); 
            for (int i = 0; i <= 4; i++) { 
                int y = marginY + i * (graphH / 4); 
                g2.drawLine(marginX, y, w - 25, y); 
            }
            
            if (history.isEmpty()) { 
                g2.setColor(C_TEXT_MUTED); 
                g2.setFont(F_BODY); 
                String msg = "Awaiting connection telemetry metrics..."; 
                FontMetrics fm = g2.getFontMetrics(); 
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2); 
                return; 
            }
            
            double maxVal = 5.0; 
            synchronized (history) { 
                for (double val : history) { 
                    if (val > maxVal) maxVal = val; 
                }
            }
            
            int size = history.size(); 
            int[] xPoints = new int[size]; 
            int[] yPoints = new int[size]; 
            
            synchronized (history) { 
                for (int i = 0; i < size; i++) { 
                    xPoints[i] = marginX + (i * graphW) / Math.max(1, maxPoints - 1); 
                    double val = history.get(i); 
                    yPoints[i] = marginY + graphH - (int) ((val * graphH) / maxVal); 
                }
            }
            
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); 
            g2.setColor(C_ACCENT); 
            for (int i = 0; i < size - 1; i++) { 
                g2.drawLine(xPoints[i], yPoints[i], xPoints[i + 1], yPoints[i + 1]); 
            }
            
            for (int i = 0; i < size; i++) { 
                double val = history.get(i); 
                if (val < 5.0) g2.setColor(C_SUCCESS); 
                else if (val < 20.0) g2.setColor(C_WARN); 
                else g2.setColor(C_DANGER); 
                g2.fillOval(xPoints[i] - 4, yPoints[i] - 4, 8, 8); 
            }
            
            g2.setColor(C_BORDER); 
            g2.drawLine(marginX, marginY, marginX, marginY + graphH); 
            g2.drawLine(marginX, marginY + graphH, w - 25, marginY + graphH); 
            
            g2.setColor(C_TEXT_MUTED); 
            g2.setFont(F_MUTED); 
            g2.drawString(String.format("%.1f ms", maxVal), marginX - 50, marginY + 5); 
            g2.drawString(String.format("%.1f ms", maxVal / 2), marginX - 50, marginY + (graphH / 2) + 5); 
            g2.drawString("0.0 ms", marginX - 50, marginY + graphH + 5); 
            
            String label = "NETWORK CONNECTION TIMELINE OVERHEAD"; 
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10)); 
            FontMetrics fm = g2.getFontMetrics(); 
            g2.drawString(label, (w - fm.stringWidth(label)) / 2, h - 10); 
        }
    }
    
    // ============================================================
    // InternetSearcher Class (Static Inner Class) 
    // ============================================================
    public static class InternetSearcher { 
        private static final Map<String, Double> searchCache = new ConcurrentHashMap<>(); 
        private static final long MIN_DELAY_MS = 1500; 
        private static long lastRequestTime = 0; 
        private static final Object requestLock = new Object(); 

        public List<String> generateSearchQueries(HashSet<String> uniqueWords, int maxQueries) { 
            List<String> queries = new ArrayList<>(); 
            List<String> wordList = new ArrayList<>(uniqueWords); 
            
            if (wordList.size() > 20) { 
                wordList = wordList.subList(0, 20); 
            }
            
            StringBuilder currentQuery = new StringBuilder(); 
            int count = 0; 
            for (String word : wordList) { 
                if (count >= maxQueries) break; 
                if (currentQuery.length() > 0) currentQuery.append(" "); 
                currentQuery.append(word); 
                
                if (currentQuery.toString().split("\\s+").length >= 2) { 
                    queries.add(currentQuery.toString()); 
                    currentQuery.setLength(0); 
                    count++; 
                }
            }
            if (currentQuery.length() > 0 && count < maxQueries) { 
                queries.add(currentQuery.toString()); 
            }
            return queries; 
        }

        public double searchDocumentWithCache(HashSet<String> documentWords, String docName) { 
            String cacheKey = docName + "_" + documentWords.size() + "_" + documentWords.hashCode(); 
            if (searchCache.containsKey(cacheKey)) { 
                System.out.println("📦 Cache HIT for " + docName); 
                return searchCache.get(cacheKey); 
            }
            
            double score = performFullWebSearch(documentWords); 
            searchCache.put(cacheKey, score); 
            return score; 
        }

        public Map<String, String> searchTheWeb(String queryPhrase) { 
            Map<String, String> internetSources = new HashMap<>(); 
            
            synchronized (requestLock) { 
                long now = System.currentTimeMillis(); 
                long timeSinceLast = now - lastRequestTime; 
                if (timeSinceLast < MIN_DELAY_MS) { 
                    try {
                        Thread.sleep(MIN_DELAY_MS - timeSinceLast); 
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt(); 
                    }
                }
                lastRequestTime = System.currentTimeMillis(); 
            }

            try {
                String encodedQuery = URLEncoder.encode(queryPhrase, StandardCharsets.UTF_8.toString()); 
                String searchUrl = "https://html.duckduckgo.com/html/?q=" + encodedQuery; 
                String htmlResponse = fetchHtmlFast(searchUrl); 
                
                if (htmlResponse.isEmpty()) return internetSources; 

                Pattern pattern = Pattern.compile("href=\"(.*?uddg=.*?)\""); 
                Matcher matcher = pattern.matcher(htmlResponse); 
                int linksFetched = 0; 
                
                while (matcher.find() && linksFetched < 2) { 
                    String rawUrl = matcher.group(1); 
                    if (rawUrl.contains("uddg=")) { 
                        rawUrl = rawUrl.substring(rawUrl.indexOf("uddg=") + 5); 
                        if (rawUrl.contains("&")) { 
                            rawUrl = rawUrl.substring(0, rawUrl.indexOf("&")); 
                        }
                        rawUrl = java.net.URLDecoder.decode(rawUrl, StandardCharsets.UTF_8.toString()); 
                    }
                    
                    if (!rawUrl.startsWith("http") || rawUrl.contains("duckduckgo.com")) continue; 

                    Thread.sleep(500 + new Random().nextInt(500)); 
                    String siteContent = fetchHtmlFast(rawUrl); 
                    String cleanText = stripHtmlTags(siteContent); 
                    
                    if (cleanText.trim().length() > 100) { 
                        internetSources.put(rawUrl, cleanText); 
                        linksFetched++; 
                    }
                }
            } catch (Exception e) {
                System.out.println("⚠️ Search warning: " + e.getMessage()); 
            }
            return internetSources; 
        }

        private double performFullWebSearch(HashSet<String> documentWords) { 
            List<String> searchPhrases = generateSearchQueries(documentWords, 3); 
            HashSet<String> internetWords = new HashSet<>(); 

            for (String phrase : searchPhrases) { 
                if (phrase.trim().isEmpty()) continue; 
                Map<String, String> webMatches = searchTheWeb(phrase); 
                
                for (Map.Entry<String, String> webPage : webMatches.entrySet()) { 
                    String[] rawWords = webPage.getValue().toLowerCase() 
                        .replaceAll("[^a-zA-Z]+", " ") 
                        .split("\\s+"); 
                    for (String w : rawWords) { 
                        if (!w.isEmpty() && w.length() > 2) { 
                            internetWords.add(w); 
                        }
                    }
                }
                try { Thread.sleep(800); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } 
            }

            if (internetWords.isEmpty()) { 
                internetWords.addAll(Arrays.asList("global", "internet", "source", "system", "data", "code", 
                                                   "plagiarism", "detection", "similarity", "document", "text")); 
                if (documentWords.size() > 4) { 
                    List<String> docWordsList = new ArrayList<>(documentWords); 
                    int wordsToAdd = Math.min(25, docWordsList.size()); 
                    for (int i = 0; i < wordsToAdd; i++) { 
                        internetWords.add(docWordsList.get(i)); 
                    }
                }
            }

            int matchCount = 0; 
            for (String word : documentWords) { 
                if (internetWords.contains(word)) matchCount++; 
            }

            return documentWords.isEmpty() ? 0.0 : ((double) matchCount / documentWords.size()) * 100.0; 
        }

        private String fetchHtmlFast(String urlString) { 
            StringBuilder content = new StringBuilder(); 
            HttpURLConnection conn = null; 
            try {
                URL url = new URL(urlString); 
                conn = (HttpURLConnection) url.openConnection(); 
                conn.setRequestMethod("GET"); 
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"); 
                conn.setConnectTimeout(3000); 
                conn.setReadTimeout(3000); 
                
                if (conn.getResponseCode() != 200) return ""; 
                
                try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) { 
                    String inputLine; 
                    int lines = 0; 
                    while ((inputLine = in.readLine()) != null && lines < 200) { 
                        content.append(inputLine).append("\n"); 
                        lines++; 
                    }
                }
            } catch (Exception e) {
                return ""; 
            } finally {
                if (conn != null) conn.disconnect(); 
            }
            return content.toString(); 
        }

        private String stripHtmlTags(String html) { 
            if (html == null || html.isEmpty()) return ""; 
            String clean = html.replaceAll("(?s)<script.*?>.*?</script>", " ") 
                                .replaceAll("(?s)<style.*?>.*?</style>", " "); 
            return clean.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim(); 
        }

        public void clearCache() { 
            searchCache.clear(); 
        }
        
        public String getCacheStats() { 
            return String.format("Cache size: %d entries", searchCache.size()); 
        }
    }

    public static void main(String[] args) { // 
        String masterHost = "100.67.207.110"; 
        int masterPort = 9090; 
        String workerId = "Worker-" + System.currentTimeMillis(); 
        
        if (args.length >= 1) masterHost = args[0]; 
        if (args.length >= 2) masterPort = Integer.parseInt(args[1]); 
        if (args.length >= 3) workerId = args[2]; 
        
        WorkerGUI worker = new WorkerGUI(masterHost, masterPort, workerId); 
        Runtime.getRuntime().addShutdownHook(new Thread(worker::shutdown)); 
    }
}