package org.example;

/**
 * DelayStep
 *
 * 職責：
 * - 單純暫停指定時間
 * - 不與 SerialPortToolkit 互動
 * - 不等待 ACK / response
 */
public record DelayStep(long delayMs) implements ScriptStep {

    @Override
    public StepResult execute(ScriptContext ctx) {

        try {
            Thread.sleep(delayMs);
            return StepResult.OK;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return StepResult.TIMEOUT;
        }
    }
}

