package org.example;


/**
 * VerifyStep
 *
 * 行為：
 * 1. 送出 verify 指令
 * 2. 等待 ACK
 * 3. 再等待 checksum
 */
public record VerifyStep(
        String command,
        long timeoutMs,
        int expectedChecksum
) implements ScriptStep {

    @Override
    public StepResult execute(ScriptContext ctx) throws Exception {

        // 1️⃣ 送出 verify 指令
        ctx.send(command);

        // 2️⃣ 等 ACK（表示開始 verify）
        boolean ackOk = ctx.waitForAck(timeoutMs);
        if (!ackOk) {
            return StepResult.TIMEOUT;
        }

        // 3️⃣ 等 checksum
        Integer actual = ctx.waitForChecksum(timeoutMs);
        if (actual == null) {
            return StepResult.TIMEOUT;
        }

        // 4️⃣ 比對 checksum
        if (actual != expectedChecksum) {
            throw new IllegalStateException(
                    String.format(
                            "Checksum mismatch: expected 0x%02X but got 0x%02X",
                            expectedChecksum,
                            actual
                    )
            );
        }

        return StepResult.OK;
    }
}
