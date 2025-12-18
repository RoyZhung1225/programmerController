package org.example;

import lombok.Setter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * ScriptParser
 *
 * 職責說明：
 * - 將「腳本檔案 / 腳本文字」轉換成可執行的 Step 清單
 * - 負責：
 *   1. 讀取腳本內容
 *   2. 忽略註解與空行
 *   3. 保留原始行號與原始指令
 *   4. 依指令類型決定 timeout
 *
 * 設計定位（非常重要）：
 * - Parser「只負責解析」，不負責執行
 * - 不與 Serial / Executor 互動
 * - 不關心腳本實際成功或失敗
 *
 * 這樣設計的好處：
 * - 腳本錯誤可以在「執行前」就被發現
 * - Runner 與 Step 可以保持簡單
 */
@Setter
public class ScriptParser {

    /**
     * 預設 timeout（毫秒）
     *
     * 適用指令：
     * - config
     * - status
     * - unlock
     * - set-addr / set-data
     *
     * 這類指令通常回應快，timeout 不宜過長
     */
    private long defaultTimeoutMs = 1000;

    /**
     * flash 指令專用 timeout
     *
     * flash 通常：
     * - 傳輸資料量大
     * - 裝置執行時間長
     *
     * 因此 timeout 必須明顯大於其他指令
     */
    private long flashTimeoutMs   = 30_000;

    /**
     * verify 指令專用 timeout
     *
     * verify 通常比 flash 快，但仍需較長等待時間
     */
    private long verifyTimeoutMs  = 10_000;

    /**
     * 從檔案路徑解析腳本
     *
     * @param scriptPath 腳本檔案路徑（通常是 burn.script）
     * @return 已解析完成的 ScriptLine 清單
     *
     * 行為說明：
     * - 一次性讀完整檔案
     * - 不做逐行即時解析（方便先檢查結構）
     *
     * ⚠️ 注意：
     * - IOException 代表檔案層級錯誤
     * - 與腳本語法或執行結果無關
     */
    public List<ScriptLine> parse(Path scriptPath) throws IOException {
        List<String> lines = Files.readAllLines(scriptPath, StandardCharsets.UTF_8);
        return parse(lines);
    }

    /**
     * 從文字內容解析腳本
     *
     * @param lines 腳本每一行的原始內容
     * @return 解析後的 ScriptLine 清單
     *
     * 設計說明：
     * - 每一個非空白、非註解行，都會轉成一個 Step
     * - 目前一律產生 CommandStep（最小可用版本）
     *
     * 未來擴充點：
     * - if / sleep / retry 可以在這裡分流成不同 Step 類型
     */
    public List<ScriptLine> parse(List<String> lines) {
        List<ScriptLine> result = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String line = raw.trim();

            // 忽略空行與註解
            // - 空行：可讀性用途
            // - 註解：以 # 開頭
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            // 根據指令內容決定 timeout
            long timeout = decideTimeout(line);

            // 目前所有指令都包成 CommandStep
            // CommandStep 不解析語意，只負責送出並等待結果
            ScriptStep step = new CommandStep(line, timeout);

            // ScriptLine 保留「行號 + 原始指令 + Step」
            // 行號使用 1-based，方便人類閱讀錯誤訊息
            result.add(new ScriptLine(
                    i + 1,
                    raw,
                    step
            ));
        }

        return result;
    }

    /**
     * 根據指令內容決定 timeout
     *
     * @param line 腳本指令（已 trim）
     * @return timeout（毫秒）
     *
     * 設計原則：
     * - Parser 可以「理解指令類型」
     * - 但不理解指令「怎麼執行」
     *
     * ⚠️ 注意：
     * - 這裡只用字串前綴判斷
     * - 不做完整語法解析（避免過度設計）
     */
    private long decideTimeout(String line) {
        String lower = line.toLowerCase();

        if (lower.startsWith("flash ")) {
            return flashTimeoutMs;
        }

        if (lower.startsWith("verify")) {
            return verifyTimeoutMs;
        }

        return defaultTimeoutMs;
    }

}
