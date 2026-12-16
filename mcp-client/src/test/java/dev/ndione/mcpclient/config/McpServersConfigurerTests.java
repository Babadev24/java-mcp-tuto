package dev.ndione.mcpclient.config;

import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.client.common.autoconfigure.properties.McpStdioClientProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpServersConfigurerTests {

    private McpStdioClientProperties load(MockEnvironment env) {
        McpStdioClientProperties properties = new McpStdioClientProperties();
        properties.setServersConfiguration(new ClassPathResource("mcp-servers.json"));
        new McpServersConfigurer(env).postProcessBeforeInitialization(properties, "mcpStdioClientProperties");
        return properties;
    }

    @Test
    void loadsGithubAndFilesystemServersWithTokenFromEnvironment() {
        var servers = load(new MockEnvironment().withProperty("GITHUB_PERSONAL_ACCESS_TOKEN", "ghp_test"))
                .toServerParameters();

        assertEquals(2, servers.size());
        var github = servers.get("github");
        assertEquals("docker", github.getCommand());
        assertEquals("ghp_test", github.getEnv().get("GITHUB_PERSONAL_ACCESS_TOKEN"));
        assertEquals("1", github.getEnv().get("GITHUB_READ_ONLY")); // read-only unless overridden
        assertTrue(github.getArgs().contains("ghcr.io/github/github-mcp-server"));

        var filesystem = servers.get("filesystem");
        assertEquals(List.of("/c", "npx", "-y", "@modelcontextprotocol/server-filesystem", "../workspace"),
                filesystem.getArgs());
    }

    @Test
    void overridesDefaultsFromEnvironmentAndLeavesNoPlaceholder() {
        var servers = load(new MockEnvironment()
                .withProperty("GITHUB_READ_ONLY", "0")
                .withProperty("STDIO_WORKDIR", "/data/ws")).toServerParameters();

        assertEquals("0", servers.get("github").getEnv().get("GITHUB_READ_ONLY"));
        assertEquals("", servers.get("github").getEnv().get("GITHUB_PERSONAL_ACCESS_TOKEN"));
        assertEquals("/data/ws", servers.get("filesystem").getArgs().getLast());
    }
}
