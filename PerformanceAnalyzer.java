public class PerformanceAnalyzer {

    private double speedup;
    private double efficiency;
    private double amdahlSpeedup; 
    private double overhead;


    /**
     * Computes the actual observed speedup and efficiency.
     */
    public void compute(double seqTime, double parTime, int threads) {
        if (parTime == 0 || threads <= 0) {
            speedup = 0;
            efficiency = 0;
            overhead = 0;
            return;
        }

        speedup = seqTime / parTime;
        efficiency = speedup / threads;
        overhead = (parTime * threads) - seqTime;
    }

    /**
     * Computes the theoretical speedup using Amdahl's Law.
     * 
     * @param parallelFraction The portion of the code that can be parallelized (0.0 to 1.0)
     * @param threads The number of parallel threads/processors
     */
    public void computeAmdahlSpeedup(double parallelFraction, int threads) {
        if (parallelFraction < 0.0 || parallelFraction > 1.0 || threads <= 0) {
            amdahlSpeedup = 0;
            return;
        }

        double serialFraction = 1.0 - parallelFraction;
        
        // Amdahl's Law Formula: 1 / (SerialFraction + (ParallelFraction / Threads))
        amdahlSpeedup = 1.0 / (serialFraction + (parallelFraction / threads));
    }

    // Getters
    public double getSpeedup() {
        return speedup;
    }

    public double getEfficiency() {
        return efficiency;
    }

    public double getAmdahlSpeedup() {
        return amdahlSpeedup;
    }
        public double getOverhead() {
    return overhead;
}
}


    

