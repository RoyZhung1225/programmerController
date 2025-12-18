package org.example;


public record CommandStep(
        String command,
        long timeoutMs,
        boolean waitAck   // ★ 每個 Step 自己決定
) implements ScriptStep {

    @Override
    public StepResult execute(ScriptContext ctx) throws Exception {

        ctx.send(command);

        // ★ 這一行是關鍵
        if (!waitAck) {
            return StepResult.OK;
        }

        boolean ok = ctx.waitResponse(timeoutMs);
        return ok ? StepResult.OK : StepResult.TIMEOUT;
    }
}
