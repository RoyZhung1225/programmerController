package org.example;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.example.Main.portManager;
import static org.example.Main.properties;

public class Sender {

    // === 你原本的底層 sender，不用改 ===
    public void sender(byte[] bytes) {
        try {
            PortConfig config = portManager.getConfigMap().get(properties.getPort());

            // ★ 只排隊，不寫
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            config.getWriteQueue().offer(buffer);

            System.out.println("enqueue write");

        } catch (NullPointerException e) {
            System.err.println("port err");
        }
    }

    public void pollWrite() {

        if(portManager.getConfigMap().get(properties.getPort()) == null){
            return;
        }
        PortConfig config = portManager.getConfigMap().get(properties.getPort());


        // ① 有 write 還在跑 → 不動
        if (config.getFutureWrite() != null &&
                !config.getFutureWrite().isDone()) {
            return;
        }

        // ② 前一筆完成 → 清狀態
        if (config.getFutureWrite() != null &&
                config.getFutureWrite().isDone()) {
            config.setFutureWrite(null);
        }

        // ③ 沒資料 → 不動
        if (config.getWriteQueue().isEmpty()) {
            return;
        }

        // ④ 送下一筆
        ByteBuffer buf = config.getWriteQueue().poll();
        config.setFutureWrite(config.getToolkit().write(buf));

        System.out.println("polling write");
    }


}
