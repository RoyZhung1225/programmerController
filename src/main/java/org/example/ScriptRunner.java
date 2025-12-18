package org.example;

import java.util.List;

/**
 * ScriptRunner
 *
 * 職責說明（非常重要）：
 * - 負責「控制腳本的執行流程」
 * - 逐行（逐 Step）執行腳本
 * - 決定：
 *   - 什麼時候中止腳本
 *   - 什麼時候拋出 ScriptExecutionException
 *
 * 設計定位：
 * - ScriptRunner 是「流程控制者」
 * - 不解析腳本語法
 * - 不直接與 SerialPortToolkit 溝通
 * - 不管理 ThreadPoolExecutor 的建立或關閉
 *
 * 這樣的責任切割，才能確保：
 * - Step 專心做事
 * - Runner 專心管流程
 */
public class ScriptRunner {

    /**
     * 是否中止腳本的旗標
     *
     * 使用 volatile 的原因：
     * - cancel() 可能由其他 thread（例如 GUI 事件）呼叫
     * - run() 可能在背景 thread 執行
     *
     * volatile 確保：
     * - run() 內能即時看到 cancelled 狀態
     */
    private volatile boolean cancelled = false;

    /**
     * 外部呼叫，用於中止腳本
     *
     * 設計說明：
     * - 不會立即中斷正在執行的 Step
     * - 會在「下一個 Step 開始前」生效
     *
     * 這樣可以避免：
     * - 中斷正在進行的 Serial I/O
     * - 造成設備處於未知狀態
     */
    public void cancel() {
        this.cancelled = true;
    }

    /**
     * 執行整個腳本
     *
     * @param steps 由 ScriptParser 產生的 ScriptLine 清單
     * @param ctx   ScriptContext（整個腳本共用）
     *
     * @throws ScriptExecutionException
     *         - 腳本被取消
     *         - 任一步 StepResult != OK
     *         - Step.execute() 拋出任何 Exception
     *
     * 核心行為：
     * - 嚴格依序執行 Step（不併發）
     * - 任一步失敗，立即中止整個腳本
     *
     * ⚠️ 關鍵原則：
     * - ScriptRunner 不做 retry
     * - ScriptRunner 不關閉 toolkit / executor
     * - 資源釋放應該在「run() 外層」進行
     */
    public void run(List<ScriptLine> steps, ScriptContext ctx)
            throws ScriptExecutionException {

        // 逐行（逐 Step）執行腳本
        for (ScriptLine line : steps) {

            // 1️⃣ 檢查是否被外部要求中止
            // - 通常由 GUI 的 Stop / Cancel 按鈕觸發
            if (cancelled) {
                throw new ScriptExecutionException(
                        line.getLineNo(),
                        line.getRawLine(),
                        "Script cancelled by user"
                );
            }

            StepResult result;
            try {
                // 2️⃣ 執行單一步驟
                // - 可能會送出 Serial 指令
                // - 可能會等待回應（blocking / polling）
                // - Step 內部假設 executor 尚未被 shutdown
                result = line.getStep().execute(ctx);

            } catch (Exception e) {
                // 3️⃣ 捕捉任何底層例外
                // - 包含 Executor 被 shutdown 時的 RejectedExecutionException
                // - 統一轉成 ScriptExecutionException
                throw new ScriptExecutionException(
                        line.getLineNo(),
                        line.getRawLine(),
                        "Exception: " + e.getMessage()
                );
            }

            // 4️⃣ 判斷 StepResult
            // - 只接受 OK
            // - TIMEOUT / FAILED 都視為腳本失敗
            if (result != StepResult.OK) {
                throw new ScriptExecutionException(
                        line.getLineNo(),
                        line.getRawLine(),
                        "Step failed: " + result
                );
            }
        }
    }
}
