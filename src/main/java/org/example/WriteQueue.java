package org.example;

/**
 * WriteQueue 的責任只有三件事：
 *
 * 1. 確保一次只送一筆指令
 * 2. 確保送出順序
 * 3. 在收到回應或 timeout 時 callback
 *
 * ❌ 不做的事：
 * - 不解析 ACK / checksum
 * - 不 retry
 * - 不知道 flash / verify
 */
public interface WriteQueue {

    /**
     * 提交一筆「完整指令字串」
     *
     * @param command 例如 "flash 0x8000 ABCDEF"
     *                或 "verify 0x8000"
     * @param callback 指令完成（回應或 timeout）後的回呼
     */
    void submit(String command, WriteCallback callback);
}
