# mcp-client

Spring AI client that asks questions to **Claude Haiku 5.5** (the cheapest model) and gives it access
to the tools of four MCP servers:

- `mcp-server` (SSE): student profiles, grades, courses
- `mcp-server-stdio` (stdio): grade calculations, report card generation, CSV import/export, student ranking
- `github` (stdio, existing server, official Docker image): read-only access to GitHub repositories, issues, pull requests, code search
- `filesystem` (stdio, existing server, `npx`): read/write files restricted to the `workspace/` folder

## Architecture

```
curl / browser --> ChatController (:8090) --> AIAgent --> Claude (Anthropic API)
                                                 |
                                                 +--> MCP tools --(SSE)----> mcp-server (:8080)
                                                 |
                                                 +--> MCP tools --(stdio)--> mcp-server-stdio (subprocess)
                                                 |
                                                 +--> MCP tools --(stdio)--> github (docker) and filesystem (npx), from mcp-servers.json
```

- `controller/ChatController`: `GET /chat?question=...` (ask Claude) and `GET /tools` (list discovered MCP tools)
- `service/AIAgent`: Spring AI `ChatClient` with a system prompt and the MCP tools (`ToolCallbackProvider`)

## Configuration (`src/main/resources/application.properties`)

| Property | Value | Purpose |
|---|---|---|
| `server.port` | `8090` | Client port (8080 is used by the SSE MCP server) |
| `spring.ai.model.chat` | `anthropic` | Active LLM provider |
| `spring.ai.anthropic.api-key` | `${CLAUDE_KEY:}` | API key read from the `CLAUDE_KEY` environment variable. **Mandatory**: see "Startup check" below |
| `spring.ai.anthropic.chat.options.model` | `claude-haiku-5-5` | Model used |
| `spring.ai.mcp.client.type` | `SYNC` | Synchronous MCP client |
| `spring.ai.mcp.client.request-timeout` | `60s` | MCP request timeout (the first start of the GitHub image / npx package can be slow) |
| `spring.ai.mcp.client.sse.connections.student-server.url` | `http://localhost:8080` | SSE server base URL |
| `spring.ai.mcp.client.sse.connections.student-server.sse-endpoint` | `/sse` | SSE server endpoint |
| `spring.ai.mcp.client.stdio.connections.grade-utilities.command` | `java` | Command that launches the stdio server |
| `spring.ai.mcp.client.stdio.connections.grade-utilities.args` | `-jar,${STDIO_SERVER_JAR:...},--mcp.stdio.workdir=${STDIO_WORKDIR:../workspace}` | Jar of the stdio server (default `../mcp-server-stdio/target/mcp-server-stdio-0.0.1-SNAPSHOT.jar`, relative to `mcp-client/`) and its workspace folder (default `workspace/` at the repository root) |

| `spring.ai.mcp.client.stdio.servers-configuration` | `classpath:mcp-servers.json` | File describing the existing MCP servers (`github`, `filesystem`), see below |

`student-server` and `grade-utilities` are only connection names; several connections of each type can be declared.
With stdio there is nothing to start by hand: the client spawns the server process itself, so `java` must be on the `PATH`
and the jar must be built beforehand.

## Run

From the repository root:

1. Build everything (this produces the stdio server jar the client launches):
   ```
   ./mvnw -DskipTests package
   ```
2. Start the SSE MCP server (port 8080):
   ```
   ./mvnw -pl mcp-server spring-boot:run
   ```
3. Set the key, then start the client:
   ```powershell
   $env:CLAUDE_KEY = "sk-ant-..."
   ./mvnw -pl mcp-client spring-boot:run
   ```
   The SSE server must be started **before** the client, otherwise the connection fails at startup.

## Existing MCP servers: `mcp-servers.json`

`src/main/resources/mcp-servers.json` uses the standard `mcpServers` format (the same as Claude Desktop) to plug
ready-made MCP servers into the client, with no code:

| Server | Launched with | Tools | Prerequisite |
|---|---|---|---|
| `github` | `docker run -i --rm ghcr.io/github/github-mcp-server` (official image) | `get_me`, `search_repositories`, `search_code`, `get_file_contents`, `list_issues`, `list_pull_requests`, `list_commits`, ... (27 tools in read-only mode) | Docker running, `GITHUB_PERSONAL_ACCESS_TOKEN` |
| `filesystem` | `cmd /c npx -y @modelcontextprotocol/server-filesystem ../workspace` | `read_file`, `write_file`, `edit_file`, `list_directory`, `search_files`, `directory_tree`, ... | Node.js (`npx`) |

- **Secrets stay out of the file.** An MCP stdio server only receives the variables listed in its `env` block, so
  `McpServersConfigurer` resolves `${NAME}` / `${NAME:default}` placeholders from the environment before Spring AI reads the
  file. The token is therefore written as `"GITHUB_PERSONAL_ACCESS_TOKEN": "${GITHUB_PERSONAL_ACCESS_TOKEN:}"`.
  A warning is logged at startup if the token is empty (the server starts, but its calls fail to authenticate).
- **GitHub is read-only by default** (`GITHUB_READ_ONLY` defaults to `1`: no tool can create issues, push or merge).
  Set `GITHUB_READ_ONLY=0` to allow writes, and use a fine-grained token limited to the repositories you need.
- **The filesystem server is confined to `workspace/`** (`STDIO_WORKDIR`), the same folder as the report cards of
  `mcp-server-stdio`, so Claude can read and edit what the stdio server generated. It can write there: this is the one
  server that changes files.
- On Linux/macOS, replace the `filesystem` command by `npx` with args `-y @modelcontextprotocol/server-filesystem ...`
  (`cmd /c` is needed on Windows because `npx` is a `.cmd` script).
- Add another existing server by adding an entry under `mcpServers` (command, args, optional env).
- These servers are started by the client: a missing Docker or Node.js makes the startup fail, like an unreachable SSE server.

```powershell
$env:GITHUB_PERSONAL_ACCESS_TOKEN = "github_pat_..."
$env:CLAUDE_KEY = "sk-ant-..."
./mvnw -pl mcp-client spring-boot:run
```

## Startup check: CLAUDE_KEY is mandatory

`config/ClaudeKeyStartupCheck` (registered in `META-INF/spring.factories`) runs as soon as the environment is prepared,
**before any bean is created**. If `CLAUDE_KEY` is not set, empty or blank, the application stops immediately with exit
code 1 and a readable report (`MissingClaudeKeyFailureAnalyzer`), without trying to reach the MCP servers or Claude:

```
APPLICATION FAILED TO START

Description:
The Claude API key is mandatory but the CLAUDE_KEY environment variable is missing, empty or blank.

Action:
Set the CLAUDE_KEY environment variable before starting the client, for example in PowerShell: $env:CLAUDE_KEY = "sk-ant-..."
```

The key itself is never logged. The check only tests presence, not validity: a wrong key fails at the first `/chat` call.

## Examples: calling the tools through the client

Ready-to-run requests: [`examples/requests.http`](examples/requests.http) (IntelliJ / VS Code REST Client)
and [`examples/curl-examples.md`](examples/curl-examples.md).

```
# Which tools did the client discover?
curl "http://localhost:8090/tools"

# SSE tool (mcp-server)
curl -G "http://localhost:8090/chat" --data-urlencode "question=What are the grades of student S1002?"

# stdio tool (mcp-server-stdio)
curl -G "http://localhost:8090/chat" --data-urlencode "question=What is the average of 92, 85 and 88?"

# Both transports in one question
curl -G "http://localhost:8090/chat" --data-urlencode "question=Fetch the grades of S1001, compute their average and the matching letter grade"
```

`/chat` returns `200` with Claude's answer as plain text, or `400` for a blank question.
`/tools` returns a JSON array of `name - description` for every tool of both servers.

## Tests

`McpClientApplicationTests` loads the context with the MCP client disabled, a dummy API key and a stubbed
`ToolCallbackProvider`, so it needs neither the SSE server, the stdio jar nor a real `CLAUDE_KEY`.

## Troubleshooting

- `APPLICATION FAILED TO START ... CLAUDE_KEY is missing`: the environment variable is not set (or blank).
- `Connection refused` at startup: the SSE MCP server is not running on port 8080.
- Startup fails on the stdio connection (`Cannot run program` / `Unable to access jarfile`): run
  `./mvnw -pl mcp-server-stdio package`, check `java` is on the `PATH`, or set `STDIO_SERVER_JAR` to the jar's path.
- `Port 8080 already in use`: check that `server.port=8090` is applied to the client.
