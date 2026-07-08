//import java.util.*;
//import javax.swing.SwingUtilities;
//
//public class MainTest {
//
//    public static void main(String[] args) {
//
//        try {
//
//            SwingUtilities.invokeAndWait(() -> {
//
//                try {
//
//                    // Load files
//                    FileHandler handler = new FileHandler();
//                    Map<String, HashSet<String>> docs =
//                            handler.loadDocumentsFromUser();
//
//                    if (docs.size() < 2) {
//                        System.out.println(
//                                "Please load at least 2 documents.");
//                        return;
//                    }
//
//                    Scanner scanner = new Scanner(System.in);
//
//                    // Ask thread runs
//                    System.out.print(
//                            "\nHow many different thread counts do you want to test? ");
//
//                    int totalRuns = scanner.nextInt();
//
//                    int[] threadCounts =
//                            new int[totalRuns];
//
//                    for (int i = 0; i < totalRuns; i++) {
//
//                        System.out.print(
//                                "Enter thread count for run "
//                                        + (i + 1) + ": ");
//
//                        threadCounts[i] =
//                                scanner.nextInt();
//                    }
//
//                    // Store timing results
//                    long[] timingsSync =
//                            new long[totalRuns];
//
//                    long[] timingsNoSync =
//                            new long[totalRuns];
//
//                    ComparisonEngine engine =
//                            new ComparisonEngine(threadCounts[0]);
//
//                    // ===============================
//                    // RUN LOOP
//                    // ===============================
//
//                    for (int i = 0; i < totalRuns; i++) {
//
//                        System.out.println(
//                                "\n\n========================================");
//
//                        System.out.println(
//                                "  RUN "
//                                        + (i + 1)
//                                        + " -- Threads: "
//                                        + threadCounts[i]);
//
//                        System.out.println(
//                                "========================================");
//
//                        engine.setThreadCount(threadCounts[i]);
//
//                        // ================================
//                        // WITHOUT SYNCHRONIZATION
//                        // ================================
//
//                        engine.reset();
//
//                        long startNoSync =
//                                System.nanoTime();
//
//                        engine.runParallelWithoutSync(docs);
//
//                        long endNoSync =
//                                System.nanoTime();
//
//                        long timeNoSync =
//                                (endNoSync - startNoSync)
//                                        / 1_000_000;
//
//                        timingsNoSync[i] =
//                                timeNoSync;
//
//                        System.out.println(
//                                "\nExecution Time WITHOUT Sync ("
//                                        + threadCounts[i]
//                                        + " threads): "
//                                        + timeNoSync
//                                        + " ms");
//
//                        System.out.println(
//                                "WARNING: Results without synchronization may be inconsistent.");
//
//                        // ================================
//                        // WITH SYNCHRONIZATION
//                        // ================================
//
//                        engine.reset();
//
//                        long startSync =
//                                System.nanoTime();
//
//                        engine.runParallel(docs);
//
//                        long endSync =
//                                System.nanoTime();
//
//                        long timeSync =
//                                (endSync - startSync)
//                                        / 1_000_000;
//
//                        timingsSync[i] =
//                                timeSync;
//
//                        System.out.println(
//                                "\nExecution Time WITH Sync ("
//                                        + threadCounts[i]
//                                        + " threads): "
//                                        + timeSync
//                                        + " ms");
//
//                        // Print correct results
//                        engine.printResults();
//                    }
//
//                    // ===============================
//                    // FINAL SUMMARY TABLE
//                    // ===============================
//
//                    System.out.println(
//                            "\n\n============================================================");
//
//                    System.out.println(
//                            "              THREAD COUNT COMPARISON SUMMARY               ");
//
//                    System.out.println(
//                            "============================================================");
//
//                    System.out.printf(
//                            "%-15s  %-20s  %-20s  %-20s%n",
//                            "Threads",
//                            "No Sync Time",
//                            "Sync Time",
//                            "Speedup (Sync)");
//
//                    System.out.println(
//                            "------------------------------------------------------------");
//
//                    for (int i = 0; i < totalRuns; i++) {
//
//                        double speedup =
//                                (timingsSync[0] > 0)
//                                        ? (double) timingsSync[0]
//                                        / timingsSync[i]
//                                        : 1.0;
//
//                        System.out.printf(
//                                "%-15s  %-20s  %-20s  %-20s%n",
//                                threadCounts[i] + " threads",
//                                timingsNoSync[i] + " ms",
//                                timingsSync[i] + " ms",
//                                String.format("%.2fx", speedup));
//                    }
//
//                    System.out.println(
//                            "============================================================");
//
//                    System.out.println(
//                            "\nConclusion:");
//
//                    System.out.println(
//                            "Without Sync → Faster but unsafe");
//
//                    System.out.println(
//                            "With Sync → Slightly slower but correct");
//
//                    System.out.println(
//                            "============================================================");
//
//                }
//
//                catch (Exception e) {
//
//                    e.printStackTrace();
//
//                }
//
//            });
//
//        }
//
//        catch (Exception e) {
//
//            e.printStackTrace();
//
//        }
//
//        System.exit(0);
//
//    }
//
//}