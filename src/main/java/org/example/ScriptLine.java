package org.example;

import lombok.Getter;

@Getter
public class ScriptLine {

    private final int lineNo;
    private final String rawLine;
    private final ScriptStep step;

    public ScriptLine(int lineNo, String rawLine, ScriptStep step) {
        this.lineNo = lineNo;
        this.rawLine = rawLine;
        this.step = step;
    }

}
