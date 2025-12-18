package org.example;

/**
 * CommandStep
 *
 * 職責說明：
 * - 代表「腳本中的一行指令」
 * - 不關心指令語意（config / flash / verify 是什麼）
 * - 只負責：
 *   1. 把字串指令送出去
 *   2. 依照 ScriptContext 的設定，決定要不要等 ACK
 *   3. 在指定 timeout 內等待結果
 *
 * 設計原則（非常重要）：
 * - ❌ 不管理 SerialPortToolkit 的生命週期
 * - ❌ 不呼叫 close()、shutdown()
 * - ❌ 不處理 retry / script flow
 * - ✅ 單純執行「一步」
 *
 * 這樣才能讓：
 * - 多個 Step 共用同一個 Executor
 * - flash → verify → reboot 能連續 submit 任務
 */
public class CommandStep implements ScriptStep {

    /** 腳本原始指令（完整一行，例如 "verify"、"flash 8160 xxx"） */
    private final String command;

    /**
     * 此 Step 的等待時間（毫秒）
     *
     * 由 ScriptParser 決定：
     * - config / status → 短 timeout
     * - flash / verify → 長 timeout
     *
     * CommandStep 本身「不知道」為什麼是這個時間
     */
    private final long timeoutMs;

    public CommandStep(String command, long timeoutMs) {
        this.command = command;
        this.timeoutMs = timeoutMs;
    }

    /**
     * 執行單一步驟
     *
     * @param ctx ScriptContext，包裝：
     *            - SerialPortToolkit
     *            - waitAck 狀態
     *            - 等待回應的機制（Future / polling）
     *
     * @return StepResult
     *         - OK      : 指令成功完成
     *         - TIMEOUT : 在 timeoutMs 內沒有等到結果
     *
     * @throws Exception
     *         - 任何底層錯誤（例如 Executor 已 shutdown）
     *         - 由 ScriptRunner 統一攔截並轉成 ScriptExecutionException
     */
    @Override
    public StepResult execute(ScriptContext ctx) throws Exception {

        // 1️⃣ 將指令送到燒錄器
        // - 實際寫入動作通常會 submit 一個任務到 Executor
        // - 此處假設 Executor 仍然是「存活狀態」
        ctx.send(command);

        // 2️⃣ 若目前設定為「不等待 ACK」
        // - 通常對應 config -i enable
        // - 此 Step 視為「送出即成功」
        if (!ctx.isWaitAck()) {
            return StepResult.OK;
        }

        // 3️⃣ 等待燒錄器回應（阻塞 or polling）
        // - timeoutMs 由 Parser 依指令類型決定
        // - 這裡不做 retry，只回傳結果
        boolean ok = ctx.waitResponse(timeoutMs);

        // 4️⃣ 回傳結果給 ScriptRunner
        // - Runner 會決定是否中止整個腳本
        return ok ? StepResult.OK : StepResult.TIMEOUT;
    }

}
