package org.example;

import java.util.Optional;

public final class ProtocolParser {

    private ProtocolParser() {}

    public enum Ack {
        ACK,
        NACK
    }

    /**
     * 解析單一 byte 是否為 ACK / NACK
     */
    public static Optional<Ack> parseAck(byte b) {
        return switch (b & 0xFF) {
            case 0x05 -> Optional.of(Ack.ACK);
            case 0x06 -> Optional.of(Ack.NACK);
            default   -> Optional.empty();
        };
    }

    /**
     * 從裝置回應中擷取 checksum
     *
     * 規則：
     * - checksum 為單一 byte
     * - 不可為 ACK / NACK
     * - 回傳第一個符合條件的 byte
     */
    public static Optional<Integer> extractChecksum(byte[] data) {
        if (data == null) {
            return Optional.empty();
        }

        for (byte b : data) {
            int value = b & 0xFF;

            // 排除 ACK / NACK
            if (value == 0x05 || value == 0x06) {
                continue;
            }

            // 第一個非 ACK/NACK byte 視為 checksum
            return Optional.of(value);
        }

        return Optional.empty();
    }
}
