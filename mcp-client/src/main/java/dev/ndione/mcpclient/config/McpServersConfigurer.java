package dev.ndione.mcpclient.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.client.common.autoconfigure.properties.McpStdioClientProperties;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Resolves {@code ${NAME}} / {@code ${NAME:default}} placeholders in {@code mcp-servers.json} from the
 * environment before Spring AI reads it. MCP stdio servers only receive the variables listed in the
 * "env" block of their configuration, so this is how secrets such as the GitHub token are handed over
 * without ever being written in the file (which is committed to git).
 */
@Component
public class McpServersConfigurer implements BeanPostProcessor {

    static final String GITHUB_TOKEN = "GITHUB_PERSONAL_ACCESS_TOKEN";
    private static final Logger log = LoggerFactory.getLogger(McpServersConfigurer.class);

    private final Environment environment;

    public McpServersConfigurer(Environment environment) {
        this.environment = environment;
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (bean instanceof McpStdioClientProperties properties && properties.getServersConfiguration() != null) {
            properties.setServersConfiguration(resolve(properties.getServersConfiguration()));
            if (environment.getProperty(GITHUB_TOKEN, "").isBlank()) {
                log.warn("{} is not set: the 'github' MCP server will start but its calls will fail to authenticate.",
                        GITHUB_TOKEN);
            }
        }
        return bean;
    }

    Resource resolve(Resource original) {
        try {
            String json = new String(original.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String resolved = environment.resolvePlaceholders(json);
            return new ByteArrayResource(resolved.getBytes(StandardCharsets.UTF_8), original.getDescription());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + original.getDescription(), e);
        }
    }
}
