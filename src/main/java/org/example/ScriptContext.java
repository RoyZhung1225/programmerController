package org.example;

import com.chenyo.tool.SerialPortToolkit;
import lombok.Setter;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * ScriptContext
 *
 * 一次腳本執行的共享上下文：
 * - 接收 Reader 傳回的裝置回應
 * - 提供 Step 等待回應的能力
 *
 * ⚠️ 不負責：
 * - 腳本流程控制
 * - retry
 * - SerialPortToolkit 的生命週期
 */
public class ScriptContext {

    private final SerialPortToolkit toolkit;

    @Setter
    private boolean waitAck = true;
    // ===== ACK 狀態 =====
    // null  = 尚未收到
    // true  = ACK
    // false = NACK
    private volatile Boolean lastAck;

    /**
     * Reader 呼叫：收到 ACK / NACK
     */
    public void onAck(boolean ack) {
        this.lastAck = ack;
    }

    private volatile Integer lastChecksum;

    public void onChecksum(int checksum) {
        this.lastChecksum = checksum;
    }



    // ===== 小工具 =====
    /**
     * 最近一次裝置回應（由 Reader 注入）
     * - volatile：確保 polling thread 與 script thread 可見
     */
    private volatile String lastResponse;

    public ScriptContext(SerialPortToolkit toolkit) {
        this.toolkit = toolkit;
    }

    /**
     * 傳送一行指令
     *
     * ⚠️ 若寫入失敗，直接丟 Exception
     * 由 ScriptRunner 中止腳本
     */
    private Future<?> lastWrite; // ★ 新增

    public synchronized void send(String cmd) throws Exception {

        byte[] data = (cmd + "\r\n").getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.wrap(data);

        // ★ 關鍵 1：等上一筆 write 完成
        if (lastWrite != null) {
            try {
                lastWrite.get(); // ← 真正的 back-pressure
            } catch (ExecutionException e) {
                throw new Exception("Previous write failed", e.getCause());
            }
        }

        // ★ 關鍵 2：送出新的 write
        lastWrite = toolkit.write(buffer);
    }




    /**
     * Reader 呼叫此方法，將裝置回應交給 ScriptContext
     */
    public void onDeviceResponse(String resp) {
        if (resp == null) {
            return;
        }
        // 去除雜訊（CR/LF）
        this.lastResponse = resp.trim();
    }

    /**
     * 等待 ACK 或 verify 回應
     *
     * @return true  → 收到合法回應
     *         false → timeout
     */
    public boolean waitResponse(long timeoutMs) {

        long deadline = System.currentTimeMillis() + timeoutMs;

        while (System.currentTimeMillis() < deadline) {

            String resp = lastResponse;
            if (resp == null) {
                sleepQuietly(10);
                continue;
            }



            // verify：收到 checksum 即成功（暫不比對）
            //Optional<Integer> checksum =
                    //ProtocolParser.extractChecksum(resp);

            //if (checksum.isPresent()) {
                //lastResponse = null;
                //return true;
            //}

            // 其他雜訊，清掉避免卡住
            lastResponse = null;
        }

        return false;
    }

    /**
     * 等待「任意資料」（給 get-data 使用）
     *
     * @return true  → 收到資料
     *         false → timeout
     */
    // ===== 純文字資料（status / log / echo） =====
    private volatile String lastData;

    /**
     * Reader 呼叫：收到純文字資料
     */
    public void onData(String data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        this.lastData = data;
    }

    public void clearData() {
        this.lastData = null;
    }

    /**
     * 等待任意文字資料
     *
     * @return 收到的文字，或 null（timeout）
     */
    public String waitForData(long timeoutMs) {

        long deadline = System.currentTimeMillis() + timeoutMs;

        while (System.currentTimeMillis() < deadline) {

            if (lastData != null) {
                String d = lastData;
                lastData = null; // ★ 消費
                return d;
            }

            sleepQuietly(5);
        }

        return null;
    }


    /**
     * 小工具：安全 sleep
     */
    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 等待 ACK（verify 第一步）
     */
    public boolean waitForAck(long timeoutMs) {

        long deadline = System.currentTimeMillis() + timeoutMs;

        while (System.currentTimeMillis() < deadline) {

            if (lastAck != null) {
                boolean result = lastAck;
                lastAck = null;   // ★ 消費掉
                return result;
            }

            sleepQuietly(5);
        }

        return false; // timeout 視為失敗
    }

    /**
     * 等待 checksum（verify 第二步）
     *
     * @return checksum 或 null（timeout）
     */
    public Integer waitForChecksum(long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;

        while (System.currentTimeMillis() < deadline) {
            if (lastChecksum != null) {
                int cs = lastChecksum;
                lastChecksum = null;
                return cs;
            }
            sleepQuietly(5);
        }
        return null;
    }



}

