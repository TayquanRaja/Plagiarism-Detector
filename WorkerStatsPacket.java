import java.io.Serializable;
class WorkerStatsPacket implements Serializable {
    String workerId;
    int success;
    int failed;
}