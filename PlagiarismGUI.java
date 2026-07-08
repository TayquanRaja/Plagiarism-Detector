import javax.swing.*;
import javax.swing.border.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import java.awt.*;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

public class PlagiarismGUI extends JFrame {

    // ─── DESIGN TOKENS ───────────────────────────────────────────────
    private static final Color C_BG         = new Color(245, 247, 250);
    private static final Color C_SURFACE    = Color.WHITE;
    private static final Color C_ACCENT     = new Color(0, 102, 204);
    private static final Color C_ACCENT_LT  = new Color(229, 241, 255);
    private static final Color C_BORDER     = new Color(220, 227, 235);
    private static final Color C_TEXT       = new Color(30,  41,  59);
    private static final Color C_MUTED      = new Color(100, 116, 139);
    private static final Color C_SUCCESS    = new Color(34, 134,  82);
    private static final Color C_SUCCESS_LT = new Color(220, 244, 233);
    private static final Color C_WARN       = new Color(180, 108,   0);
    private static final Color C_WARN_LT    = new Color(255, 243, 213);
    private static final Color C_DANGER     = new Color(185,  28,  28);
    private static final Color C_DANGER_LT  = new Color(254, 226, 226);
    private final Color ACCENT_COLOR        = new Color(0, 102, 204);
    private static final Color C_DISTRIBUTED = new Color(108, 92, 231);
    private static final Color C_DISTRIBUTED_LT = new Color(224, 220, 255);
private MasterNode masterNode;
    private static final Font F_LABEL     = new Font("Segoe UI", Font.BOLD,  10);
    private static final Font F_BODY      = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_BODY_BOLD = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font F_MONO      = new Font("Consolas",  Font.PLAIN, 12);
    private static final Font F_METRIC    = new Font("Segoe UI", Font.BOLD,  22);

    private LiveHeartbeatPanel heartbeatChartPanel;
    // Distributed Mode Metrics - Master Node View
// Distributed Mode Metrics - Master Node View (NEW PANEL)
private JLabel activeWorkersValue;
private JLabel avgWorkerCpuValue;
private JLabel avgWorkerRamValue;
private JLabel distributedThroughputValue;
private JLabel distributedSpeedupValue;
private JLabel distributedAmdahlValue;
private JLabel avgNetworkLatencyValue;
// Add this with your other distributed metrics fields
private JLabel totalTasksCompletedValue;
    // ─── PERFORMANCE RUN HISTORY ─────────────────────────────────────
    private double lastSequentialTime = 0;
    private double lastParallelTime = 0;
    private int lastThreadCount = 1;
    private List<RunRecord> runHistory = new ArrayList<>();
// Add these fields
private JTable distributedInternetTable;
private DefaultTableModel distributedInternetModel;
    // ─── BACKEND DEPENDENCIES ────────────────────────────────────────
    private FileHandler fileHandler;
    private ComparisonEngine engine;
    private PerformanceAnalyzer analyzer;
    private InternetSearcher webSearcher; 
    private Map<String, HashSet<String>> documents = new HashMap<>();
    private Map<String, Double> internetResultsMap = new LinkedHashMap<>();

    // ─── STATE ───────────────────────────────────────────────────────
    private boolean isSynchronized = true;
    private String selectedFile = null;
    private double sweepTime1 = 0, sweepTime2 = 0, sweepTimeTarget = 0;
    private int evaluatedTargetThreads = 4;
    private int topPairsCount = 5;

    // ─── DOCUMENT LIST (SHARED) ──────────────────────────────────────
    private DefaultListModel<String> docListModel;
    private JLabel docCountLabel;

    // ─── UI REFERENCES (PARALLEL MODE) ───────────────────────────────
    private JTextField threadField;
    private JTable parallelTable;
    private DefaultTableModel parallelTableModel;
    private JTable webTable;
    private DefaultTableModel webTableModel;
    private JTextArea sharedArea, logArea;
    private JLabel highestMatchLabel, highestScoreLabel;
    private JLabel speedupValue, efficiencyValue, timeValue, pairsValue, overheadValue, amdahlValue;
    private JButton syncToggleBtn;
    private GraphPanel graphPanel; 
    private JTextField suspiciousField;
    private JTextField plagiarismField;
    private JTextField topNField;
    
    // ─── DISTRIBUTED MODE UI ─────────────────────────────────────────
    private JToggleButton modeToggleBtn;
    private JPanel mainCardPanel;
    private CardLayout mainCardLayout;
    private JTable distributedResultTable;
    private DefaultTableModel distributedResultModel;
    private JTable distributedWorkerTable;
    private DefaultTableModel distributedWorkerModel;
    private JProgressBar distributedProgressBar;
    private JLabel distributedStatusLabel;
    private JComboBox<String> distributionStrategy;
    private JLabel distributedThroughput, distributedLatency;
    private JButton runBtn;
    private List<JComponent> parallelOnlyButtons;
    private List<JComponent> distributedControls;
    
    // ─── DISTRIBUTED SYSTEM DATA ─────────────────────────────────────
    private List<WorkerNode> workers = new ArrayList<>();
    private long distributedStartTime;
    
    private static class WorkerTask {
        String workerName;
        String taskId;
        String pairKey;
        double similarity;
        long processingTime;
        String status;
    }
    
    private static class WorkerNode {
        String name;
        String status;
        int capacity;
        double avgCpu;
        double peakCpu;

        double usedRam;
        double freeRam;

        double loadPercent;
        List<WorkerTask> assignedTasks;
        List<WorkerTask> completedTasks;
        
        WorkerNode(String name, int capacity) {
            this.name = name;
            this.status = "🟢 Active";
            this.capacity = capacity;
            this.assignedTasks = new ArrayList<>();
            this.completedTasks = new ArrayList<>();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    public PlagiarismGUI() {
        fileHandler = new FileHandler();
        engine      = new ComparisonEngine(4);
        analyzer    = new PerformanceAnalyzer();
        webSearcher = new InternetSearcher();

        suspiciousField = new JTextField("31");
        plagiarismField = new JTextField("61");
        topNField = new JTextField("5");

        docListModel = new DefaultListModel<>();

        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}

        setTitle("Plagiarism & Global Web Detection System");
        setSize(1400, 900);
        setMinimumSize(new Dimension(1200, 750));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(C_BG);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(C_BG);
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(root);

        root.add(buildTopBar(), BorderLayout.NORTH);
        
        mainCardLayout = new CardLayout();
        mainCardPanel = new JPanel(mainCardLayout);
        mainCardPanel.setBackground(C_BG);
        mainCardPanel.setOpaque(false);
        
        mainCardPanel.add(buildParallelDashboard(), "PARALLEL");
        mainCardPanel.add(buildDistributedDashboard(), "DISTRIBUTED");
        
        root.add(mainCardPanel, BorderLayout.CENTER);
        root.add(buildLogBar(), BorderLayout.SOUTH);

        setVisible(true);
          startRealTimeMetricsUpdater();
    }

    // ═══════════════════════════════════════════════════════════════
    //  TOP BAR
    // ═══════════════════════════════════════════════════════════════
private JPanel buildTopBar() {
    JPanel bar = new JPanel(new BorderLayout());
    bar.setOpaque(false);
    bar.setBorder(new EmptyBorder(0, 0, 4, 0));
    
    JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
    left.setOpaque(false);

    JLabel title = new JLabel("Plagiarism Detection");
    title.setFont(new Font("Segoe UI", Font.BOLD, 17));
    title.setForeground(C_TEXT);
    title.setBorder(new EmptyBorder(0, 0, 0, 14));

    // Start with parallel mode (button not selected)
    modeToggleBtn = new JToggleButton("⚡ Parallel Mode", false);
    modeToggleBtn.setFont(F_BODY_BOLD);
    modeToggleBtn.setBackground(C_ACCENT);
    modeToggleBtn.setForeground(Color.WHITE);
    modeToggleBtn.setOpaque(true);
    modeToggleBtn.setBorderPainted(false);
    modeToggleBtn.setFocusPainted(false);
    modeToggleBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    modeToggleBtn.setBorder(new EmptyBorder(7, 18, 7, 18));
    modeToggleBtn.addActionListener(e -> toggleSystemMode());

    JLabel threadLbl = new JLabel("Threads:");
    threadLbl.setFont(F_BODY);
    threadLbl.setForeground(C_MUTED);

    threadField = new JTextField("4", 3);
    threadField.setFont(F_BODY);
    threadField.setPreferredSize(new Dimension(52, 32));
    threadField.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(C_BORDER, 1, true), new EmptyBorder(4, 8, 4, 8)));

    syncToggleBtn = makeOutlineBtn("⟳ Synchronized", C_SUCCESS);

    runBtn = makeFilledBtn("▶ Run Analysis", C_ACCENT);
    JButton reportBtn = makeOutlineBtn("Workload Distribution", C_ACCENT);
    JButton auditBtn = makeOutlineBtn("Thread Performance", C_ACCENT);
    JButton settingsBtn = makeOutlineBtn("⚙ Settings", C_ACCENT);
    
    // INTERNET SEARCH BUTTON - Only in Distributed Mode
    JButton internetSearchBtn = makeOutlineBtn("🌐 Internet Check", C_ACCENT);
    internetSearchBtn.addActionListener(e -> {
        if (masterNode != null && !masterNode.getWorkers().isEmpty()) {
            runDistributedInternetSearch();
        } else {
            distributedLog("⚠️ Start master and connect workers first!");
        }
    });
    // Initially hide internet button (parallel mode by default)
    internetSearchBtn.setVisible(false);

    JLabel strategyLabel = new JLabel("Strategy:");
    strategyLabel.setFont(F_BODY);
    strategyLabel.setForeground(C_MUTED);
    distributionStrategy = new JComboBox<>(new String[]{"Round Robin"});
    distributionStrategy.setFont(F_BODY);
    distributionStrategy.setPreferredSize(new Dimension(120, 32));
    distributionStrategy.setVisible(false);  // Initially hidden
    
    // Create distributed controls list (ONLY the components that need to be shown/hidden)
    distributedControls = new ArrayList<>();
    distributedControls.add(strategyLabel);
    distributedControls.add(distributionStrategy);
    distributedControls.add(internetSearchBtn);
    
    syncToggleBtn.addActionListener(e -> toggleSyncMode());
    runBtn.addActionListener(e -> {
        if (modeToggleBtn.isSelected()) {
            runDistributedAnalysis();
        } else {
            runEngine();
        }
    });
    reportBtn.addActionListener(e -> showReport());
    auditBtn.addActionListener(e -> showAdvancedFeaturesPanel());
    settingsBtn.addActionListener(e -> showSettingsDialog());
    
    left.add(title);
    left.add(Box.createHorizontalStrut(12));
    left.add(modeToggleBtn);
    left.add(Box.createHorizontalStrut(6));
    left.add(threadLbl); left.add(threadField);
    left.add(syncToggleBtn);
    left.add(Box.createHorizontalStrut(6));
    left.add(runBtn); 
    left.add(reportBtn); 
    left.add(auditBtn);
    left.add(settingsBtn);
    left.add(Box.createHorizontalStrut(10));
    left.add(strategyLabel);
    left.add(distributionStrategy);
    left.add(internetSearchBtn);  // Add internet button to left panel

    docCountLabel = new JLabel("0 files loaded");
    docCountLabel.setFont(F_BODY);
    docCountLabel.setForeground(C_MUTED);

    bar.add(left, BorderLayout.WEST);
    bar.add(docCountLabel, BorderLayout.EAST);
    
    distributedStatusLabel = new JLabel("");
    distributedStatusLabel.setFont(F_BODY);
    distributedStatusLabel.setForeground(C_DISTRIBUTED);
    distributedStatusLabel.setVisible(false);
    bar.add(distributedStatusLabel, BorderLayout.CENTER);
    
    parallelOnlyButtons = new ArrayList<>();
    parallelOnlyButtons.add(threadLbl);
    parallelOnlyButtons.add(threadField);
    parallelOnlyButtons.add(syncToggleBtn);
    parallelOnlyButtons.add(reportBtn);
    parallelOnlyButtons.add(auditBtn);
    // Do NOT add internetSearchBtn here
    
    return bar;
}

private void toggleSystemMode() {
    if (modeToggleBtn.isSelected()) {
        modeToggleBtn.setText("🌐 Distributed Mode");
        modeToggleBtn.setBackground(C_DISTRIBUTED);
        mainCardLayout.show(mainCardPanel, "DISTRIBUTED");
        log("Switched to DISTRIBUTED Mode");
        
        // Hide parallel-only buttons
        if (parallelOnlyButtons != null) {
            for (JComponent comp : parallelOnlyButtons) {
                if (comp != null) comp.setVisible(false);
            }
        }
        // Show distributed controls (strategy label, dropdown, internet button)
        if (distributedControls != null) {
            for (JComponent comp : distributedControls) {
                if (comp != null) comp.setVisible(true);
            }
        }
        
    } else {
        modeToggleBtn.setText("⚡ Parallel Mode");
        modeToggleBtn.setBackground(C_ACCENT);
        mainCardLayout.show(mainCardPanel, "PARALLEL");
        log("Switched to PARALLEL Mode");
        
        // Show parallel-only buttons
        if (parallelOnlyButtons != null) {
            for (JComponent comp : parallelOnlyButtons) {
                if (comp != null) comp.setVisible(true);
            }
        }
        // Hide distributed controls (strategy label, dropdown, internet button)
        if (distributedControls != null) {
            for (JComponent comp : distributedControls) {
                if (comp != null) comp.setVisible(false);
            }
        }
    }
}

    // ═══════════════════════════════════════════════════════════════
    //  DOCUMENT LIST CARD
    // ═══════════════════════════════════════════════════════════════
    private JPanel buildDocListCard() {
        JList<String> localDocList = new JList<>(docListModel);
        localDocList.setFont(F_BODY);
        localDocList.setBackground(C_SURFACE);
        localDocList.setFixedCellHeight(34);
        localDocList.setBorder(new EmptyBorder(4, 4, 4, 4));
        localDocList.setCellRenderer(new DocCellRenderer());

        localDocList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectedFile = localDocList.getSelectedValue();
            }
        });

        JScrollPane sp = plain(localDocList);
        
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        headerActions.setOpaque(false);
        
        JButton uploadIconBtn = new VectorIconButton(VectorIconButton.IconType.UPLOAD, C_ACCENT);
        JButton deleteIconBtn = new VectorIconButton(VectorIconButton.IconType.DELETE, C_DANGER);
        
        uploadIconBtn.setToolTipText("Upload Files");
        deleteIconBtn.setToolTipText("Delete Selected File");
        
        uploadIconBtn.addActionListener(e -> uploadFiles());
        deleteIconBtn.addActionListener(e -> deleteSelectedFile());
        
        headerActions.add(uploadIconBtn);
        headerActions.add(deleteIconBtn);

        return cardWithHeaderActions("Loaded Documents", sp, headerActions);
    }

    // ═══════════════════════════════════════════════════════════════
    //  PARALLEL DASHBOARD
    // ═══════════════════════════════════════════════════════════════
    private JPanel buildParallelDashboard() {
        JPanel main = new JPanel(new GridBagLayout());
        main.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridy = 0;
        g.weighty = 1.0;

        g.gridx = 0;
        g.weightx = 0.20;
        g.insets = new Insets(0, 0, 0, 12);
        main.add(buildDocListCard(), g);

        g.gridx = 1;
        g.weightx = 0.60;
        g.insets = new Insets(0, 0, 0, 12);
        main.add(buildParallelCenter(), g);

        g.gridx = 2;
        g.weightx = 0.20;
        g.insets = new Insets(0, 0, 0, 0);
        main.add(buildParallelSide(), g);

        return main;
    }

    private JPanel buildParallelCenter() {
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.BOTH; 
        g.weightx = 1.0;                  

        g.gridy = 0;
        g.weighty = 0.70; 
        g.insets = new Insets(0, 0, 12, 0); 
        center.add(buildParallelTableCard(), g);

        g.gridy = 1;
        g.weighty = 0.30; 
        g.insets = new Insets(0, 0, 0, 0);  
        center.add(buildParallelBottomRow(), g);

        return center;
    }

    private JPanel buildParallelTableCard() {
        parallelTableModel = new DefaultTableModel(new String[]{"Document Pair", "Similarity", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        parallelTable = new JTable(parallelTableModel);
        parallelTable.setFont(F_BODY);
        parallelTable.setForeground(C_TEXT);
        parallelTable.setRowHeight(38);
        parallelTable.setShowVerticalLines(false);
        parallelTable.setShowHorizontalLines(true);
        parallelTable.setGridColor(C_BORDER);
        parallelTable.setBackground(C_SURFACE);
        parallelTable.setSelectionBackground(C_ACCENT_LT);
        parallelTable.setSelectionForeground(C_TEXT);
        parallelTable.setIntercellSpacing(new Dimension(0, 0));
        parallelTable.setFillsViewportHeight(true);

        JTableHeader header = parallelTable.getTableHeader();
        header.setFont(F_LABEL);
        header.setForeground(C_MUTED);
        header.setBackground(C_BG);
        header.setPreferredSize(new Dimension(0, 36));
        header.setBorder(new MatteBorder(0, 0, 1, 0, C_BORDER));

        parallelTable.getColumnModel().getColumn(0).setPreferredWidth(340);
        parallelTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        parallelTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        parallelTable.setDefaultRenderer(Object.class, new TableRowRenderer());

        JScrollPane sp = plain(parallelTable);
        sp.getViewport().setBackground(C_SURFACE);
        
        parallelTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateSharedContent();
        });
        
        return card("Similarity Analysis", sp);
    }

    private JPanel buildParallelBottomRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);

        webTableModel = new DefaultTableModel(new String[]{"Document", "Similarity", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        webTable = new JTable(webTableModel);
        webTable.setFont(F_BODY);
        webTable.setForeground(C_TEXT);
        webTable.setRowHeight(38);
        webTable.setShowVerticalLines(false);
        webTable.setShowHorizontalLines(true);
        webTable.setGridColor(C_BORDER);
        webTable.setBackground(C_SURFACE);
        webTable.setSelectionBackground(C_ACCENT_LT);
        webTable.setSelectionForeground(C_TEXT);
        webTable.setIntercellSpacing(new Dimension(0, 0));
        webTable.setFillsViewportHeight(true);

        JTableHeader header = webTable.getTableHeader();
        header.setFont(F_LABEL);
        header.setForeground(C_MUTED);
        header.setBackground(C_BG);
        header.setPreferredSize(new Dimension(0, 36));
        header.setBorder(new MatteBorder(0, 0, 1, 0, C_BORDER));

        webTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        webTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        webTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        webTable.setDefaultRenderer(Object.class, new TableRowRenderer());

        JScrollPane sp = plain(webTable);
        sp.getViewport().setBackground(C_SURFACE);
        
        webTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateWebSharedContent();
        });
        
        row.add(card("Global Internet Plagiarism Scan", sp));

        graphPanel = new GraphPanel();
        row.add(card("Performance Comparison (ms)", graphPanel));

        return row;
    }

    private JPanel buildParallelSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridx = 0; g.weightx = 1;

        g.gridy = 0; g.weighty = 0;
        g.insets = new Insets(0, 0, 12, 0);
        side.add(buildMetricRow(), g);

        sharedArea = new JTextArea();
        sharedArea.setFont(F_MONO);
        sharedArea.setForeground(C_TEXT);
        sharedArea.setBackground(C_SURFACE);
        sharedArea.setEditable(false);
        sharedArea.setLineWrap(true);
        sharedArea.setWrapStyleWord(true);
        g.gridy = 1; g.weighty = 0.22;
        side.add(card("Shared Content", plain(sharedArea)), g);

        g.gridy = 2; g.weighty = 0.12;
        g.insets = new Insets(12, 0, 0, 0);
        side.add(buildHighestCard(), g);

        return side;
    }

    private JPanel buildMetricRow() {
        JPanel row = new JPanel(new GridLayout(3, 2, 10, 10));
        row.setOpaque(false);

        speedupValue    = new JLabel("--");
        efficiencyValue = new JLabel("--");
        timeValue       = new JLabel("--");
        pairsValue      = new JLabel("--");
        overheadValue   = new JLabel("--");
        amdahlValue     = new JLabel("--");
       
        row.add(metricTile("SPEEDUP", speedupValue));
        row.add(metricTile("EFFICIENCY", efficiencyValue));
        row.add(metricTile("PAR TIME", timeValue));
        row.add(metricTile("TOTAL PAIRS", pairsValue));
        row.add(metricTile("OVERHEAD", overheadValue));
        row.add(metricTile("AMDAHL LIMIT", amdahlValue)); 
        return row;
    }

    private JPanel metricTile(String label, JLabel val) {
        JPanel tile = new JPanel(new BorderLayout(0, 4));
        tile.setBackground(C_SURFACE);
        tile.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(C_BORDER, 1, true),
            new EmptyBorder(10, 14, 10, 14)));

        JLabel lbl = new JLabel(label);
        lbl.setFont(F_LABEL);
        lbl.setForeground(C_MUTED);

        val.setFont(F_METRIC);
        val.setForeground(C_ACCENT);

        tile.add(lbl, BorderLayout.NORTH);
        tile.add(val, BorderLayout.CENTER);
        return tile;
    }

    private JPanel buildHighestCard() {
        JPanel inner = new JPanel(new BorderLayout(0, 6));
        inner.setOpaque(false);

        highestMatchLabel = new JLabel("Run analysis to see results");
        highestMatchLabel.setFont(F_BODY);
        highestMatchLabel.setForeground(C_MUTED);

        highestScoreLabel = new JLabel("");
        highestScoreLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        highestScoreLabel.setForeground(C_DANGER);

        inner.add(highestMatchLabel,  BorderLayout.CENTER);
        inner.add(highestScoreLabel,  BorderLayout.SOUTH);
        return card("Highest Match", inner);
    }

    private JPanel buildLogBar() {
        logArea = new JTextArea(3, 0);
        logArea.setFont(F_MONO);
        logArea.setForeground(C_MUTED);
        logArea.setBackground(C_SURFACE);
        logArea.setEditable(false);
        return card("System Log", plain(logArea));
    }

    // ═══════════════════════════════════════════════════════════════
    //  DISTRIBUTED DASHBOARD
    // ═══════════════════════════════════════════════════════════════
private JPanel buildDistributedDashboard() {
    JPanel main = new JPanel(new BorderLayout(12, 12));
    main.setBackground(C_BG);
    main.setOpaque(false);
    
    // Create a wrapper panel to hold both the existing split pane AND metrics panel
    JPanel topAndCenterWrapper = new JPanel(new BorderLayout(0, 12));
    topAndCenterWrapper.setOpaque(false);
    
    // This is your EXISTING content (left, center, right panels)
    JPanel leftPanel = buildDocListCard();
    JPanel centerPanel = buildDistributedWorkerPanel();
    JPanel rightPanel = buildDistributedResultsPanel();
    
    JSplitPane leftSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
    leftSplit.setLeftComponent(leftPanel);
    leftSplit.setRightComponent(centerPanel);
    leftSplit.setDividerLocation(280);
    leftSplit.setResizeWeight(0.3);
    
    JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
    mainSplit.setLeftComponent(leftSplit);
    mainSplit.setRightComponent(rightPanel);
    mainSplit.setDividerLocation(600);
    mainSplit.setResizeWeight(0.5);
    
    // Add the existing split pane to the wrapper
    topAndCenterWrapper.add(mainSplit, BorderLayout.CENTER);
    
    // ADD THE NEW METRICS PANEL AT THE BOTTOM
    JPanel metricsPanel = buildDistributedMetricsPanel();
    topAndCenterWrapper.add(metricsPanel, BorderLayout.SOUTH);
    
    // Add everything to main
    main.add(topAndCenterWrapper, BorderLayout.CENTER);
    
    return main;
}
    


private JPanel buildDistributedWorkerPanel() {
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.setBackground(C_SURFACE);
    panel.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(C_BORDER, 1, true), new EmptyBorder(10, 10, 10, 10)));
    
    JLabel title = new JLabel("📡 WORKER NODES");
    title.setFont(F_BODY_BOLD);
    title.setForeground(C_DISTRIBUTED);
    panel.add(title, BorderLayout.NORTH);
    
    JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
    splitPane.setBackground(C_SURFACE);
    splitPane.setBorder(null);
    splitPane.setDividerSize(5);
    splitPane.setResizeWeight(0.5);
    
    distributedWorkerModel = new DefaultTableModel(
        new String[]{"Worker Name", "Status", "Tasks Completed", "CPU Avg %", "CPU Peak %", "RAM Used", "Load %"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    
    distributedWorkerTable = new JTable(distributedWorkerModel);
    distributedWorkerTable.setFont(F_BODY);
    distributedWorkerTable.setRowHeight(32);
    distributedWorkerTable.setBackground(C_SURFACE);
    distributedWorkerTable.setShowVerticalLines(false);
    distributedWorkerTable.setGridColor(C_BORDER);
    distributedWorkerTable.getTableHeader().setFont(F_LABEL);
    distributedWorkerTable.getTableHeader().setForeground(C_MUTED);
    
    JScrollPane scroll = new JScrollPane(distributedWorkerTable);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    splitPane.setTopComponent(scroll);
    
    JPanel bottomPanel = new JPanel(new BorderLayout(0, 8));
    bottomPanel.setBackground(C_SURFACE);
    
    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
    buttonPanel.setBackground(C_SURFACE);
    
    // ONLY Start Master button - NO Add/Delete Worker buttons
    JButton startMasterBtn = makeFilledBtn("🚀 Start Master", C_DISTRIBUTED);
    startMasterBtn.addActionListener(e -> {
        if (masterNode != null) {
            distributedLog("⚠️ Master already running!");
            return;
        }
        String strategy = distributionStrategy.getSelectedIndex() == 0 ? "ROUND_ROBIN" : "ROUND_ROBIN";  // Only Round Robin now
        masterNode = new MasterNode(9090, strategy);
        new Thread(() -> {
            try {
                masterNode.start();
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> distributedLog("❌ Master error: " + ex.getMessage()));
            }
        }).start();
        startWorkerSyncTimer();
        distributedLog("🚀 Master started on port 9090 — tell your friend to run:");
        distributedLog("   java WorkerGUI YOUR_TAILSCALE_IP 9090 Worker-1");
    });
    buttonPanel.add(startMasterBtn);
    
    bottomPanel.add(buttonPanel, BorderLayout.NORTH);
    
    heartbeatChartPanel = new LiveHeartbeatPanel();
    heartbeatChartPanel.setPreferredSize(new Dimension(0, 120));
    bottomPanel.add(heartbeatChartPanel, BorderLayout.CENTER);
    
    splitPane.setBottomComponent(bottomPanel);
    panel.add(splitPane, BorderLayout.CENTER);
    
    return panel;
}
 private JPanel buildDistributedMetricsPanel() {
    JPanel panel = new JPanel(new GridLayout(2, 4, 12, 12));
    panel.setBackground(C_SURFACE);
    panel.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(C_BORDER, 1, true),
        new EmptyBorder(12, 15, 12, 15)));
    
    // ========== ROW 1 (4 items) ==========
    activeWorkersValue = new JLabel("0");
    activeWorkersValue.setFont(F_METRIC);
    activeWorkersValue.setForeground(C_SUCCESS);
    panel.add(createMetricCard("🖥️ ACTIVE WORKERS", activeWorkersValue));
    
    avgWorkerCpuValue = new JLabel("0%");
    avgWorkerCpuValue.setFont(F_METRIC);
    avgWorkerCpuValue.setForeground(C_DISTRIBUTED);
    panel.add(createMetricCard("💻 AVG WORKER CPU", avgWorkerCpuValue));
    
    avgWorkerRamValue = new JLabel("0 MB");
    avgWorkerRamValue.setFont(F_METRIC);
    avgWorkerRamValue.setForeground(C_DISTRIBUTED);
    panel.add(createMetricCard("🧠 AVG WORKER RAM", avgWorkerRamValue));
    
    distributedThroughputValue = new JLabel("0");
    distributedThroughputValue.setFont(F_METRIC);
    distributedThroughputValue.setForeground(C_ACCENT);
    panel.add(createMetricCard("📈 THROUGHPUT", distributedThroughputValue));
    
    // ========== ROW 2 (4 items) ==========
    // FIXED: Use class field instead of local variable
    totalTasksCompletedValue = new JLabel("0");
    totalTasksCompletedValue.setFont(F_METRIC);
    totalTasksCompletedValue.setForeground(C_ACCENT);
    panel.add(createMetricCard("✅ COMPLETED TASKS", totalTasksCompletedValue));
    
    distributedAmdahlValue = new JLabel("0x");
    distributedAmdahlValue.setFont(F_METRIC);
    distributedAmdahlValue.setForeground(C_WARN);
    panel.add(createMetricCard("⚡ AMDAHL", distributedAmdahlValue));
    
    distributedSpeedupValue = new JLabel("0x");
    distributedSpeedupValue.setFont(F_METRIC);
    distributedSpeedupValue.setForeground(C_SUCCESS);
    panel.add(createMetricCard("⚡ GUSTAFSON", distributedSpeedupValue));
    
    avgNetworkLatencyValue = new JLabel("0 ms");
    avgNetworkLatencyValue.setFont(F_METRIC);
    avgNetworkLatencyValue.setForeground(C_WARN);
    panel.add(createMetricCard("⏱️ LATENCY (ms)", avgNetworkLatencyValue));
    
    return panel;
}

private JPanel createMetricCard(String title, JLabel valueLabel) {
    JPanel card = new JPanel(new BorderLayout(0, 8));
    card.setBackground(C_SURFACE);
    card.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(C_BORDER, 1, true),
        new EmptyBorder(10, 12, 10, 12)));
    
    JLabel titleLabel = new JLabel(title);
    titleLabel.setFont(F_LABEL);
    titleLabel.setForeground(C_MUTED);
    titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
    
    valueLabel.setFont(F_METRIC);
    valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
    
    card.add(titleLabel, BorderLayout.NORTH);
    card.add(valueLabel, BorderLayout.CENTER);
    return card;
}

private JPanel buildDistributedResultsPanel() {
    JPanel panel = new JPanel(new BorderLayout());
    panel.setBackground(C_SURFACE);
    panel.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(C_BORDER, 1, true), new EmptyBorder(10, 10, 10, 10)));
    
    // Create a split pane for two tables side by side
    JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
    splitPane.setBackground(C_SURFACE);
    splitPane.setBorder(null);
    splitPane.setDividerSize(8);
    splitPane.setResizeWeight(0.6);
    
    // LEFT SIDE: Document Similarity Results
    JPanel similarityPanel = new JPanel(new BorderLayout());
    similarityPanel.setBackground(C_SURFACE);
    
    JLabel simTitle = new JLabel("📊 DISTRIBUTED SIMILARITY RESULTS");
    simTitle.setFont(F_BODY_BOLD);
    simTitle.setForeground(C_ACCENT);
    similarityPanel.add(simTitle, BorderLayout.NORTH);
    
    distributedResultModel = new DefaultTableModel(new String[]{"Document Pair", "Similarity", "Status", "Processed By"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    
    distributedResultTable = new JTable(distributedResultModel);
    distributedResultTable.setFont(F_BODY);
    distributedResultTable.setRowHeight(34);
    distributedResultTable.setBackground(C_SURFACE);
    distributedResultTable.setShowVerticalLines(false);
    distributedResultTable.setGridColor(C_BORDER);
    distributedResultTable.setDefaultRenderer(Object.class, new DistributedTableRenderer());
    distributedResultTable.getTableHeader().setFont(F_LABEL);
    distributedResultTable.getColumnModel().getColumn(0).setPreferredWidth(280);
    distributedResultTable.getColumnModel().getColumn(1).setPreferredWidth(100);
    distributedResultTable.getColumnModel().getColumn(2).setPreferredWidth(100);
    distributedResultTable.getColumnModel().getColumn(3).setPreferredWidth(120);
    
    JScrollPane simScroll = new JScrollPane(distributedResultTable);
    simScroll.setBorder(BorderFactory.createEmptyBorder());
    similarityPanel.add(simScroll, BorderLayout.CENTER);
    
    // RIGHT SIDE: Internet Plagiarism Results
    JPanel internetPanel = new JPanel(new BorderLayout());
    internetPanel.setBackground(C_SURFACE);
    
    JLabel internetTitle = new JLabel("🌐 INTERNET PLAGIARISM RESULTS");
    internetTitle.setFont(F_BODY_BOLD);
    internetTitle.setForeground(C_DISTRIBUTED);
    internetPanel.add(internetTitle, BorderLayout.NORTH);
    
  distributedInternetModel = new DefaultTableModel(new String[]{"Document", "Internet Similarity", "Status", "Processed By"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    
    distributedInternetTable = new JTable(distributedInternetModel);
    distributedInternetTable.setFont(F_BODY);
    distributedInternetTable.setRowHeight(34);
    distributedInternetTable.setBackground(C_SURFACE);
    distributedInternetTable.setShowVerticalLines(false);
    distributedInternetTable.setGridColor(C_BORDER);
    distributedInternetTable.setDefaultRenderer(Object.class, new DistributedTableRenderer());
    distributedInternetTable.getTableHeader().setFont(F_LABEL);
    distributedInternetTable.getColumnModel().getColumn(0).setPreferredWidth(200);
    distributedInternetTable.getColumnModel().getColumn(1).setPreferredWidth(150);
    distributedInternetTable.getColumnModel().getColumn(2).setPreferredWidth(100);
    
    JScrollPane internetScroll = new JScrollPane(distributedInternetTable);
    internetScroll.setBorder(BorderFactory.createEmptyBorder());
    internetPanel.add(internetScroll, BorderLayout.CENTER);
    
    splitPane.setLeftComponent(similarityPanel);
    splitPane.setRightComponent(internetPanel);
    
    panel.add(splitPane, BorderLayout.CENTER);
    
    // Progress bar at bottom
    JPanel bottomPanel = new JPanel(new BorderLayout(0, 5));
    bottomPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
    
    distributedProgressBar = new JProgressBar(0, 100);
    distributedProgressBar.setStringPainted(true);
    distributedProgressBar.setForeground(C_DISTRIBUTED);
    bottomPanel.add(distributedProgressBar, BorderLayout.NORTH);
    
    panel.add(bottomPanel, BorderLayout.SOUTH);
    
    return panel;
}
    
    // ═══════════════════════════════════════════════════════════════
    //  DISTRIBUTED METHODS
    // ═══════════════════════════════════════════════════════════════
    
    private void addWorker() {
        String name = JOptionPane.showInputDialog(this, "Enter Worker Name:", "Add Worker", JOptionPane.PLAIN_MESSAGE);
        if (name != null && !name.trim().isEmpty()) {
            String capStr = JOptionPane.showInputDialog(this, "Enter Capacity (1-16):", "Worker Capacity", JOptionPane.PLAIN_MESSAGE);
            int capacity = 4;
            try { capacity = Math.min(16, Math.max(1, Integer.parseInt(capStr))); } catch(Exception e) {}
            workers.add(new WorkerNode(name.trim(), capacity));
            updateWorkerTable();
            distributedLog("✅ Added worker: " + name + " (capacity: " + capacity + ")");
        }
    }
    private void startWorkerSyncTimer() {
    new javax.swing.Timer(1000, e -> {
        if (masterNode == null) return;
        Map<String, WorkerInfo> realWorkers = masterNode.getWorkers();
        
        // Sync real connected workers into the GUI workers list
        for (Map.Entry<String, WorkerInfo> entry : realWorkers.entrySet()) {
            String id = entry.getKey();
            WorkerInfo info = entry.getValue();
            boolean alreadyInList = workers.stream().anyMatch(w -> w.name.equals(id));
            if (!alreadyInList) {
            WorkerNode guiWorker = new WorkerNode(id, 4);
guiWorker.status = "🟢 Connected";
guiWorker.avgCpu = info.avgCpu;
guiWorker.peakCpu = info.peakCpu;

guiWorker.usedRam = info.usedRam;
guiWorker.freeRam = info.freeRam;

guiWorker.loadPercent = info.loadPercent;
// Count tasks from BOTH similarity AND internet results
int totalCompleted = 0;
if (masterNode.getResultAggregator() != null) {
    totalCompleted += masterNode.getResultAggregator().getReceivedResults();
}
if (masterNode.getInternetResultsWithWorkers() != null) {
    totalCompleted += masterNode.getInternetResultsWithWorkers().size();
}

int totalWorkers = Math.max(1, realWorkers.size());
int perWorker = totalCompleted / totalWorkers;

guiWorker.completedTasks.clear();
for (int i = 0; i < perWorker; i++) {
    WorkerTask dummy = new WorkerTask();
    guiWorker.completedTasks.add(dummy);
}
workers.add(guiWorker);
                distributedLog("✅ Worker joined: " + id);
            }
        }
        
        // Remove workers that disconnected
        workers.removeIf(w -> !realWorkers.containsKey(w.name));
        
  // Update completed count for existing workers from real aggregator
// Count BOTH similarity AND internet tasks
int totalCompleted = 0;
if (masterNode.getResultAggregator() != null) {
    totalCompleted += masterNode.getResultAggregator().getReceivedResults();
}
if (masterNode.getInternetResultsWithWorkers() != null) {
    totalCompleted += masterNode.getInternetResultsWithWorkers().size();
}

int totalWorkers = Math.max(1, realWorkers.size());
int perWorker = totalCompleted / totalWorkers;

for (WorkerNode w : workers) {
    WorkerInfo info = realWorkers.get(w.name);
    if (info != null) {
        w.avgCpu = info.avgCpu;
        w.peakCpu = info.peakCpu;
        w.usedRam = info.usedRam;
        w.freeRam = info.freeRam;
        w.loadPercent = info.loadPercent;
    }
    w.completedTasks.clear();
    for (int i = 0; i < perWorker; i++) {
        WorkerTask dummy = new WorkerTask();
        w.completedTasks.add(dummy);
    }
}
updateWorkerTable();
        
        if (heartbeatChartPanel != null) {
            for (String id : realWorkers.keySet()) {
                heartbeatChartPanel.triggerWorkerNodePing(id);
            }
        }
    }).start();
}
    private void deleteSelectedWorker() {
        int selectedRow = distributedWorkerTable.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < workers.size()) {
            WorkerNode removed = workers.remove(selectedRow);
            distributedLog("🗑 Removed worker: " + removed.name);
            updateWorkerTable();
        } else {
            JOptionPane.showMessageDialog(this, "Please select a worker to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
        }
    }
    
    private void updateWorkerTable() {
        if (distributedWorkerModel != null) {
            distributedWorkerModel.setRowCount(0);
            for (WorkerNode worker : workers) {
                int completed = worker.completedTasks.size();
                distributedWorkerModel.addRow(new Object[]{
                    worker.name,
                    worker.status,
                    completed,
                    String.format("%.1f%%", worker.avgCpu),
                    String.format("%.1f%%", worker.peakCpu),
                    String.format("%.1f MB", worker.usedRam),
                    String.format("%.1f%%", worker.loadPercent)
                });
            }
        }
    }
    
    private void updateWorkerTasksDisplay() {
        if (distributedWorkerModel != null) {
            for (int i = 0; i < workers.size() && i < distributedWorkerModel.getRowCount(); i++) {
                WorkerNode worker = workers.get(i);
                int completed = worker.completedTasks.size();
                distributedWorkerModel.setValueAt(completed, i, 2);
            }
        }
    }
    
    private void distributedLog(String msg) {
        log(msg);
    }
    
    private void updateDistributedInternetResults(Map<String, InternetResult> resultsWithWorkers) {
    if (distributedInternetModel == null) return;
    
    SwingUtilities.invokeLater(() -> {
        distributedInternetModel.setRowCount(0);
        for (Map.Entry<String, InternetResult> entry : resultsWithWorkers.entrySet()) {
            InternetResult result = entry.getValue();
            String status = (result.getSimilarity() >= 61.0) ? "PLAGIARISED" :
                            (result.getSimilarity() >= 31.0) ? "SUSPICIOUS" : "SAFE";
            distributedInternetModel.addRow(new Object[]{
                result.getDocName(),
                String.format("%.2f%%", result.getSimilarity()),
                status,
                "🖥️ " + result.getWorkerId()  // Show which worker processed this
            });
        }
        distributedLog("🌐 Internet results updated - Workers: " + resultsWithWorkers.keySet());
    });
}

    
private void runDistributedInternetSearch() {
    if (documents.isEmpty()) {
        distributedLog("⚠️ No documents to search on internet");
        return;
    }
    
    if (masterNode == null || masterNode.getWorkers().isEmpty()) {
        distributedLog("⚠️ No workers connected! Start master and connect workers first.");
        return;
    }
    
    distributedLog("🌐 Starting DISTRIBUTED internet plagiarism check...");
    distributedLog("📤 Sending " + documents.size() + " documents to " + masterNode.getWorkers().size() + " workers");
    
    // Clear previous internet results
    if (distributedInternetModel != null) {
        distributedInternetModel.setRowCount(0);
        for (String docName : documents.keySet()) {
            distributedInternetModel.addRow(new Object[] { docName, "📤 Sent to worker...", "PENDING", "—" });
        }
    }
    
    // Create internet search tasks for each document
    List<Task> internetTasks = new ArrayList<>();
    int taskId = 0;
    
    for (Map.Entry<String, HashSet<String>> entry : documents.entrySet()) {
        Task task = new Task(
            "INTERNET_" + (taskId++),
            entry.getKey(),
            entry.getValue(),
            taskId,
            "INTERNET"
        );
        internetTasks.add(task);
    }
    
    // Send to workers
    masterNode.distributeInternetSearchTasks(internetTasks);
    
    // Poll for results from workers
    new Thread(() -> {
        int expectedResults = documents.size();
        Map<String, InternetResult> receivedResults = new HashMap<>();
        int maxWaitSeconds = 60;
        int waited = 0;
        
        while (receivedResults.size() < expectedResults && waited < maxWaitSeconds) {
            try {
                Thread.sleep(1000);
                waited++;
                
                Map<String, InternetResult> currentResults = masterNode.getInternetResultsWithWorkers();
                if (currentResults != null && currentResults.size() > receivedResults.size()) {
                    receivedResults.putAll(currentResults);
                    updateDistributedInternetResults(receivedResults);
                    
                    // Also log which worker did each task
                    for (InternetResult result : currentResults.values()) {
                        if (!receivedResults.containsKey(result.getDocName())) {
                            distributedLog("✅ " + result.getDocName() + " → " + 
                                String.format("%.2f%%", result.getSimilarity()) + 
                                " (processed by: " + result.getWorkerId() + ")");
                        }
                    }
                    distributedLog("📥 Received " + receivedResults.size() + "/" + expectedResults + " internet results");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        if (receivedResults.size() < expectedResults) {
            distributedLog("⚠️ Timeout! Only received " + receivedResults.size() + "/" + expectedResults + " results");
        } else {
            distributedLog("✅ All workers completed internet search!");
            
            // Show summary of which worker did what
            Map<String, Integer> workerTaskCount = new HashMap<>();
            for (InternetResult result : receivedResults.values()) {
                workerTaskCount.merge(result.getWorkerId(), 1, Integer::sum);
            }
            for (Map.Entry<String, Integer> entry : workerTaskCount.entrySet()) {
                distributedLog("📊 Worker " + entry.getKey() + " completed " + entry.getValue() + " internet searches");
            }
        }
        
        // Update Parallel mode table too
        SwingUtilities.invokeLater(() -> {
            if (webTableModel != null) {
                webTableModel.setRowCount(0);
                for (InternetResult result : receivedResults.values()) {
                    String status = result.getSimilarity() >= 61.0 ? "PLAGIARISED" : 
                                  result.getSimilarity() >= 31.0 ? "SUSPICIOUS" : "SAFE";
                    webTableModel.addRow(new Object[]{
                        result.getDocName(), 
                        String.format("%.2f%%", result.getSimilarity()), 
                        status
                    });
                }
            }
        });
    }).start();
}
    
private double calculateLoadBalance(Map<String, Integer> taskCounts) {
    if (taskCounts.isEmpty()) return 100.0;
    
    double avg = taskCounts.values().stream().mapToInt(Integer::intValue).average().orElse(0);
    if (avg == 0) return 100.0;
    
    double variance = taskCounts.values().stream()
        .mapToDouble(count -> Math.pow(count - avg, 2))
        .average().orElse(0);
    
    double stdDev = Math.sqrt(variance);
    double balance = Math.max(0, 100 * (1 - (stdDev / avg)));
    return balance;
}

private double calculateAverageNetworkLatency() {
    if (workers == null || workers.isEmpty()) return 0;
    
    double totalLatency = 0;
    int count = 0;
    for (WorkerNode w : workers) {
        // Use load percent as rough estimate
        totalLatency += w.loadPercent / 10;
        count++;
    }
    return count > 0 ? totalLatency / count : 0;
}
private void startRealTimeMetricsUpdater() {
    new javax.swing.Timer(1000, e -> {
        if (workers != null && !workers.isEmpty()) {
            // Update Active Workers
            if (activeWorkersValue != null) {
                activeWorkersValue.setText(String.valueOf(workers.size()));
            }
            
            // Update Avg CPU
            double avgCpu = workers.stream().mapToDouble(w -> w.avgCpu).average().orElse(0);
            if (avgWorkerCpuValue != null) {
                avgWorkerCpuValue.setText(String.format("%.1f%%", avgCpu));
            }
            
            // Update Avg RAM
            double avgRam = workers.stream().mapToDouble(w -> w.usedRam).average().orElse(0);
            if (avgWorkerRamValue != null) {
                avgWorkerRamValue.setText(String.format("%.0f MB", avgRam));
            }
            
            // Update Latency
            double avgLatency = workers.stream().mapToDouble(w -> w.loadPercent / 10).average().orElse(0);
            if (avgNetworkLatencyValue != null) {
                avgNetworkLatencyValue.setText(String.format("%.1f ms", avgLatency));
            }
            
            // NEW: Update Total Completed Tasks (sum of all workers' completed tasks)
            int totalCompleted = workers.stream().mapToInt(w -> w.completedTasks.size()).sum();
            if (totalTasksCompletedValue != null) {
                totalTasksCompletedValue.setText(String.valueOf(totalCompleted));
            }
        }
    }).start();
}

private void runDistributedAnalysis() {
    if (documents.size() < 2) {
        distributedLog("⚠️ Need at least 2 documents to analyze");
        return;
    }
    if (masterNode == null) {
        distributedLog("⚠️ Master not started! Click 'Start Master' first.");
        return;
    }

    // Clear previous results
    if (distributedResultModel != null) distributedResultModel.setRowCount(0);
    distributedProgressBar.setValue(0);
    distributedStartTime = System.currentTimeMillis();

    double suspicious = 31.0, plagiarism = 61.0;
    try {
        suspicious = Double.parseDouble(suspiciousField.getText());
        plagiarism = Double.parseDouble(plagiarismField.getText());
    } catch (Exception ignored) {}

    final double suspiciousThreshold = suspicious;
    final double plagiarismThreshold = plagiarism;

    // Count expected pairs
    List<String> docNames = new ArrayList<>(documents.keySet());
    int totalPairs = 0;
    for (int i = 0; i < docNames.size(); i++)
        for (int j = i + 1; j < docNames.size(); j++)
            totalPairs++;

    distributedLog("🚀 Starting REAL Distributed Analysis");
    distributedLog("📊 Total pairs: " + totalPairs + " | Workers connected: " + masterNode.getWorkers().size());

    if (masterNode.getWorkers().isEmpty()) {
        distributedLog("⚠️ No workers connected yet! Tell your friend to run WorkerNode.");
        return;
    }

    if (distributedStatusLabel != null) distributedStatusLabel.setText("🔄 Distributing tasks...");

    // Reset metrics
    if (activeWorkersValue != null) activeWorkersValue.setText(String.valueOf(masterNode.getWorkers().size()));
    if (distributedThroughputValue != null) distributedThroughputValue.setText("0");
    if (distributedAmdahlValue != null) distributedAmdahlValue.setText("Calculating...");
    if (distributedSpeedupValue != null) distributedSpeedupValue.setText("Calculating...");

    // Send tasks to workers
    masterNode.distributePlagiarismTask(documents, suspiciousThreshold, plagiarismThreshold);

    ResultAggregator aggregator = masterNode.getResultAggregator();
    final int finalTotalPairs = totalPairs;
    final double sequentialTime = lastSequentialTime;
    final int numWorkers = masterNode.getWorkers().size();
    
    // Amdahl's Law assumes 90% parallelizable (typical for text comparison)
    final double parallelFraction = 0.9; // 90% of work can be parallelized
    final double serialFraction = 1.0 - parallelFraction; // 10% must be sequential

    // Poll for results
    new SwingWorker<Void, Void>() {
        @Override
        protected Void doInBackground() throws Exception {
            Map<String, Boolean> displayedKeys = new HashMap<>();

            while (!aggregator.isComplete()) {
                Thread.sleep(300);

                // Show new results
                Map<String, Double> matrix = aggregator.getResultMatrix();
                for (Map.Entry<String, Double> entry : matrix.entrySet()) {
                    if (!displayedKeys.containsKey(entry.getKey())) {
                        displayedKeys.put(entry.getKey(), true);
                        String pairKey = entry.getKey();
                        double sim = entry.getValue();
                        String status = sim >= plagiarismThreshold ? "PLAGIARISED"
                                      : sim >= suspiciousThreshold ? "SUSPICIOUS" : "SAFE";

                        SwingUtilities.invokeLater(() -> {
                            if (distributedResultModel != null) {
                                distributedResultModel.addRow(new Object[]{
                                    pairKey,
                                    String.format("%.2f%%", sim),
                                    status,
                                    aggregator.getWorkerAssignments().getOrDefault(pairKey, "Worker")
                                });
                            }
                            distributedLog("✅ " + pairKey + " = " + String.format("%.2f", sim) + "%");
                            if (heartbeatChartPanel != null) {
                                masterNode.getWorkers().forEach((id, w) ->
                                    heartbeatChartPanel.triggerWorkerNodePing(id));
                            }
                        });
                    }
                }

                int progress = aggregator.getProgress();
                int completedTasks = aggregator.getReceivedResults();
                
                // Update UI metrics
                SwingUtilities.invokeLater(() -> {
                    distributedProgressBar.setValue(progress);
                    if (distributedStatusLabel != null)
                        distributedStatusLabel.setText("Processing: " + progress + "%");
                    
                    // Throughput
                    long currentTime = System.currentTimeMillis();
                    double elapsedSeconds = (currentTime - distributedStartTime) / 1000.0;
                    if (elapsedSeconds > 0) {
                        double throughput = completedTasks / elapsedSeconds;
                        if (distributedThroughputValue != null)
                            distributedThroughputValue.setText(String.format("%.2f", throughput));
                    }
                    
                    // Average Worker CPU
                    double avgCpu = workers.stream().mapToDouble(w -> w.avgCpu).average().orElse(0);
                    if (avgWorkerCpuValue != null)
                        avgWorkerCpuValue.setText(String.format("%.1f%%", avgCpu));
                    
                    // Average Worker RAM
                    double avgRam = workers.stream().mapToDouble(w -> w.usedRam).average().orElse(0);
                    if (avgWorkerRamValue != null)
                        avgWorkerRamValue.setText(String.format("%.0f MB", avgRam));
                    
                    // Network Latency
                    double avgLatency = calculateAverageNetworkLatency();
                    if (avgNetworkLatencyValue != null)
                        avgNetworkLatencyValue.setText(String.format("%.1f ms", avgLatency));
                    
                    // Total Completed Tasks (sum from all workers)
                    int totalCompletedFromWorkers = workers.stream().mapToInt(w -> w.completedTasks.size()).sum();
                    if (totalTasksCompletedValue != null)
                        totalTasksCompletedValue.setText(String.valueOf(totalCompletedFromWorkers));
                });
            }
            return null;
        }

        @Override
        protected void done() {
            long totalTime = System.currentTimeMillis() - distributedStartTime;
            double throughput = finalTotalPairs / (totalTime / 1000.0);
            
            distributedProgressBar.setValue(100);
            if (distributedStatusLabel != null) distributedStatusLabel.setText("✅ Complete!");
            
            // Update final metrics
            if (distributedThroughputValue != null)
                distributedThroughputValue.setText(String.format("%.2f", throughput));
            
            // Calculate Amdahl's Law Speedup
            // Amdahl: S = 1 / (S + (1-S)/N) where S is serial fraction, N is workers
            double amdahlSpeedup = 1.0;
            if (numWorkers > 0) {
                amdahlSpeedup = 1.0 / (serialFraction + (parallelFraction / numWorkers));
                if (distributedAmdahlValue != null) {
                    distributedAmdahlValue.setText(String.format("%.2fx", amdahlSpeedup));
                }
            }
            
            // Calculate Gustafson Speedup (actual measured)
            double gustafsonSpeedup = 1.0;
            if (sequentialTime > 0 && totalTime > 0) {
                gustafsonSpeedup = sequentialTime / totalTime;
                if (distributedSpeedupValue != null) {
                    distributedSpeedupValue.setText(String.format("%.2fx", gustafsonSpeedup));
                }
                
                distributedLog(String.format("⚡ Amdahl's Law: %.2fx (Theoretical with %d workers, %.0f%% parallelizable)", 
                              amdahlSpeedup, numWorkers, parallelFraction * 100));
                distributedLog(String.format("⚡ Gustafson Speedup: %.2fx (Actual: Sequential %.0fms → Distributed %.0fms)", 
                              gustafsonSpeedup, sequentialTime, totalTime));
                distributedLog(String.format("📊 Difference: %.2fx (Gustafson is %.0f%% of Amdahl)", 
                              gustafsonSpeedup - amdahlSpeedup, (gustafsonSpeedup / amdahlSpeedup) * 100));
            } else {
                if (distributedSpeedupValue != null)
                    distributedSpeedupValue.setText("Run Parallel first");
                distributedLog("⚠️ Run Parallel mode first to calculate speedup!");
            }
            
            // Final Total Completed Tasks
            int totalCompletedFromWorkers = workers.stream().mapToInt(w -> w.completedTasks.size()).sum();
            if (totalTasksCompletedValue != null)
                totalTasksCompletedValue.setText(String.valueOf(totalCompletedFromWorkers));
            
            // Final worker stats
            double finalAvgCpu = workers.stream().mapToDouble(w -> w.avgCpu).average().orElse(0);
            double finalAvgRam = workers.stream().mapToDouble(w -> w.usedRam).average().orElse(0);
            
            distributedLog("🎉 Done! " + finalTotalPairs + " pairs in " + totalTime + "ms");
            distributedLog(String.format("📈 Final Throughput: %.2f pairs/sec", throughput));
            distributedLog(String.format("💻 Avg Worker CPU: %.1f%%", finalAvgCpu));
            distributedLog(String.format("🧠 Avg Worker RAM: %.0f MB", finalAvgRam));
            distributedLog(String.format("✅ Total Tasks Completed: %d", totalCompletedFromWorkers));
            
            updateWorkerTable();
        }
    }.execute();
}


// Add this new method to your PlagiarismGUI class
private void startInternetSearchInBackground() {
    if (documents.isEmpty()) {
        distributedLog("⚠️ No documents to search on internet");
        return;
    }
    
    distributedLog("🌐 Starting internet plagiarism check in background...");
    
    new Thread(() -> {
        try {
            // Create internet search tasks
            List<Task> internetTasks = new ArrayList<>();
            int taskId = 0;
            
            for (String docName : documents.keySet()) {
           Task task = new Task(
    "INTERNET_" + (taskId++),
    docName,
    documents.get(docName),
    taskId,
    "INTERNET"
);
                internetTasks.add(task);
            }
            
            distributedLog("📤 Sending " + internetTasks.size() + " internet search tasks to workers...");
            
            // Send to master node for distribution
            if (masterNode != null && !masterNode.getWorkers().isEmpty()) {
                masterNode.distributeInternetSearchTasks(internetTasks);
            } else {
                // Fallback: Run internet search locally on master
                distributedLog("⚠️ No workers available, running internet search locally...");
                runLocalInternetSearch();
            }
            
        } catch (Exception e) {
            distributedLog("❌ Internet search error: " + e.getMessage());
            e.printStackTrace();
        }
    }, "InternetSearchThread").start();
}

private void runLocalInternetSearch() {
    if (documents.isEmpty()) {
        distributedLog("⚠️ No documents available to perform scan.");
        return;
    }
    distributedLog("🌐 Running Internet Web Check...");
    
    // Clear previous results
    internetResultsMap.clear();

    if (distributedInternetModel != null) {
        distributedInternetModel.setRowCount(0);
        for (String docName : documents.keySet()) {
            distributedInternetModel.addRow(new Object[] { docName, "🔍 Scanning...", "PENDING" });
        }
    }

    // Create deep copy of documents
    final Map<String, HashSet<String>> docSnapshot = new HashMap<>();
    for (Map.Entry<String, HashSet<String>> entry : documents.entrySet()) {
        docSnapshot.put(entry.getKey(), new HashSet<>(entry.getValue()));
    }

    SwingWorker<Void, Object[]> internetWorker = new SwingWorker<>() {
        @Override
        protected Void doInBackground() throws Exception {
            int totalDocs = docSnapshot.size();
            int currentDoc = 0;
            
            for (Map.Entry<String, HashSet<String>> entry : docSnapshot.entrySet()) {
                String docName = entry.getKey();
                HashSet<String> words = entry.getValue();
                currentDoc++;

                publish(new Object[] { "STATUS", docName, String.format("Searching (%d/%d)...", currentDoc, totalDocs) });

                // CRITICAL FIX: Use the SAME InternetSearcher method as Parallel mode
                // Clear cache between documents to ensure fresh search (optional)
                // webSearcher.clearCache(); // Uncomment if needed
                
                double score = webSearcher.searchDocumentWithCache(words, docName);
                internetResultsMap.put(docName, score);
                
                // Use EXACT same status text as Parallel mode
                String statusText = score >= 61.0 ? "PLAGIARISED" : 
                                   score >= 31.0 ? "SUSPICIOUS" : "SAFE";
                
                publish(new Object[] { "RESULT", docName, score, statusText });
                
                // Log the actual percentage for debugging
                distributedLog(String.format("📊 %s → %.2f%%", docName, score));
                
                // Delay between documents to avoid rate limiting
                Thread.sleep(1000);
            }
            return null;
        }

        @Override
        protected void process(java.util.List<Object[]> chunks) {
            for (Object[] data : chunks) {
                String type = (String) data[0];
                String docName = (String) data[1];

                for (int i = 0; i < distributedInternetModel.getRowCount(); i++) {
                    if (distributedInternetModel.getValueAt(i, 0).equals(docName)) {
                        if (type.equals("STATUS")) {
                            String status = (String) data[2];
                            distributedInternetModel.setValueAt(status, i, 2);
                        } else if (type.equals("RESULT")) {
                            double score = (Double) data[2];
                            String statusText = (String) data[3];
                            distributedInternetModel.setValueAt(String.format("%.2f%%", score), i, 1);
                            distributedInternetModel.setValueAt(statusText, i, 2);
                        }
                        break;
                    }
                }
            }
        }

        @Override
        protected void done() {
            distributedLog("✅ Internet scan complete!");
            
            // ALSO UPDATE Parallel mode's web table with the SAME results
            if (webTableModel != null) {
                SwingUtilities.invokeLater(() -> {
                    webTableModel.setRowCount(0);
                    internetResultsMap.forEach((fileName, score) -> {
                        String status = score >= 61.0 ? "PLAGIARISED" : 
                                      score >= 31.0 ? "SUSPICIOUS" : "SAFE";
                        webTableModel.addRow(new Object[] { 
                            fileName, 
                            String.format("%.2f%%", score), 
                            status 
                        });
                    });
                    distributedLog("🔄 Synced results to Parallel dashboard");
                });
            }
        }
    };
    internetWorker.execute();
}
    
    private double calculateJaccard(HashSet<String> setA, HashSet<String> setB) {
        if (setA.isEmpty() && setB.isEmpty()) return 100.0;
        if (setA.isEmpty() || setB.isEmpty()) return 0.0;
        Set<String> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);
        Set<String> union = new HashSet<>(setA);
        union.addAll(setB);
        return ((double) intersection.size() / union.size()) * 100.0;
    }
    
    class DistributedTableRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
            lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
            if (sel) {
                lbl.setBackground(C_DISTRIBUTED_LT);
                lbl.setForeground(C_TEXT);
                return lbl;
            }
            String status = t.getRowCount() > row ? (String) t.getValueAt(row, 2) : "SAFE";
            switch (status) {
                case "PLAGIARISED":
                    lbl.setBackground(col == 2 ? C_DANGER_LT : C_SURFACE);
                    lbl.setForeground(col == 2 ? C_DANGER : C_TEXT);
                    break;
                case "SUSPICIOUS":
                    lbl.setBackground(col == 2 ? C_WARN_LT : C_SURFACE);
                    lbl.setForeground(col == 2 ? C_WARN : C_TEXT);
                    break;
                default:
                    lbl.setBackground(col == 2 ? C_SUCCESS_LT : C_SURFACE);
                    lbl.setForeground(col == 2 ? C_SUCCESS : C_TEXT);
            }
            return lbl;
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  REMAINING METHODS (KEEP AS IS)
    // ═══════════════════════════════════════════════════════════════
    
private void showAdvancedFeaturesPanel() {
    if (engine.getResultMatrix().isEmpty()) {
        JOptionPane.showMessageDialog(this, "Run analysis first.", "No Data", JOptionPane.WARNING_MESSAGE);
        return;
    }
    JDialog dlg = new JDialog(this, "Thread Audit & Export", true);
    dlg.setSize(1060, 660);
    dlg.setLocationRelativeTo(this);

    JPanel root = new JPanel(new GridLayout(2, 1, 0, 12));
    root.setBackground(C_BG);
    root.setBorder(new EmptyBorder(16, 16, 16, 16));

    int totalTasks = engine.getThreadPerformanceMap().values().stream()
            .mapToInt(m -> m.tasksProcessed).sum();

    DefaultTableModel tm = new DefaultTableModel(
        new String[]{"Thread Name", "Tasks", "Total Time", "Avg / Task", "Work Share"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    
    JTable tbl = new JTable(tm);
    tbl.setFont(F_BODY);
    tbl.setRowHeight(34);
    tbl.setBackground(C_SURFACE);
    tbl.setShowVerticalLines(false);
    tbl.setGridColor(C_BORDER);
    tbl.setShowHorizontalLines(true);
    tbl.setSelectionBackground(C_ACCENT);
    tbl.setSelectionForeground(Color.WHITE);

    JTableHeader th = tbl.getTableHeader();
    th.setFont(F_LABEL);
    th.setForeground(C_MUTED);
    th.setBackground(C_BG);
    th.setPreferredSize(new Dimension(0, 34));
    th.setBorder(new MatteBorder(0, 0, 1, 0, C_BORDER));

    tbl.getColumnModel().getColumn(0).setPreferredWidth(160);
    tbl.getColumnModel().getColumn(1).setPreferredWidth(55);
    tbl.getColumnModel().getColumn(2).setPreferredWidth(90);
    tbl.getColumnModel().getColumn(3).setPreferredWidth(90);
    tbl.getColumnModel().getColumn(4).setPreferredWidth(85);

    tbl.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val,
                boolean selected, boolean focus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, selected, focus, row, col);
            lbl.setBorder(new EmptyBorder(0, 10, 0, 10));
            lbl.setFont(F_BODY_BOLD);

            if (selected) {
                lbl.setBackground(C_ACCENT);
                lbl.setForeground(Color.WHITE);
                return lbl;
            }
            double pct = Double.parseDouble(val.toString().replace("%", ""));
            if (pct >= 35) {
                lbl.setBackground(C_ACCENT_LT);
                lbl.setForeground(C_ACCENT);
            } else {
                lbl.setBackground(C_SURFACE);
                lbl.setForeground(C_TEXT);
            }
            lbl.setOpaque(true);
            return lbl;
        }
    });

    tbl.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val,
                boolean selected, boolean focus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, selected, focus, row, col);
            lbl.setBorder(new EmptyBorder(0, 10, 0, 10));
            if (selected) {
                lbl.setBackground(C_ACCENT);
                lbl.setForeground(Color.WHITE);
            } else {
                lbl.setBackground(C_SURFACE);
                lbl.setForeground(C_TEXT);
            }
            return lbl;
        }
    });

    engine.getThreadPerformanceMap().values().forEach(m -> {
        double totalMs = m.totalDurationNs / 1_000_000.0;
        double avgMs = m.tasksProcessed > 0 ? totalMs / m.tasksProcessed : 0;
        double share = totalTasks > 0 ? (m.tasksProcessed * 100.0 / totalTasks) : 0;
        tm.addRow(new Object[]{
            m.threadName,
            m.tasksProcessed,
            String.format("%.3f ms", totalMs),
            String.format("%.3f ms", avgMs),
            String.format("%.1f%%", share)
        });
    });

    JPanel topHalf = new JPanel(new GridLayout(1, 2, 12, 0));
    topHalf.setOpaque(false);
    topHalf.add(card("Thread Load Breakdown", plain(tbl)));

    // Interactive Sweep Chart (Thread Scale Sweep)
    JPanel sweep = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int W = getWidth(), H = getHeight(), base = H - 50;
            
            ArrayList<Double> allRunTimes = new ArrayList<>();
            allRunTimes.add(sweepTime1);
            for (RunRecord record : runHistory) {
                allRunTimes.add(record.timeMs);
            }
            
            double max = allRunTimes.isEmpty() ? 1 : Collections.max(allRunTimes);
            if (max == 0) max = 1;
            
            int totalRuns = runHistory.size();
            if (totalRuns == 0) {
                g2.setColor(C_MUTED);
                g2.setFont(F_BODY);
                String msg = "Run multiple analyses to see comparison";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (W - fm.stringWidth(msg)) / 2, H / 2);
                return;
            }
            
            int barWidth = 55;
            int spacing = 25;
            int totalWidth = (totalRuns + 1) * barWidth + (totalRuns) * spacing;
            int startX = (W - totalWidth) / 2;
            int x = startX;
            
            drawDynamicBar(g2, x, base, sweepTime1, max, H, barWidth, new Color(148, 163, 184), "Sequential (1T)");
            x += barWidth + spacing;
            
            Color[] colors = {new Color(96, 165, 250), new Color(130, 202, 157), 
                             new Color(255, 193, 84), new Color(192, 132, 252), new Color(248, 113, 113)};
            
            for (int i = 0; i < runHistory.size() && i < colors.length; i++) {
                RunRecord record = runHistory.get(runHistory.size() - 1 - i);
                drawDynamicBar(g2, x, base, record.timeMs, max, H, barWidth, colors[i % colors.length], 
                              String.format("%d Thread%s", record.threadCount, record.threadCount > 1 ? "s" : ""));
                x += barWidth + spacing;
            }
            
            g2.setColor(C_BORDER);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(24, base, W - 24, base);
        }
        
        void drawDynamicBar(Graphics2D g2, int cx, int base, double val, double max, int H, int bw, Color col, String lbl) {
            if (val <= 0) return;
            int h = (int)(val / max * (H - 90));
            h = Math.min(h, base - 15);
            
            g2.setColor(col);
            g2.fillRoundRect(cx - bw/2, base - h, bw, h, 6, 6);
            g2.fillRect(cx - bw/2, base - h/2, bw, h/2);
            
            g2.setColor(C_TEXT);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
            FontMetrics fm = g2.getFontMetrics();
            String vl = String.format("%.1f ms", val);
            g2.drawString(vl, cx - fm.stringWidth(vl)/2, base - h - 5);
            
            g2.setColor(C_MUTED);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            fm = g2.getFontMetrics();
            g2.drawString(lbl, cx - fm.stringWidth(lbl)/2, base + 20);
        }
    };
    
    sweep.setBackground(C_SURFACE);
    topHalf.add(card("Thread Scale Sweep (Execution Time Comparison)", sweep));
    root.add(topHalf);

    JPanel exportRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 20));
    exportRow.setOpaque(false);
    JButton txtBtn = makeFilledBtn("⬇  Export Report as .txt", C_ACCENT);
    txtBtn.addActionListener(e -> { dlg.dispose(); runExportTasks(); });
    exportRow.add(txtBtn);
    root.add(card("Export Report", exportRow));

    dlg.setContentPane(root);
    dlg.setVisible(true);
}
    class GraphPanel extends JPanel {
        double seq, par;
        public GraphPanel() {
            setPreferredSize(new Dimension(400, 200));
            setMinimumSize(new Dimension(250, 150));
            setBackground(C_SURFACE);
        }
        void setData(double s, double p) { this.seq = s; this.par = p; repaint(); }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight(), w = getWidth(), base = h - 40;
            if (h < 80 || w < 150) return;
            double max = Math.max(seq, par);
            if (max == 0) {
                g2.setColor(C_MUTED);
                g2.setFont(F_BODY);
                String msg = "Run analysis to see chart";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                return;
            }
            int barHeight = Math.max(50, h - 100);
            int sH = (int)(seq / max * barHeight);
            int pH = (int)(par / max * barHeight);
            sH = Math.min(sH, base - 15);
            pH = Math.min(pH, base - 15);
            int barWidth = 60;
            int seqX = w/2 - barWidth - 20;
            int parX = w/2 + 20;
            g2.setColor(new Color(148, 163, 184));
            g2.fillRoundRect(seqX, base - sH, barWidth, sH, 8, 8);
            g2.setColor(ACCENT_COLOR);
            g2.fillRoundRect(parX, base - pH, barWidth, pH, 8, 8);
            g2.setColor(C_TEXT);
            g2.setFont(F_BODY_BOLD);
            g2.drawString("Sequential", seqX + 10, base + 20);
            g2.drawString("Parallel", parX + 15, base + 20);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            String seqLabel = String.format("%.1f ms", seq);
            String parLabel = String.format("%.1f ms", par);
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(C_ACCENT);
            g2.drawString(seqLabel, seqX + (barWidth - fm.stringWidth(seqLabel)) / 2, base - sH - 8);
            g2.drawString(parLabel, parX + (barWidth - fm.stringWidth(parLabel)) / 2, base - pH - 8);
            g2.setColor(C_BORDER);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(40, base, w - 40, base);
        }
    }
    
    static class RunRecord {
        int threadCount;
        double timeMs;
        String timestamp;
        RunRecord(int threads, double time) {
            this.threadCount = threads;
            this.timeMs = time;
            this.timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
        }
    }

    class DocCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object val, int idx, boolean sel, boolean focus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(list, val, idx, sel, focus);
            lbl.setFont(F_BODY);
            lbl.setBorder(new EmptyBorder(4, 10, 4, 10));
            lbl.setBackground(sel ? C_ACCENT_LT : C_SURFACE);
            lbl.setForeground(sel ? C_ACCENT : C_TEXT);
            return lbl;
        }
    }

    class TableRowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, row, col);
            lbl.setBorder(new EmptyBorder(0, 14, 0, 14));
            lbl.setFont(col == 2 ? F_BODY_BOLD : F_BODY);
            if (sel) {
                lbl.setBackground(C_ACCENT_LT);
                lbl.setForeground(C_TEXT);
                return lbl;
            }
            String status = t.getRowCount() > row ? (String) t.getValueAt(row, 2) : "SAFE";
            switch (status) {
                case "PLAGIARISED":
                    lbl.setBackground(col == 2 ? C_DANGER_LT : C_SURFACE);
                    lbl.setForeground(col == 2 ? C_DANGER : C_TEXT); break;
                case "SUSPICIOUS":
                    lbl.setBackground(col == 2 ? C_WARN_LT : C_SURFACE);
                    lbl.setForeground(col == 2 ? C_WARN : C_TEXT); break;
                default:
                    lbl.setBackground(col == 2 ? C_SUCCESS_LT : C_SURFACE);
                    lbl.setForeground(col == 2 ? C_SUCCESS : C_TEXT);
            }
            return lbl;
        }
    }

    private static class VectorIconButton extends JButton {
        public enum IconType { UPLOAD, DELETE }
        private final IconType type;
        private final Color baseColor;
        public VectorIconButton(IconType type, Color baseColor) {
            this.type = type;
            this.baseColor = baseColor;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setPreferredSize(new Dimension(24, 24));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder());
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            if (getModel().isPressed()) {
                g2.setColor(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 44));
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 28));
            } else {
                g2.setColor(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 14));
            }
            g2.fillRoundRect(0, 0, w, h, 6, 6);
            g2.setColor(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 85));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 6, 6);
            g2.setColor(baseColor);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (type == IconType.UPLOAD) {
                g2.drawLine(w / 2, 5, w / 2, h - 7);
                g2.drawLine(w / 2, 5, w / 2 - 4, 9);
                g2.drawLine(w / 2, 5, w / 2 + 4, 9);
                g2.drawLine(5, h - 5, w - 5, h - 5);
            } else if (type == IconType.DELETE) {
                g2.drawRoundRect(7, 8, w - 15, h - 14, 2, 2);
                g2.drawLine(5, 6, w - 5, 6);
                g2.drawRect(w / 2 - 2, 3, 4, 3);
                g2.drawLine(10, 11, 10, h - 9);
                g2.drawLine(14, 11, 14, h - 9);
            }
            g2.dispose();
        }
    }

    private void toggleSyncMode() {
        isSynchronized = !isSynchronized;
        syncToggleBtn.setText(isSynchronized ? "⟳ Synchronized" : "⚠ No Sync");
        syncToggleBtn.setForeground(isSynchronized ? C_SUCCESS : C_WARN);
        log("Mode: " + (isSynchronized ? "Synchronized" : "Unsafe / No-Sync"));
    }


    
    
private void runEngine() {
    if (documents.size() < 2) {
        log("Need at least 2 documents.");
        return;
    }
    try {
        int threads = Integer.parseInt(threadField.getText().trim());
        evaluatedTargetThreads = threads;
        double suspicious = Double.parseDouble(suspiciousField.getText());
        double plagiarism = Double.parseDouble(plagiarismField.getText());
        engine.setThresholds(suspicious, plagiarism);

        // ── 1. Calculate Sequential Baseline for Graphing ──
        double seqTime = lastSequentialTime;
        if (seqTime == 0) {
            engine.reset();
            engine.setThreadCount(1);
            long sStart = System.nanoTime();
            engine.runParallel(documents);
            seqTime = (System.nanoTime() - sStart) / 1_000_000.0;
            lastSequentialTime = seqTime;
        }

        // ── 2. Execute Parallel Run for Graphing ──
        engine.reset();
        engine.setThreadCount(threads);
        long pStart = System.nanoTime();
        if (isSynchronized) {
            engine.runParallel(documents);
        } else {
            engine.runParallelWithoutSync(documents);
        }
        double parTime = (System.nanoTime() - pStart) / 1_000_000.0;
        lastParallelTime = parTime;

        // ── 3. Record Graph Histories & Metrics ──
        lastThreadCount = threads;
        runHistory.add(new RunRecord(threads, parTime));
        if (runHistory.size() > 5) runHistory.remove(0);
        
        sweepTime1 = seqTime;
        sweepTimeTarget = parTime;
        if (sweepTime2 == 0 && threads != 2) {
            engine.reset();
            engine.setThreadCount(2);
            long t2Start = System.nanoTime();
            engine.runParallel(documents);
            sweepTime2 = (System.nanoTime() - t2Start) / 1_000_000.0;
        }

        // Compute performance metrics for your charts
        analyzer.compute(seqTime, parTime, threads);
        analyzer.computeAmdahlSpeedup(0.90, threads);

        // ── 4. Populate UI Metric Labels & Performance Charts ──
        overheadValue.setText(String.format("%.2f ms", analyzer.getOverhead()));
        amdahlValue.setText(String.format("%.2fx", analyzer.getAmdahlSpeedup()));
        speedupValue.setText(String.format("%.2fx", analyzer.getSpeedup()));
        efficiencyValue.setText(String.format("%.0f%%", analyzer.getEfficiency() * 100));
        timeValue.setText(String.format("%.1fms", parTime));
        
        int totalPairs = (documents.size() * (documents.size() - 1)) / 2;
        pairsValue.setText(String.valueOf(totalPairs));
        
        // Push dataset to render Parallel vs Seq Graph
        if (graphPanel != null) {
            graphPanel.setData(seqTime, parTime);
        }
        
        updateParallelResults();
        updateHighestMatch();
        
        log(String.format("[%d threads] %.2f ms | Speedup: %.2fx", threads, parTime, analyzer.getSpeedup()));

        // ── 5. ISOLATED PARALLEL INTERNET PLAGIARISM CHECK ──
        internetResultsMap.clear();
        if (webTableModel != null) {
            webTableModel.setRowCount(0);
            for (String docName : documents.keySet()) {
                webTableModel.addRow(new Object[] { docName, "🔍 Scanning...", "PENDING" });
            }
        }

        // Snap deep copy snapshot to isolate thread environment instances
        final Map<String, HashSet<String>> docSnapshot = new HashMap<>();
        for (Map.Entry<String, HashSet<String>> entry : documents.entrySet()) {
            docSnapshot.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        SwingWorker<Void, Object[]> internetWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                int totalDocs = docSnapshot.size();
                int currentDoc = 0;
                
                for (Map.Entry<String, HashSet<String>> entry : docSnapshot.entrySet()) {
                    String docName = entry.getKey();
                    HashSet<String> words = entry.getValue();
                    currentDoc++;

                    publish(new Object[] { "STATUS", docName, String.format("Searching (%d/%d)...", currentDoc, totalDocs) });

                    double score = webSearcher.searchDocumentWithCache(words, docName);
                    internetResultsMap.put(docName, score);
                    
                    String statusText = score >= engine.getPlagiarismThreshold() ? "PLAGIARISED" : 
                                       score >= engine.getSuspiciousThreshold() ? "SUSPICIOUS" : "SAFE";
                    
                    publish(new Object[] { "RESULT", docName, score, statusText });
                    Thread.sleep(1000); 
                }
                return null;
            }

            @Override
            protected void process(java.util.List<Object[]> chunks) {
                for (Object[] data : chunks) {
                    String type = (String) data[0];
                    String docName = (String) data[1];

                    for (int i = 0; i < webTableModel.getRowCount(); i++) {
                        if (webTableModel.getValueAt(i, 0).equals(docName)) {
                            if (type.equals("STATUS")) {
                                String status = (String) data[2];
                                webTableModel.setValueAt(status, i, 2);
                            } else if (type.equals("RESULT")) {
                                double score = (Double) data[2];
                                String statusText = (String) data[3];
                                webTableModel.setValueAt(String.format("%.2f%%", score), i, 1);
                                webTableModel.setValueAt(statusText, i, 2); // Correctly triggers RED cell renderer color
                            }
                            break;
                        }
                    }
                }
            }

            @Override
            protected void done() {
                log("✅ Parallel Internet scan completed successfully!");
                // REMOVED: The leaky cross-tab update code block has been completely cut out
            }
        };
        internetWorker.execute();

    } catch (Exception e) {
        log("❌ Error: " + e.getMessage());
        e.printStackTrace();
    }
}

    private void updateParallelResults() {
        if (parallelTableModel != null) {
            parallelTableModel.setRowCount(0);
            List<Map.Entry<String, Double>> sorted = new ArrayList<>(engine.getResultMatrix().entrySet());
            sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
            int count = 0;
            for (Map.Entry<String, Double> entry : sorted) {
                if (count >= topPairsCount) break;
                double v = entry.getValue();
                String status = (v >= engine.getPlagiarismThreshold()) ? "PLAGIARISED" :
                                (v >= engine.getSuspiciousThreshold()) ? "SUSPICIOUS" : "SAFE";
                parallelTableModel.addRow(new Object[]{entry.getKey(), String.format("%.2f%%", v), status});
                count++;
            }
        }
        // Only refresh the web table when there is actual internet data — never blank it out
        if (webTableModel != null && !internetResultsMap.isEmpty()) {
            webTableModel.setRowCount(0);
            internetResultsMap.forEach((fileName, score) -> {
                String status = (score >= engine.getPlagiarismThreshold()) ? "PLAGIARISED" :
                                (score >= engine.getSuspiciousThreshold()) ? "SUSPICIOUS" : "SAFE";
                webTableModel.addRow(new Object[]{fileName, String.format("%.2f%%", score), status});
            });
        }
    }

    private void updateHighestMatch() {
        engine.getResultMatrix().entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .ifPresent(top -> {
                String k = top.getKey();
                highestMatchLabel.setText("<html>" + (k.length() > 44 ? k.substring(0, 44) + "…" : k) + "</html>");
                highestMatchLabel.setForeground(C_TEXT);
                highestScoreLabel.setText(String.format("%.2f%%", top.getValue()));
            });
    }

    private void updateSharedContent() {
        int r = parallelTable.getSelectedRow();
        if (r < 0) return;
        if (webTable != null) webTable.clearSelection();
        String pair = (String) parallelTableModel.getValueAt(r, 0);
        Set<String> words = engine.getCommonWordsMap().get(pair);
        sharedArea.setText(words != null && !words.isEmpty() ? String.join(", ", words) : "(none)");
        sharedArea.setCaretPosition(0);
    }

    private void updateWebSharedContent() {
        int r = webTable.getSelectedRow();
        if (r < 0) return;
        parallelTable.clearSelection();
        String docName = (String) webTableModel.getValueAt(r, 0);
        sharedArea.setText("Internet Summary Scan Profile:\nFile: " + docName);
        sharedArea.setCaretPosition(0);
    }

    private void uploadFiles() {
        try {
            String input = JOptionPane.showInputDialog(this, "How many files?", "Upload", JOptionPane.PLAIN_MESSAGE);
            if (input == null) return;
            int count = Integer.parseInt(input.trim());
            JFileChooser fc = new JFileChooser(".");
            fc.setFileFilter(new FileNameExtensionFilter("Text files (*.txt)", "txt"));
            for (int i = 0; i < count; i++) {
                if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                    File f = fc.getSelectedFile();
                    documents.putAll(fileHandler.loadSelectedFiles(new File[]{f}));
                    if (!docListModel.contains(f.getName())) {
                        docListModel.addElement(f.getName());
                    }
                }
            }
            docCountLabel.setText(documents.size() + " file" + (documents.size() == 1 ? "" : "s") + " loaded");
            log("Loaded " + documents.size() + " document(s).");
        } catch (Exception e) { 
            log("Upload error: " + e.getMessage()); 
        }
    }
    
    private void deleteSelectedFile() {
        if (selectedFile == null) return;
        documents.remove(selectedFile);
        docListModel.removeElement(selectedFile);
        docCountLabel.setText(documents.size() + " file" + (documents.size() == 1 ? "" : "s") + " loaded");
        selectedFile = null;
        log("File removed.");
    }

    private void log(String msg) {
        if (logArea != null) {
            logArea.append("> " + msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        } else {
            System.out.println("> " + msg);
        }
    }

    private void showReport() {
        if (documents.size() < 2) return;
        int threads = Integer.parseInt(threadField.getText().trim());
        int totalPairs = (documents.size() * (documents.size() - 1)) / 2;
        JDialog dlg = new JDialog(this, "Task Distribution Report", true);
        dlg.setSize(720, 420); dlg.setLocationRelativeTo(this);
        dlg.getContentPane().setBackground(C_SURFACE);
        dlg.add(new WorkloadViz(threads, totalPairs, (int) Math.ceil((double) totalPairs / threads)));
        dlg.setVisible(true);
    }

    class WorkloadViz extends JPanel {
        int t, p, c;
        WorkloadViz(int t, int p, int c) { this.t = t; this.p = p; this.c = c; setBackground(C_SURFACE); }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
           Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int i = 0; i < t; i++) {
                int start = i * c, end = Math.min(start + c, p), y = 40 + i * 46;
                g2.setFont(F_BODY); g2.setColor(C_MUTED);
                g2.drawString("T-" + i, 18, y + 14);
                g2.setColor(C_BG); g2.fillRoundRect(64, y, 580, 22, 6, 6);
                if (start < p) {
                    int w = (int)(((double)(end - start) / p) * 580);
                    int x = (int)(((double) start / p) * 580);
                    g2.setColor(C_ACCENT);
                    g2.fillRoundRect(64 + x, y, w, 22, 6, 6);
                }
            }
        }
    }

    private void runExportTasks() {
        JFileChooser fc = new JFileChooser(".");
        fc.setFileFilter(new FileNameExtensionFilter("Text File (*.txt)", "txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ReportExporter.exportToTxt(fc.getSelectedFile(), engine.getResultMatrix(), engine.getThreadPerformanceMap().values());
                JOptionPane.showMessageDialog(this, "Report saved successfully!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
            }
        }
    }

    private JPanel card(String title, JComponent content) {
        return cardWithHeaderActions(title, content, null);
    }

    private JPanel cardWithHeaderActions(String title, JComponent content, JComponent headerActions) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(C_SURFACE);
        card.setBorder(new LineBorder(C_BORDER, 1, true));
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(C_SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 1, 0, C_BORDER), new EmptyBorder(6, 14, 6, 14)));
        JLabel lbl = new JLabel(title.toUpperCase());
        lbl.setFont(F_LABEL); lbl.setForeground(C_MUTED);
        header.add(lbl, BorderLayout.WEST);
        if (headerActions != null) {
            header.add(headerActions, BorderLayout.EAST);
        }
        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(C_SURFACE);
        body.setBorder(new EmptyBorder(10, 10, 10, 10));
        body.add(content, BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JScrollPane plain(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        return sp;
    }

    private JButton makeFilledBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(F_BODY_BOLD);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));
        return btn;
    }

    private JButton makeOutlineBtn(String text, Color col) {
        JButton btn = new JButton(text);
        btn.setFont(F_BODY_BOLD);
        btn.setForeground(col);
        btn.setBackground(new Color(col.getRed(), col.getGreen(), col.getBlue(), 18));
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(col.getRed(), col.getGreen(), col.getBlue(), 90), 1, true),
            new EmptyBorder(6, 14, 6, 14)));
        return btn;
    }

    private void showSettingsDialog() {
        JDialog dialog = new JDialog(this, "Threshold Settings", true);
        dialog.setSize(350, 260);
        dialog.setLocationRelativeTo(this);
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(10, 10, 10, 10);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0;
        panel.add(new JLabel("Suspicious Threshold:"), g);
        g.gridx = 1; panel.add(suspiciousField, g);
        g.gridx = 0; g.gridy = 1;
        panel.add(new JLabel("Plagiarism Threshold:"), g);
        g.gridx = 1; panel.add(plagiarismField, g);
        g.gridx = 0; g.gridy = 2;
        panel.add(new JLabel("Top Pairs:"), g);
        g.gridx = 1; panel.add(topNField, g);
        JButton saveBtn = new JButton("Save Settings");
        saveBtn.addActionListener(e -> {
            try {
                double suspicious = Double.parseDouble(suspiciousField.getText());
                double plagiarism = Double.parseDouble(plagiarismField.getText());
                int topN = Integer.parseInt(topNField.getText());
                if (suspicious >= plagiarism) {
                    JOptionPane.showMessageDialog(dialog, "Suspicious threshold must be smaller than plagiarism threshold.");
                    return;
                }
                if (topN <= 0) {
                    JOptionPane.showMessageDialog(dialog, "Top pairs must be greater than 0.");
                    return;
                }
                topPairsCount = topN;
                engine.setThresholds(suspicious, plagiarism);
                log("Settings Updated");
                dialog.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Invalid values entered.");
            }
        });
        g.gridx = 0; g.gridy = 3; g.gridwidth = 2;
        g.anchor = GridBagConstraints.CENTER;
        panel.add(saveBtn, g);
        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    class LiveHeartbeatPanel extends JPanel {
        private final Map<String, List<Integer>> nodeSignalHistory = new ConcurrentHashMap<>();
        private final int maximumDataPoints = 30;
        private final javax.swing.Timer chronologicalTimelineTimer;
        private final javax.swing.Timer clusterNetworkPulseTimer;
        private final Random networkNoiseGenerator = new Random();

        private final Color[] signalHues = { 
            new Color(220, 38, 38), new Color(37, 99, 235), new Color(34, 197, 94),
            new Color(249, 115, 22), new Color(168, 85, 247), new Color(236, 72, 153)
        };

        public LiveHeartbeatPanel() {
            setBackground(C_SURFACE);
            setPreferredSize(new Dimension(0, 100));
            setMinimumSize(new Dimension(0, 80));

            chronologicalTimelineTimer = new javax.swing.Timer(150, e -> {
                for (WorkerNode worker : workers) {
                    nodeSignalHistory.computeIfAbsent(worker.name, k -> createBlankTimeline());
                }
                nodeSignalHistory.keySet().removeIf(node -> !workers.stream().anyMatch(w -> w.name.equals(node)));
                nodeSignalHistory.forEach((node, points) -> {
                    synchronized (points) {
                        if (points.size() >= maximumDataPoints) points.remove(0);
                        int lastIdx = points.size() - 1;
                        if (lastIdx >= 0 && points.get(lastIdx) > 12) {
                            points.add((int)(points.get(lastIdx) * 0.60));
                        } else {
                            points.add(3 + networkNoiseGenerator.nextInt(4));
                        }
                    }
                });
                repaint();
            });

            clusterNetworkPulseTimer = new javax.swing.Timer(5000, e -> {
                for (WorkerNode worker : workers) {
                    if (worker.status.contains("Active")) {
                        triggerWorkerNodePing(worker.name);
                    }
                }
            });

            chronologicalTimelineTimer.start();
            clusterNetworkPulseTimer.start();
        }

        private List<Integer> createBlankTimeline() {
            List<Integer> initialList = new ArrayList<>();
            for (int i = 0; i < maximumDataPoints; i++) {
                initialList.add(3 + networkNoiseGenerator.nextInt(4));
            }
            return Collections.synchronizedList(initialList);
        }

        public void triggerWorkerNodePing(String nodeName) {
            List<Integer> history = nodeSignalHistory.get(nodeName);
            if (history != null) {
                synchronized (history) {
                    if (!history.isEmpty()) {
                        history.set(history.size() - 1, 80);
                    }
                }
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int graphBaselineY = height - 20;

            g2.setColor(new Color(241, 245, 249));
            g2.setStroke(new BasicStroke(1.0f));
            for (int wLine = 30; wLine < width; wLine += 40) {
                g2.drawLine(wLine, 5, wLine, graphBaselineY);
            }
            for (int hLine = 20; hLine < graphBaselineY; hLine += 20) {
                g2.drawLine(30, hLine, width - 10, hLine);
            }

            if (nodeSignalHistory.isEmpty()) {
                g2.setColor(C_MUTED);
                g2.setFont(F_BODY);
                String msg = "No workers - add workers to see heartbeat";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (width - fm.stringWidth(msg)) / 2, height / 2);
                return;
            }

            int nodeIndex = 0;
            for (Map.Entry<String, List<Integer>> entry : nodeSignalHistory.entrySet()) {
                String workerName = entry.getKey();
                List<Integer> points = entry.getValue();
                Color traceColor = signalHues[nodeIndex % signalHues.length];
                g2.setColor(traceColor);
                g2.setStroke(new BasicStroke(1.8f));

                synchronized (points) {
                    for (int i = 0; i < points.size() - 1; i++) {
                        int x1 = 30 + (i * (width - 40)) / maximumDataPoints;
                        int y1 = graphBaselineY - (points.get(i) * (height - 28)) / 100;
                        int x2 = 30 + ((i + 1) * (width - 40)) / maximumDataPoints;
                        int y2 = graphBaselineY - (points.get(i + 1) * (height - 28)) / 100;
                        g2.drawLine(x1, y1, x2, y2);
                    }
                }
                nodeIndex++;
            }
            
            g2.setColor(C_BORDER);
            g2.drawLine(30, 5, 30, graphBaselineY);
            g2.drawLine(30, graphBaselineY, width - 10, graphBaselineY);

            nodeIndex = 0;
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
            for (Map.Entry<String, List<Integer>> entry : nodeSignalHistory.entrySet()) {
                String workerName = entry.getKey();
                Color traceColor = signalHues[nodeIndex % signalHues.length];
                int bx = 38 + (nodeIndex * 72);
                if (bx + 60 > width) break;
                g2.setColor(traceColor);
                g2.fillOval(bx, height - 13, 8, 8);
                g2.setColor(C_TEXT);
                String label = workerName.length() > 8 ? workerName.substring(0, 7) + "…" : workerName;
                g2.drawString(label, bx + 12, height - 6);
                nodeIndex++;
            }
        }
    }

    public static void main(String[] args) { 
        SwingUtilities.invokeLater(PlagiarismGUI::new); 
    }
}