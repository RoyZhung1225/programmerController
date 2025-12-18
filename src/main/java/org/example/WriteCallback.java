package org.example;

/**
 * WriteQueue 在「一筆指令完成後」回呼的介面
 *
 * ⚠️ 注意：
 * 1. onResponse 只代表「裝置回傳了某些東西」
 *    不代表 flash / verify 成功
 * 2. timeout 必須視為嚴重錯誤，由狀態機決定 retry / abort
 *
 * WriteQueue 本身：
 * - 不懂 flash
 * - 不懂 verify
 * - 不 retry
 */
interface WriteCallback {
    void onEvent(DeviceEvent event);
    void onTimeout();
}
