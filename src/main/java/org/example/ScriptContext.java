package org.example;

import com.chenyo.tool.SerialPortToolkit;
import lombok.Getter;
import lombok.Setter;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * ScriptContext
 *
 * ScriptContext = 一次腳本執行的共享上下文
 * - 持有 SerialPortToolkit
 * - 所有 Step 共用
 * - 不在此關閉 executor
 */
public class ScriptContext {

    private final SerialPortToolkit toolkit;

    @Setter
    @Getter
    private boolean waitAck = true;

    public ScriptContext(SerialPortToolkit toolkit) {
        this.toolkit = toolkit;
    }

    /**
     * 傳送一行指令（腳本模式）
     *
     * 核心修正重點：
     * 1. ❌ 不再吞掉 Exception
     * 2. ❌ 不再「靜默 return」
     * 3. ✅ 寫入失敗 → 直接拋 Exception，讓 ScriptRunner 中止
     * 4. ✅ 腳本嚴格保證「一行一定有結果」
     */
    public void send(String cmd) throws Exception {
        byte[] data = (cmd + "\r\n").getBytes(StandardCharsets.UTF_8);

        // ① 腳本模式下，不允許「還在寫就跳過」
        //    若真的發生，代表流程錯誤，應立即中止
        if (toolkit.isWriting()) {
            throw new IllegalStateException(
                    "Write in progress, command skipped: " + cmd
            );
        }

        // ② 準備 buffer（每次都重新 wrap，避免 position 汙染）
        ByteBuffer buffer = ByteBuffer.wrap(data);

        // ③ 嘗試送出指令
        //    若 executor 已 shutdown，這裡會直接丟例外
        toolkit.write(buffer);
    }

    /**
     * 等待燒錄器回應
     *
     * ⚠️ 目前仍是 stub
     * - 回 true 代表「假設成功」
     * - 真正實作時，仍不得在此關閉 executor
     */
    public boolean waitResponse(long timeoutMs) {
        return true;
    }
}
