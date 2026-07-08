import java.io.*;
import java.util.*;

public class ReportExporter {

    public static void exportToTxt(File file, Map<String, Double> results, 
                                   Collection<ComparisonEngine.ThreadMetadata> threadMetas) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
            
            // Header
            writer.println("╔════════════════════════════════════════════════════════════════════════════════╗");
            writer.println("║                     PLAGIARISM DETECTION SYSTEM                               ║");
            writer.println("║                           COMPLETE REPORT                                     ║");
            writer.println("╚════════════════════════════════════════════════════════════════════════════════╝");
            writer.println();
            writer.println("Generated: " + new java.util.Date());
            writer.println();
            
            // Section 1: Similarity Matrix
            writer.println("┌────────────────────────────────────────────────────────────────────────────────┐");
            writer.println("│                          SIMILARITY ANALYSIS MATRIX                            │");
            writer.println("├────────────────────────────────────────────────────────────────────────────────┤");
            writer.printf("│ %-45s │ %-10s │ %-15s │\n", "DOCUMENT PAIR", "SCORE", "STATUS");
            writer.println("├────────────────────────────────────────────────────────────────────────────────┤");
            
            // Sort by similarity (highest first)
            List<Map.Entry<String, Double>> sorted = new ArrayList<>(results.entrySet());
            sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
            
            for (Map.Entry<String, Double> entry : sorted) {
                double score = entry.getValue();
                String status;
                if (score >= 61.0) status = "!! PLAGIARISED";
                else if (score >= 31.0) status = "?? SUSPICIOUS";
                else status = "✓✓ SAFE";
                
                writer.printf("│ %-45s │ %7.2f%%  │ %-15s │\n", 
                    truncate(entry.getKey(), 45), score, status);
            }
            writer.println("└────────────────────────────────────────────────────────────────────────────────┘");
            writer.println();
            
            // Section 2: Highest Match
            if (!sorted.isEmpty()) {
                Map.Entry<String, Double> highest = sorted.get(0);
                writer.println("🏆 HIGHEST SIMILARITY MATCH:");
                writer.println("   " + highest.getKey());
                writer.printf("   Score: %.2f%%\n", highest.getValue());
                writer.println();
            }
            
            // Section 3: Performance Metrics
            writer.println("┌────────────────────────────────────────────────────────────────────────────────┐");
            writer.println("│                          PERFORMANCE METRICS                                    │");
            writer.println("├────────────────────────────────────────────────────────────────────────────────┤");
            
            // Calculate total pairs
            int totalPairs = results.size();
            writer.printf("│ %-30s : %-45s │\n", "Total Document Pairs", totalPairs);
            writer.printf("│ %-30s : %-45s │\n", "Analysis Date", new java.util.Date());
            writer.println("└────────────────────────────────────────────────────────────────────────────────┘");
            writer.println();
            
            // Section 4: Thread Performance Breakdown
            writer.println("┌────────────────────────────────────────────────────────────────────────────────┐");
            writer.println("│                       PER-THREAD PERFORMANCE BREAKDOWN                         │");
            writer.println("├────────────────────────────────────────────────────────────────────────────────┤");
            
            int totalTasks = 0;
            for (ComparisonEngine.ThreadMetadata meta : threadMetas) {
                totalTasks += meta.tasksProcessed;
            }
            
            writer.printf("│ %-20s │ %-12s │ %-15s │ %-12s │\n", "THREAD NAME", "TASKS DONE", "TOTAL TIME", "WORK SHARE");
            writer.println("├────────────────────────────────────────────────────────────────────────────────┤");
            
            for (ComparisonEngine.ThreadMetadata meta : threadMetas) {
                double totalTimeMs = meta.totalDurationNs / 1_000_000.0;
                double workShare = totalTasks > 0 ? (meta.tasksProcessed * 100.0 / totalTasks) : 0;
                
                writer.printf("│ %-20s │ %-12d │ %12.2f ms │ %10.1f%% │\n", 
                    truncate(meta.threadName, 20), 
                    meta.tasksProcessed, 
                    totalTimeMs, 
                    workShare);
            }
            writer.println("└────────────────────────────────────────────────────────────────────────────────┘");
            writer.println();
            
            // Section 5: Detailed Task Assignment
            writer.println("┌────────────────────────────────────────────────────────────────────────────────┐");
            writer.println("│                        DETAILED TASK ASSIGNMENT                                 │");
            writer.println("├────────────────────────────────────────────────────────────────────────────────┤");
            
            for (ComparisonEngine.ThreadMetadata meta : threadMetas) {
                writer.println();
                writer.printf("▶ THREAD: %s\n", meta.threadName);
                writer.printf("   Tasks Processed: %d\n", meta.tasksProcessed);
                writer.printf("   Total Time: %.2f ms\n", meta.totalDurationNs / 1_000_000.0);
                writer.println("   Document Pairs Analysed:");
                for (String pair : meta.pairsProcessed) {
                    writer.println("      • " + pair);
                }
                writer.println("   " + new String(new char[70]).replace('\0', '─'));
            }
            
            writer.println("└────────────────────────────────────────────────────────────────────────────────┘");
            writer.println();
            
            // Footer
            writer.println("╔════════════════════════════════════════════════════════════════════════════════╗");
            writer.println("║                              END OF REPORT                                     ║");
            writer.println("║                    Generated by Plagiarism Detection System                    ║");
            writer.println("╚════════════════════════════════════════════════════════════════════════════════╝");
        }
    }
    
    private static String truncate(String str, int maxLength) {
        if (str.length() <= maxLength) return str;
        return str.substring(0, maxLength - 3) + "...";
    }
}