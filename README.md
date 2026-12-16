# mcp-tuto

Multi-module Maven project (parent `mcp-tuto`, Spring Boot 4.2.0, Spring AI 2.1.0, Java 25).

| Module | Purpose | Transport | Port |
|---|---|---|---|
| `mcp-server` | Student tools (`StudentServiceTools`: profile, grades, courses) | SSE (`/sse`) | 8080 |
| `mcp-server-stdio` | Grade tools (`GradeUtilityTools`, `StudentReportTools`: average, letter grade, report cards, CSV import/export, ranking); see `mcp-server-stdio/README.md` | stdio (spawned by the client) | none |
| `mcp-client` | MCP client + `GET /chat?question=...` and `GET /tools`, querying Claude Haiku 5.5; also plugs in the existing `github` and `filesystem` MCP servers via `mcp-servers.json` (see `mcp-client/README.md`) | SSE + stdio | 8090 |

The root `pom.xml` centralizes the Java version, the Spring AI BOM and the module list.

## Commands

```
./mvnw clean package                      # build and test all modules (also builds the stdio server jar)
./mvnw -pl mcp-server spring-boot:run     # start the SSE MCP server
./mvnw -pl mcp-client spring-boot:run     # start the client (CLAUDE_KEY required)
```

Build once, then start the SSE server before the client. The stdio server needs no manual start.
Examples of requests that exercise the tools are in `mcp-client/examples/`.
The old Gradle files were removed: the build is Maven only.
