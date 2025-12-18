package org.example;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.example.Main.properties;

public class PortManager {
    @Getter
    Map<String, PortConfig> configMap = new LinkedHashMap<>();

    public PortManager() {
    }

    public void open(String portName) {

        if (configMap.containsKey(portName)) {
            return;
        }

        PortConfig config = new PortConfig();
        config.getToolkit().setSerialPort(portName);

        if (config.getToolkit().findPort(portName) == null) {

            System.out.println("Port does not exist!");
            return;

        } /* 如果port已被開啟 */
        if (!config.getToolkit().onConnect()) {
            return;
        }

        config.setBaudRate(properties.getBaud());
        config.setBufferAllowCate(properties.getAllowCate());
        config.setAutoReply(properties.isAutoReply());

        System.out.println(portName + "is open");
        configMap.put(portName, config);
    }

    /**
     * * @param portName 要關閉的port
     */

    public void close(String portName) {
        PortConfig config = configMap.get(portName);
        if (config == null) {
            System.err.println(portName + "先前已關閉!");
            return;
        }

        // 清除 script context（非常重要）
        config.setScriptContext(null);

        if (config.getFutureRead() == null || config.getFutureWrite() == null) {
            System.out.println("沒有待解決的任務");
        } else {
            config.getFutureWrite().cancel(true);
            config.getFutureRead().cancel(true);
        }

        config.getToolkit().onDisconnect();
        System.err.println(portName + "已關閉!");
        configMap.remove(portName);
    }


}