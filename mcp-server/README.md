# mcp-server

MCP server (Spring AI `spring-ai-starter-mcp-server-webmvc`, SSE transport) on port 8080 by default.
It exposes the tools of `service/StudentServiceTools` (student profiles, grades, courses).

- SSE endpoint: `http://localhost:8080/sse`
- Run: `./mvnw -pl mcp-server spring-boot:run` (from the repository root)
- Consumed by the `mcp-client` module
