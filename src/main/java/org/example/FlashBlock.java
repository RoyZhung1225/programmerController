package org.example;

/**
 * 一個 flash 區塊的完整描述
 *
 * 這個 class 是 immutable data
 * 不包含任何狀態或流程邏輯
 */
public record FlashBlock(
        int address,
        String encodedData,
        int expectedChecksum
) {

    /**
     * 產生 flash 指令
     *
     * ⚠️ 注意：
     * - flash 指令本身不包含 checksum 驗證
     * - 成功與否由 verify 決定
     */
    public String flashCommand() {
        return "flash " + address + " " + encodedData;
    }

    /**
     * 產生 verify 指令
     *
     * verify 才會回傳 checksum
     */
    public String verifyCommand() {
        return "verify " + address;
    }
}

