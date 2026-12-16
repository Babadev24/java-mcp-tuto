package dev.ndione.mcpclient.config;

import dev.ndione.mcpclient.McpClientApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClaudeKeyStartupCheckTests {

    @Test
    void rejectsNullEmptyAndBlankKeys() {
        assertThrows(MissingClaudeKeyException.class, () -> ClaudeKeyStartupCheck.validate(new MockEnvironment()));
        assertThrows(MissingClaudeKeyException.class, () -> ClaudeKeyStartupCheck.validate(envWithKey("")));
        assertThrows(MissingClaudeKeyException.class, () -> ClaudeKeyStartupCheck.validate(envWithKey("   ")));
    }

    @Test
    void acceptsANonBlankKey() {
        assertDoesNotThrow(() -> ClaudeKeyStartupCheck.validate(envWithKey("sk-ant-test")));
    }

    @Test
    void applicationStopsAtStartupWhenKeyIsBlank() {
        // The check runs before any bean exists, so neither the MCP servers nor Claude are needed.
        // Command-line arguments have the highest precedence: they override application.properties
        // and a CLAUDE_KEY environment variable that may be set on the machine running the tests.
        Throwable failure = assertThrows(Throwable.class, () ->
                new SpringApplicationBuilder(McpClientApplication.class)
                        .run("--spring.ai.anthropic.api-key=",
                                "--spring.main.web-application-type=none",
                                "--spring.ai.mcp.client.enabled=false"));
        Throwable root = failure;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        assertInstanceOf(MissingClaudeKeyException.class, root);
    }

    private static MockEnvironment envWithKey(String key) {
        return new MockEnvironment().withProperty(ClaudeKeyStartupCheck.API_KEY_PROPERTY, key);
    }
}
