package org.example;

import lombok.Getter;

/**
 * ScriptExecutionException
 *
 * 職責說明：
 * - 用來表示「腳本執行失敗」
 * - 封裝：
 *   1. 發生錯誤的腳本行號
 *   2. 原始指令內容
 *   3. 失敗原因（timeout / exception / reject / cancel）
 *
 * 設計目的：
 * - 將「底層技術錯誤」轉換成「人類可理解的腳本錯誤」
 * - 讓 ScriptRunner 對外只丟一種例外
 *
 * 這樣做的好處：
 * - CLI 可以直接印出錯誤行
 * - GUI 可以精準 highlight 失敗的那一行
 * - log 可以清楚回溯是哪個指令造成中斷
 *
 * 設計原則：
 * - ❌ 不包裝 Serial / Executor 細節
 * - ❌ 不在這裡處理 retry 或 recovery
 * - ✅ 單純是「錯誤資訊的載體」
 */
@Getter
public class ScriptExecutionException extends Exception {

    /** 腳本中發生錯誤的行號（1-based，對使用者友善）
     * -- GETTER --
     *
     * @return 發生錯誤的腳本行號
     */
    private final int lineNo;

    /** 發生錯誤時的原始腳本指令（未加工）
     * -- GETTER --
     *
     * @return 發生錯誤的原始指令內容
     */
    private final String rawLine;

    /**
     * 建立腳本執行錯誤
     *
     * @param lineNo  腳本行號
     * @param rawLine 原始指令內容
     * @param message 錯誤原因描述（給人看的）
     *
     * message 通常來自：
     * - timeout
     * - StepResult != OK
     * - 底層 Exception.getMessage()
     */
    public ScriptExecutionException(int lineNo, String rawLine, String message) {
        super(message);
        this.lineNo = lineNo;
        this.rawLine = rawLine;
    }

}
