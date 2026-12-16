package dev.ndione.mcpclient.controller;

import dev.ndione.mcpclient.service.AIAgent;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping
public class ChatController {

    private final AIAgent aiAgent;
    private final ToolCallbackProvider toolCallbackProvider;

    public ChatController(AIAgent aiAgent, ToolCallbackProvider toolCallbackProvider) {
        this.aiAgent = aiAgent;
        this.toolCallbackProvider = toolCallbackProvider;
    }

    @GetMapping("/chat")
    public ResponseEntity<String> chat(@RequestParam String question) {
        try {
            return ResponseEntity.ok(aiAgent.chat(question));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    /** Lists the tools discovered on all connected MCP servers (SSE and stdio). */
    @GetMapping("/tools")
    public List<String> tools() {
        return Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .map(ToolCallback::getToolDefinition)
                .map(definition -> definition.name() + " - " + definition.description())
                .toList();
    }
}
