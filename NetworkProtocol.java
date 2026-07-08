import java.io.Serializable;

public class NetworkProtocol implements Serializable {
    private static final long serialVersionUID = 1L;
    
    // Message Types - BACK to int (was working before)
    public static final int MSG_REGISTER_WORKER = 1;
    public static final int MSG_HEARTBEAT = 2;
    public static final int MSG_TASK_ASSIGNMENT = 3;
    public static final int MSG_TASK_RESULT = 4;
    public static final int MSG_TASK_COMPLETED = 5;
    public static final int MSG_SHUTDOWN = 6;
    public static final int MSG_INTERNET_TASK = 7;
    public static final int MSG_INTERNET_RESULT = 8;
    public static final int MSG_LOAD_DISTRIBUTION = 9;
    public static final int MSG_WORKER_STATUS = 10;
    
    private int type;
    private Object data;
    
    public NetworkProtocol(int type, Object data) {
        this.type = type;
        this.data = data;
    }
    
    public int getType() { return type; }
    public Object getData() { return data; }
}