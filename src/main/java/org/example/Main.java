package org.example;

import com.chenyo.tool.SerialPortToolkit;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class Main {



    public static void main(String[] args) {
        SerialPortToolkit toolkit = new SerialPortToolkit();
        toolkit.setSerialPort("COM19");
        toolkit.setBaudRate(9600);
        toolkit.onConnect();
        try {

            ScriptParser parser = new ScriptParser();
            List<ScriptLine> steps = parser.parse(Path.of("burn.script"));
            ScriptContext ctx = new ScriptContext(toolkit);
            ScriptRunner runner = new ScriptRunner();

            try {
                runner.run(steps, ctx);
                System.out.println("Script finished successfully");
            } catch (ScriptExecutionException e) {
                System.err.println(
                        "❌ Script failed at line " + e.getLineNo() +
                                "\nCommand: " + e.getRawLine() +
                                "\nReason : " + e.getMessage()
                );
            }finally {
                // ⚠️ 唯一允許呼叫 close() 的地方
                toolkit.close();
            }


        }catch (IOException e){
            System.err.println("IOE");
        }

    }
}