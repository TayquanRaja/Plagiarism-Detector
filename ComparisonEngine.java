import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ComparisonEngine {

    // Stores final similarity results
    // Updated to ConcurrentHashMap to safely support dynamic, simultaneous thread writes
    private Map<String, Double> resultMatrix = new ConcurrentHashMap<>();

    // Stores common words for each pair
    private Map<String, Set<String>> commonWordsMap = new ConcurrentHashMap<>();

    // Number of threads to use
    private int threadCount;
    //adjustable percentages threshold
    private double suspiciousThreshold = 31.0;
    private double plagiarismThreshold = 61.0;
    
    public void setThresholds(double suspicious, double plagiarism) {
    this.suspiciousThreshold = suspicious;
    this.plagiarismThreshold = plagiarism;
}

    // ─── NEW FIELDS FOR PERFORMANCE MONITORING & BREAKDOWN TABLE ───
    private final Map<String, ThreadMetadata> threadPerformanceMap = new ConcurrentHashMap<>();

    public static class ThreadMetadata {
        public String threadName;
        public int tasksProcessed = 0;
        public long totalDurationNs = 0;
        public List<String> pairsProcessed = new ArrayList<>();
    }
    // ───────────────────────────────────────────────────────────────

    public ComparisonEngine(int threadCount) {
        this.threadCount = threadCount;
    }

    // ALLOW THREAD COUNT TO BE CHANGED DYNAMICALLY
    public void setThreadCount(int threadCount) {
        this.threadCount = threadCount;
    }

    // RESET results for a fresh run
    public void reset() {
        resultMatrix = new ConcurrentHashMap<>();
        commonWordsMap = new ConcurrentHashMap<>();
        threadPerformanceMap.clear();
    }

    // FLAG SYSTEM
    // 0-30%   = SAFE
    // 31-60%  = SUSPICIOUS
    // 61-100% = PLAGIARISED
   private String getFlag(double score) {

    if (score >= plagiarismThreshold)
        return "[!! PLAGIARISED]";

    if (score >= suspiciousThreshold)
        return "[?? SUSPICIOUS ]";

    return "[OK SAFE        ]";
}
    public double getSuspiciousThreshold() {
        return suspiciousThreshold;
    }

    public double getPlagiarismThreshold() {
        return plagiarismThreshold;
    }
    // ───────────────────────────────────────────────────────────────
    // ORIGINAL MAIN METHOD: Run parallel comparison WITHOUT synchronization
    // ───────────────────────────────────────────────────────────────
    public Map<String, Double> runParallelWithoutSync(Map<String, HashSet<String>> documents)
            throws InterruptedException, ExecutionException {

        List<String> docNames = new ArrayList<>(documents.keySet());
        int totalDocs = docNames.size();

        if (totalDocs < 2) {
            System.out.println("Need at least 2 documents to compare.");
            return resultMatrix;
        }

        List<int[]> allPairs = new ArrayList<>();
        for (int i = 0; i < totalDocs; i++) {
            for (int j = i + 1; j < totalDocs; j++) {
                allPairs.add(new int[]{i, j});
            }
        }

        int totalPairs = allPairs.size();

        System.out.println("\nRunning WITHOUT synchronization...");
        System.out.println("Threads Used: " + threadCount);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<?>> futures = new ArrayList<>();

        int chunkSize = (int) Math.ceil((double) totalPairs / threadCount);

        for (int t = 0; t < threadCount; t++) {
            int start = t * chunkSize;
            int end = Math.min(start + chunkSize, totalPairs);

            if (start >= totalPairs) {
                break;
            }

            List<int[]> threadPairs = allPairs.subList(start, end);

            Future<?> future = executor.submit(() -> {
                String threadName = Thread.currentThread().getName();
                ThreadMetadata meta = new ThreadMetadata();
                meta.threadName = threadName;

                for (int[] pair : threadPairs) {
                    String nameA = docNames.get(pair[0]);
                    String nameB = docNames.get(pair[1]);

                    HashSet<String> setA = documents.get(nameA);
                    HashSet<String> setB = documents.get(nameB);

                    long startTask = System.nanoTime();
                    double score = calculateJaccard(setA, setB);
                    Set<String> common = getCommonWords(setA, setB);
                    long endTask = System.nanoTime();

                    String key = nameA + "  vs  " + nameB;

                    // ❌ NO SYNCHRONIZATION HERE (Per your original performance test design)
                    resultMatrix.put(key, score);
                    commonWordsMap.put(key, common);

                    // Track metrics for features 2 & 14
                    meta.tasksProcessed++;
                    meta.totalDurationNs += (endTask - startTask);
                    meta.pairsProcessed.add(key + " (" + String.format("%.2f", score) + "%)");
                }
                if (meta.tasksProcessed > 0) {
                    threadPerformanceMap.put(threadName, meta);
                }
            });

            futures.add(future);
        }

        for (Future<?> future : futures) {
            future.get();
        }

        executor.shutdown();
        return resultMatrix;
    }

    // ───────────────────────────────────────────────────────────────
    // UPDATED MAIN METHOD: Run parallel comparison WITH DYNAMIC LOAD BALANCING
    // ───────────────────────────────────────────────────────────────
    public Map<String, Double> runParallel(Map<String, HashSet<String>> documents)
            throws InterruptedException, ExecutionException {

        List<String> docNames = new ArrayList<>(documents.keySet());
        int totalDocs = docNames.size();

        if (totalDocs < 2) {
            System.out.println("Need at least 2 documents to compare.");
            return resultMatrix;
        }

        // Generate all unique combination pairs
        List<int[]> allPairs = new ArrayList<>();
        for (int i = 0; i < totalDocs; i++) {
            for (int j = i + 1; j < totalDocs; j++) {
                allPairs.add(new int[]{i, j});
            }
        }

        int totalPairs = allPairs.size();
        System.out.println("\nTotal Documents  : " + totalDocs);
        System.out.println("Total Pairs      : " + totalPairs);
        System.out.println("Threads Used     : " + threadCount);
        System.out.println("\nStarting parallel comparison (Dynamic Load Balancing Enabled)...\n");

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        List<Future<?>> futures = new ArrayList<>();
        
        // FEATURE 1: Shared atomic index allows threads to pull jobs out of the pool on-demand
        AtomicInteger taskQueueIndex = new AtomicInteger(0);

        for (int t = 0; t < threadCount; t++) {
            Future<?> future = executor.submit(() -> {
                String threadName = Thread.currentThread().getName();
                ThreadMetadata meta = new ThreadMetadata();
                meta.threadName = threadName;

                int index;
                // Threads grab the next unassigned pair dynamically as soon as they finish a task
                while ((index = taskQueueIndex.getAndIncrement()) < totalPairs) {
                    int[] pair = allPairs.get(index);

                    String nameA = docNames.get(pair[0]);
                    String nameB = docNames.get(pair[1]);

                    HashSet<String> setA = documents.get(nameA);
                    HashSet<String> setB = documents.get(nameB);

                    long startTask = System.nanoTime();
                    double score = calculateJaccard(setA, setB);
                    Set<String> common = getCommonWords(setA, setB);
                    long endTask = System.nanoTime();

                    String key = nameA + "  vs  " + nameB;

                    // Write results safely to concurrent collection
                    resultMatrix.put(key, score);
                    commonWordsMap.put(key, common);

                    // FEATURE 2 & 14: Save data structures for thread monitoring breakdowns
                    meta.tasksProcessed++;
                    meta.totalDurationNs += (endTask - startTask);
                    meta.pairsProcessed.add(key + " (" + String.format("%.2f", score) + "%)");

                    System.out.println(Thread.currentThread().getName()
                            + "  -->  " + key
                            + "  =  " + String.format("%.2f", score) + "%"
                            + "  " + getFlag(score));
                }
                
                if (meta.tasksProcessed > 0) {
                    threadPerformanceMap.put(threadName, meta);
                }
            });

            futures.add(future);
        }

        // Wait for ALL threads to finish
        for (Future<?> future : futures) {
            future.get();
        }

        executor.shutdown();
        System.out.println("\nAll comparisons done.");
        return resultMatrix;
    }

    // JACCARD SIMILARITY ALGORITHM
    private double calculateJaccard(HashSet<String> setA, HashSet<String> setB) {
        if (setA.isEmpty() && setB.isEmpty()) return 100.0;
        if (setA.isEmpty() || setB.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);

        Set<String> union = new HashSet<>(setA);
        union.addAll(setB);

        return ((double) intersection.size() / union.size()) * 100.0;
    }

    // GET COMMON WORDS
    private Set<String> getCommonWords(HashSet<String> setA, HashSet<String> setB) {
        Set<String> common = new HashSet<>(setA);
        common.retainAll(setB);
        return common;
    }

    // PRINT RESULTS
    public void printResults() {
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(resultMatrix.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        System.out.println("\n============================================================");
        System.out.println("              PLAGIARISM DETECTION RESULTS                  ");
        System.out.println("============================================================");
        System.out.printf("%-40s  %-10s  %-20s%n", "Document Pair", "Score", "Status");
        System.out.println("------------------------------------------------------------");

        for (Map.Entry<String, Double> entry : sorted) {
            System.out.printf("%-40s  %-10s  %-20s%n",
                    entry.getKey(),
                    String.format("%.2f%%", entry.getValue()),
                    getFlag(entry.getValue()));
        }

        System.out.println("============================================================");

        // Common words for suspicious and plagiarised pairs
        System.out.println("\n--- Shared Words (Suspicious & Plagiarised Pairs Only) ---");
        boolean anyFlagged = false;

        for (Map.Entry<String, Double> entry : sorted) {
            if (entry.getValue() >= 31.0) {
                anyFlagged = true;
                Set<String> common = commonWordsMap.get(entry.getKey());
                System.out.println("\n" + entry.getKey()
                        + "  (" + String.format("%.2f", entry.getValue()) + "%)");
                System.out.println("Shared Words : " + common);
            }
        }

        if (!anyFlagged) {
            System.out.println("No suspicious or plagiarised pairs found.");
        }

        // Most similar pair
        if (!sorted.isEmpty()) {
            Map.Entry<String, Double> top = sorted.get(0);
            System.out.println("\n*** HIGHEST SIMILARITY: "
                    + top.getKey()
                    + " = " + String.format("%.2f", top.getValue()) + "%"
                    + "  " + getFlag(top.getValue()));
        }
    }

    // GETTERS 
    public Map<String, Double> getResultMatrix() {
        return resultMatrix;
    }

    public Map<String, Set<String>> getCommonWordsMap() {
        return commonWordsMap;
    }

    public Map<String, ThreadMetadata> getThreadPerformanceMap() {
        return threadPerformanceMap;
    }
}