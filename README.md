# mcp-tuto

Multi-module Maven project (parent `mcp-tuto`, Spring Boot 4.2.0, Spring AI 2.1.0, Java 25).

| Module | Purpose | Port |
|---|---|---|
| `mcp-server` | MCP server (SSE transport, `/sse`) exposing the student tools (`StudentServiceTools`) | 8080 |
| `mcp-client` | MCP client + `GET /chat?question=...` querying Claude Haiku 5.5 (see `mcp-client/README.md`) | 8090 |

The root `pom.xml` centralizes the Java version, the Spring AI BOM and the module list.

## Commands

```
./mvnw clean package                      # build and test both modules
./mvnw -pl mcp-server spring-boot:run     # start the MCP server
./mvnw -pl mcp-client spring-boot:run     # start the client (CLAUDE_KEY required)
```

Start the server before the client. The old Gradle files were removed: the build is Maven only.
