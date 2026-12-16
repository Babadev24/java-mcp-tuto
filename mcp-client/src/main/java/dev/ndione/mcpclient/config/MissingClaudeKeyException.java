package dev.ndione.mcpclient.config;

/** Thrown at startup when the mandatory CLAUDE_KEY environment variable is missing or blank. */
public class MissingClaudeKeyException extends RuntimeException {

    public MissingClaudeKeyException() {
        super("CLAUDE_KEY is missing or blank");
    }
}
