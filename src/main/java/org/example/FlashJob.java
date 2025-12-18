package org.example;

import java.util.Iterator;
import java.util.List;

public final class FlashJob {

    private final Iterator<FlashBlock> blocks;
    private final WriteQueue queue;

    public FlashJob(List<FlashBlock> blocks, WriteQueue queue) {
        this.blocks = blocks.iterator();
        this.queue = queue;
    }

    public void start() {
        runNext();
    }

    private void runNext() {
        if (!blocks.hasNext()) return;

        FlashBlockRunner runner =
                new FlashBlockRunner(blocks.next(), queue);

        runner.start();

        // 實務上這裡會用 listener / Future / callback
        // 來等 runner.isDone() 再 runNext()
    }
}
