package org.example;

import com.chenyo.tool.SerialPortToolkit;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

public class Main {

    public static Properties properties = new Properties();
    public static PortManager portManager = new PortManager();

    public static void main(String[] args) throws InterruptedException {
        Programmer programmer = new Programmer();
        programmer.open();
        Sender sender = new Sender();
        Reader reader = new Reader();

        while (true){

            reader.polling();
            if(properties.getPort() != null){
                sender.pollWrite(portManager.getConfigMap().get(properties.getPort()));
            }

            Thread.sleep(1);
        }
    }
}