package dev.ndione.mcptuto;

import dev.ndione.mcptuto.service.StudentServiceTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class McpTutoApplication {

    @Bean
    ToolCallbackProvider studentTools(StudentServiceTools studentServiceTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(studentServiceTools)
                .build();
    }

    public static void main(String[] args) {
        SpringApplication.run(McpTutoApplication.class, args);
    }

}
