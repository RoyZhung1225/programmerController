package org.example;

public final class FlashBlockRunner {

    enum State {
        SEND_FLASH,
        WAIT_FLASH_ACK,
        SEND_VERIFY,
        WAIT_VERIFY,
        DONE,
        FAILED
    }

    private final FlashBlock block;
    private final WriteQueue queue;

    private State state = State.SEND_FLASH;
    private int retryCount = 0;

    private static final int MAX_RETRY = 3;

    public FlashBlockRunner(FlashBlock block, WriteQueue queue) {
        this.block = block;
        this.queue = queue;
    }

    public void start() {
        step();
    }

    private void step() {
        switch (state) {
            case SEND_FLASH -> sendFlash();
            case SEND_VERIFY -> sendVerify();
            default -> {
                // WAIT / DONE / FAILED 不主動推進
            }
        }
    }

    private void sendFlash() {
        state = State.WAIT_FLASH_ACK;

        queue.submit(block.flashCommand(), new WriteCallback() {

            @Override
            public void onEvent(DeviceEvent event) {

                if (state != State.WAIT_FLASH_ACK) return;

                if (event instanceof DeviceEvent.Ack) {
                    state = State.SEND_VERIFY;
                    step();
                } else {
                    retry();
                }
            }

            @Override
            public void onTimeout() {
                if (state == State.WAIT_FLASH_ACK) {
                    retry();
                }
            }
        });
    }

    private void sendVerify() {
        state = State.WAIT_VERIFY;

        queue.submit(block.verifyCommand(), new WriteCallback() {

            @Override
            public void onEvent(DeviceEvent event) {

                if (state != State.WAIT_VERIFY) return;

                if (event instanceof DeviceEvent.Checksum cs
                        && cs.value() == block.expectedChecksum()) {
                    state = State.DONE;
                } else {
                    retry();
                }
            }

            @Override
            public void onTimeout() {
                if (state == State.WAIT_VERIFY) {
                    retry();
                }
            }
        });
    }

    private void retry() {
        retryCount++;

        if (retryCount > MAX_RETRY) {
            state = State.FAILED;
        } else {
            state = State.SEND_FLASH;
            step();
        }
    }

    public boolean isDone() {
        return state == State.DONE;
    }

    public boolean isFailed() {
        return state == State.FAILED;
    }
}
