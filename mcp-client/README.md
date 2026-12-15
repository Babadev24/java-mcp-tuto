# mcp-client

Spring AI client that asks questions to **Claude Haiku 5.5** (the cheapest model) and gives it access
to the tools exposed by the `mcp-server` module (students, grades, courses).

## Architecture

```
curl / browser --> ChatController (:8090) --> AIAgent --> Claude (Anthropic API)
                                                 |
                                                 +--> MCP tools --(SSE)--> mcp-server (:8080)
```

- `controller/ChatController`: REST endpoint `GET /chat?question=...`
- `service/AIAgent`: Spring AI `ChatClient` with a system prompt and the MCP tools (`ToolCallbackProvider`)

## Configuration (`src/main/resources/application.properties`)

| Property | Value | Purpose |
|---|---|---|
| `server.port` | `8090` | Client port (8080 is used by the MCP server) |
| `spring.ai.model.chat` | `anthropic` | Active LLM provider |
| `spring.ai.anthropic.api-key` | `${CLAUDE_KEY}` | API key read from the `CLAUDE_KEY` environment variable |
| `spring.ai.anthropic.chat.options.model` | `claude-haiku-5-5` | Model used |
| `spring.ai.mcp.client.type` | `SYNC` | Synchronous MCP client |
| `spring.ai.mcp.client.request-timeout` | `30s` | MCP request timeout |
| `spring.ai.mcp.client.sse.connections.student-server.url` | `http://localhost:8080` | MCP server base URL |
| `spring.ai.mcp.client.sse.connections.student-server.sse-endpoint` | `/sse` | MCP server SSE endpoint |

`student-server` is only a connection name; several connections can be declared.

## Run

From the repository root:

1. Start the MCP server (port 8080):
   ```
   ./mvnw -pl mcp-server spring-boot:run
   ```
2. Set the key, then start the client:
   ```powershell
   $env:CLAUDE_KEY = "sk-ant-..."
   ./mvnw -pl mcp-client spring-boot:run
   ```
   The MCP server must be started **before** the client, otherwise the SSE connection fails at startup.

## Use the API

```
curl "http://localhost:8090/chat?question=Which%20students%20exist%3F"
```

- `200`: Claude's answer as plain text
- `400`: blank question

## Troubleshooting

- `Could not resolve placeholder 'CLAUDE_KEY'`: the environment variable is not set.
- `Connection refused` at startup: the MCP server is not running on port 8080.
- `Port 8080 already in use`: check that `server.port=8090` is applied to the client.
