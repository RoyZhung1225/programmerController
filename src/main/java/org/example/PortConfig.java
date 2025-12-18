package org.example;

import com.chenyo.tool.SerialPortToolkit;
import lombok.Getter;
import lombok.Setter;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Future;

@Getter
@Setter
public class PortConfig {

    /* ===================== Script ===================== */

    private ScriptContext scriptContext;

    /* ===================== Serial ===================== */

    private final SerialPortToolkit toolkit = new SerialPortToolkit();

    /* ===================== Read ===================== */

    private ByteBuffer readBuffer;
    private Future<Integer> futureRead;

    /* ===================== Write ===================== */

    private Future<?> futureWrite;
    private final Queue<ByteBuffer> writeQueue = new ArrayDeque<>();

    /* ===================== Port settings ===================== */

    private int baudRate;
    private int dataBits;
    private float stopBits;
    private String parity;
    private final int flowControl = 0;

    private boolean autoReply = false;
    private boolean normalized = true;
    private boolean insertHex = false;

    private int autoReplyDelay;
    private int bufferAllowCate;

    private boolean open = false;

    /* ===================== ctor ===================== */

    public PortConfig() {
        // 延遲初始化 buffer（等 bufferAllowCate 設定後）
    }

    /* ===================== Buffer ===================== */

    public void initReadBufferIfNeeded() {
        if (readBuffer == null || readBuffer.capacity() != bufferAllowCate) {
            readBuffer = ByteBuffer.allocate(bufferAllowCate);
        }
    }

    /* ===================== Write flow control ===================== */

    /**
     * 是否允許送出下一筆 write
     * 確保 serial port 同時間只有一個 write
     */
    public boolean canWrite() {
        return futureWrite == null || futureWrite.isDone();
    }

    /* ===================== Toolkit proxies ===================== */

    public int getReadTimeout() {
        return toolkit.getReadTimeout();
    }

    public void setReadTimeout(int timeout) {
        toolkit.setReadTimeout(timeout);
    }

    public int getWriteTimeout() {
        return toolkit.getWriteTimeout();
    }

    public void setWriteTimeout(int timeout) {
        toolkit.setWriteTimeout(timeout);
    }

    public String getPortName() {
        return toolkit.getPortName();
    }

    public int getBaudRate() {
        return toolkit.getBaudRate();
    }

    public void setBaudRate(int rate) {
        toolkit.setBaudRate(rate);
    }
}
