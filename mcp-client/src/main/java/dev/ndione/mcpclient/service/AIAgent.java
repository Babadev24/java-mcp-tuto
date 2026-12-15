package dev.ndione.mcpclient.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class AIAgent {

    private final ChatClient chatClient;

    // ToolCallbackProvider supplies the agent with the tools exposed by the MCP servers.

    public AIAgent(ChatClient.Builder chatClientBuilder, ToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        You are a helpful student assistant. Use the available student tools when a question
                        requires student profiles, grades, or course information. Never invent student data.
                        """)
                .defaultTools(toolCallbackProvider)
                .build();
    }

    public String chat(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message must not be blank");
        }

        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }
}
