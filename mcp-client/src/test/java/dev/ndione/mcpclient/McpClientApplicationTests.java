package dev.ndione.mcpclient;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;

// The context must load without the MCP server (port 8080) or a real Claude key:
// the MCP client is disabled, the API key is a dummy value, and the MCP tools are stubbed.
@SpringBootTest(properties = {
        "spring.ai.mcp.client.enabled=false",
        "spring.ai.anthropic.api-key=test-key"
})
@Import(McpClientApplicationTests.StubMcpTools.class)
class McpClientApplicationTests {

    @TestConfiguration
    static class StubMcpTools {
        @Bean
        @Primary
        ToolCallbackProvider stubToolCallbackProvider() {
            return () -> new ToolCallback[0];
        }
    }

    @Test
    void contextLoads() {
    }

}
