package dev.ndione.mcpclient.config;

import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

/**
 * Fail-fast check: the Claude API key is mandatory, so the application stops at startup,
 * before any bean (MCP connections, Claude client) is created, if it is null, empty or blank.
 * Registered in {@code META-INF/spring.factories}; the key value is never logged.
 */
public class ClaudeKeyStartupCheck implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    static final String API_KEY_PROPERTY = "spring.ai.anthropic.api-key";

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        validate(event.getEnvironment());
    }

    static void validate(Environment environment) {
        String apiKey = environment.getProperty(API_KEY_PROPERTY);
        if (apiKey == null || apiKey.isBlank()) {
            throw new MissingClaudeKeyException();
        }
    }
}
