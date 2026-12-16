package dev.ndione.mcpclient.config;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/** Turns the startup failure into a readable "APPLICATION FAILED TO START" report (no stack trace). */
public class MissingClaudeKeyFailureAnalyzer extends AbstractFailureAnalyzer<MissingClaudeKeyException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, MissingClaudeKeyException cause) {
        return new FailureAnalysis(
                "The Claude API key is mandatory but the CLAUDE_KEY environment variable is missing, empty or blank.",
                "Set the CLAUDE_KEY environment variable before starting the client, "
                        + "for example in PowerShell: $env:CLAUDE_KEY = \"sk-ant-...\"",
                cause);
    }
}
