package org.example;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import static org.example.Main.portManager;

public class Reader {

    public void polling() {

        try {
            if (portManager.configMap.isEmpty()) {
                return;
            }

            for (Map.Entry<String, PortConfig> entry : portManager.configMap.entrySet()) {

                PortConfig config = entry.getValue();
                Future<Integer> f = config.getFutureRead();

                // ① 初始化（每個 port 自己的 buffer）
                if (f == null) {
                    config.getToolkit().onClearReadBuffer();
                    ByteBuffer buf = ByteBuffer.allocate(config.getBufferAllowCate());
                    config.setReadBuffer(buf);                  // ★ 存進 PortConfig
                    config.setFutureRead(config.getToolkit().read(buf));
                    continue;
                }

                if (!f.isDone()) {
                    continue;
                }

                int available = f.get();

                if (available <= 0) {
                    config.getToolkit().onClearReadBuffer();
                    config.getReadBuffer().clear();
                    config.setFutureRead(config.getToolkit().read(config.getReadBuffer()));
                    continue;
                }

                // ② 取資料
                ByteBuffer buf = config.getReadBuffer();
                byte[] data = new byte[available];
                buf.get(data);
                buf.clear();

                // ====== ★ 協議事件分派（只觸發一種） ======
                ScriptContext ctx = config.getScriptContext();
                if (ctx != null) {

                    // 1️⃣ ACK / NACK（單 byte）
                    for (byte b : data) {
                        var ack = ProtocolParser.parseAck(b);
                        if (ack.isPresent()) {
                            ctx.onAck(ack.get() == ProtocolParser.Ack.ACK);
                            gotoNextRead(config);
                            continue;
                        }
                    }

                    // 2️⃣ checksum（verify）
                    var checksum = ProtocolParser.extractChecksum(data);
                    if (checksum.isPresent()) {
                        ctx.onChecksum(checksum.get());
                        gotoNextRead(config);
                        continue;
                    }

                    // 3️⃣ 純文字資料
                    String text = new String(data, StandardCharsets.UTF_8).trim();
                    if (!text.isEmpty()) {
                        ctx.onData(text);
                    }
                }
                // ==========================================

                // ③ GUI / log
                readData(data, config);

                // ④ 下一輪 read
                gotoNextRead(config);
            }

        } catch (ExecutionException e) {
            System.err.println("EXE");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("INT");
        }
    }

    private void gotoNextRead(PortConfig config) {
        config.getToolkit().onClearReadBuffer();
        config.setFutureRead(config.getToolkit().read(config.getReadBuffer()));
    }

    public void readData(byte[] bytes, PortConfig config) {
        var cT = new org.example.CharacterTrans(bytes);

        System.out.println(Arrays.toString(bytes));
        if (config.isNormalized()) {
            System.out.print(cT.normalizeKey());
        } else {
            System.out.print(cT.toHEX());
        }
    }
}
