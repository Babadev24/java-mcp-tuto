package dev.ndione.mcpstdio;

import dev.ndione.mcpstdio.service.GradeUtilityTools;
import dev.ndione.mcpstdio.service.StudentReportTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class McpStdioApplication {

    @Bean
    ToolCallbackProvider gradeToolCallbacks(GradeUtilityTools gradeUtilityTools,
                                         StudentReportTools studentReportTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(gradeUtilityTools, studentReportTools)
                .build();
    }

    public static void main(String[] args) {
        SpringApplication.run(McpStdioApplication.class, args);
    }

}
