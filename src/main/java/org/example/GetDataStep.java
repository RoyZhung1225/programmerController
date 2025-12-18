package org.example;


public record GetDataStep(long timeoutMs) implements ScriptStep {

    @Override
    public StepResult execute(ScriptContext ctx) throws Exception {

        // 清空上一筆資料，避免誤判
        ctx.clearData();

        // 送出 get-data
        ctx.send("get-data");

        // 等待任意資料
        String data = ctx.waitForData(timeoutMs);

        return data != null
                ? StepResult.OK
                : StepResult.TIMEOUT;
    }
}
