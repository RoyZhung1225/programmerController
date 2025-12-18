package org.example;

public interface ScriptStep {
    StepResult execute(ScriptContext ctx) throws Exception;
}

