package org.example;

import lombok.Setter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
 *   5. 依指令類型決定是否等待 ACK
 *
 * 設計定位（非常重要）：
 * - Parser「只負責解析」，不負責執行
 * - 不與 Serial / Executor 互動
 * - 不關心腳本實際成功或失敗
 */
@Setter
public class ScriptParser {

    /** 預設 timeout（毫秒） */
    private long defaultTimeoutMs = 1_000;

    /** flash 指令專用 timeout */
    private long flashTimeoutMs   = 30_000;

    /** verify 指令專用 timeout */
    private long verifyTimeoutMs  = 10_000;

    private boolean accessMode = false; // ★ 新增


    private static final Pattern FLASH_WITH_CHECKSUM =
            Pattern.compile("^(flash\\s+\\S+\\s+\\S+)(?:\\s*=\\s*(0x[0-9A-Fa-f]{2}))?$");


    /**
     * 從檔案路徑解析腳本
     */
    public List<ScriptLine> parse(Path scriptPath) throws IOException {
        List<String> lines = Files.readAllLines(scriptPath, StandardCharsets.UTF_8);
        return parse(lines);
    }

    /**
     * 從文字內容解析腳本
     */
    public List<ScriptLine> parse(List<String> lines) {

        List<ScriptLine> result = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String raw  = lines.get(i);
            String line = raw.trim();

            // 忽略空行與註解
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            // ===== ★ 新增：delay 指令處理（一定要在最前面） =====
            if (line.toLowerCase().startsWith("delay ")) {

                long delayMs;
                try {
                    delayMs = Long.parseLong(line.substring(6).trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Invalid delay value at line " + (i + 1) + ": " + raw
                    );
                }

                result.add(new ScriptLine(
                        i + 1,
                        raw,
                        new DelayStep(delayMs)
                ));
                continue; // ★ 很重要：不要往下走
            }
            // get-data 指令
            if (line.equalsIgnoreCase("get-data")) {

                long timeout = defaultTimeoutMs; // 或你想給長一點

                result.add(new ScriptLine(
                        i + 1,
                        raw,
                        new GetDataStep(timeout)
                ));
                continue;
            }
            // verify 指令（格式：verify <expected-checksum>）
            if (line.toLowerCase().startsWith("verify ")) {

                String[] parts = line.split("\\s+");
                if (parts.length < 2) {
                    throw new IllegalArgumentException(
                            "Invalid verify syntax at line " + (i + 1) + ": " + raw
                    );
                }

                int expectedChecksum;
                try {
                    expectedChecksum = Integer.decode(parts[1]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Invalid checksum value at line " + (i + 1) + ": " + raw
                    );
                }

                result.add(new ScriptLine(
                        i + 1,
                        raw,
                        new VerifyStep(line, verifyTimeoutMs, expectedChecksum)
                ));
                continue;
            }
            String sendCommand = line;
            Integer checksum = null;

            if (line.toLowerCase().startsWith("flash ")) {
                Matcher m = FLASH_WITH_CHECKSUM.matcher(line);
                if (m.matches()) {
                    sendCommand = m.group(1);   // 真正送出的指令
                    if (m.group(2) != null) {
                        checksum = Integer.parseInt(m.group(2).substring(2), 16);
                    }
                }
            }



            // =====================================================

            // 1️⃣ 決定 timeout
            long timeout = decideTimeout(line);

            // 2️⃣ 決定是否等待 ACK
            // ★ access port：全部不等
            boolean waitAck = !accessMode && decideWaitAck(line);  // ★ burner：依指令判斷


            // 3️⃣ 產生 CommandStep
            ScriptStep step = new CommandStep(
                    sendCommand,
                    timeout,
                    waitAck
                    // checksum 之後 verify 再用
            );


            // 4️⃣ 包裝成 ScriptLine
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

    /**
     * 根據指令內容決定是否等待 ACK
     *
     * 規則（目前版本）：
     * - flash  → 等 ACK
     * - verify → 等 ACK
     * - 其他   → 不等 ACK
     *
     * 說明：
     * - ACK 是「指令語意」的一部分
     * - 是否真的收到 ACK，由執行期（ScriptContext）判斷
     */

    /*
    private boolean decideWaitAck(String line) {
        String lower = line.toLowerCase();

        if (lower.startsWith("flash ")) {
            return true;
        }

        if (lower.startsWith("verify")) {
            return true;
        }

        return false;
    }

     */

    private boolean decideWaitAck(String line) {
        String lower = line.toLowerCase();

        // access port 模式：flash 不等任何回應
        return !lower.startsWith("flash ");
    }



}
