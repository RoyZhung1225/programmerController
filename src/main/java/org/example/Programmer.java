package org.example;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.example.Main.portManager;
import static org.example.Main.properties;

public class Programmer {

    public void open() {

        properties.setPort("COM19");
        properties.setBaud(9600);
        properties.setAllowCate(1024);
        portManager.open(properties.getPort());

        try {
            ScriptParser parser = new ScriptParser();
            parser.setAccessMode(true);
            List<ScriptLine> steps =
                    parser.parse(Path.of("burn.script"));

            ScriptContext ctx =
                    new ScriptContext(
                            portManager
                                    .getConfigMap()
                                    .get(properties.getPort())
                                    .getToolkit()
                    );

            // ★★★ 關鍵在這裡 ★★★
            // access port 不會回 ACK
            ctx.setWaitAck(false);

            ScriptRunner runner = new ScriptRunner();

            runner.run(steps, ctx);

            System.out.println("Script finished successfully");

        } catch (ScriptExecutionException e) {
            System.err.println(
                    "❌ Script failed at line " + e.getLineNo() +
                            "\nCommand: " + e.getRawLine() +
                            "\nReason : " + e.getMessage()
            );
        } catch (IOException e) {
            System.err.println("IOE");
        }
    }
}
