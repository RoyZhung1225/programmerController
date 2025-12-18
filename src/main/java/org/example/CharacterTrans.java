package org.example;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class CharacterTrans {


    private final byte[] data;

    public CharacterTrans(byte [] data) {
        this.data = data;
    }


    public boolean isPrintableASCII() {
        for (byte value : data) {
            int b = value & 0xFF;
            if (b < 0x20 || b > 0x7E) {
                return false;
            }
        }
        return true;
    }
    public boolean isValidBIG5() {
        int i = 0;

        while (i < data.length) {
            int b1 = data[i] & 0xFF;

            // ASCII
            if (b1 <= 0x7F) {
                i++;
                continue;
            }

            // Big5 double-byte lead
            if (b1 >= 0x81 && b1 <= 0xFE) {

                // 必須還有下一個 byte
                if (i + 1 >= data.length) {
                    return false;
                }

                int b2 = data[i + 1] & 0xFF;

                // Big5 trailing byte
                if ((b2 >= 0x40 && b2 <= 0x7E) ||
                        (b2 >= 0xA1 && b2 <= 0xFE)) {
                    i += 2;
                    continue;
                } else {
                    return false;
                }
            }

            // 其他情況都是非法
            return false;
        }

        return true;
    }


    public boolean isValidUTF8(){
        int need = 0;

        for (byte value : data) {
            int b = value & 0xFF;

            if (need == 0) {
                if (b <= 0x7F) {
                    // ASCII byte, nothing to do
                } else if (b >= 0xC2 && b <= 0xDF) {
                    need = 1;
                } else if (b >= 0xE0 && b <= 0xEF) {
                    need = 2;
                } else if (b >= 0xF0 && b <= 0xF4) {
                    need = 3;
                } else {
                    return false;
                }
            } else {
                if (b >= 0x80 && b <= 0xBF) {
                    need--;
                } else {
                    return false;
                }
            }
        }

        return need == 0;
    }

    public String normalizeKey() {

        if (isPrintableASCII()) {
            return new String(data, StandardCharsets.US_ASCII).trim();
        }

        if (isValidUTF8()) {
            String s = new String(data, StandardCharsets.UTF_8);

            // 移除不可顯示控制字元（保留 \r \n 可自行調整）
            s = s.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");

            return s.strip();
        }

        if (isValidBIG5()){
            return new String(data, Charset.forName("big5"));
        }

        return toHEX();
    }




    public String toHEX(){
        StringBuilder sb = new StringBuilder();
        for(byte b : data){
            sb.append(String.format("%02X ",b & 0xFF));
        }
        return sb.toString().trim();
    }
}
