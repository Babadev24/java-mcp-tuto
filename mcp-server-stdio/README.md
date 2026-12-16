# mcp-server-stdio

MCP server using the **stdio** transport (`spring-ai-starter-mcp-server`, no web server). It is not started by hand:
the `mcp-client` module launches the jar as a subprocess and talks to it over stdin/stdout.
Being local, it can read and write files, which is what the SSE server does not do.

## Tools

`service/GradeUtilityTools`

| Tool | Input | Output |
|---|---|---|
| `calculate_average` | `scores`: list of integers 0-100 | average rounded to 2 decimals |
| `score_to_letter_grade` | `score`: integer 0-100 | `A` (>=90), `B` (>=80), `C` (>=70), `D` (>=60), `F` |

`service/StudentReportTools` (the student data comes from the SSE `mcp-server`: the LLM passes it in as arguments)

| Tool | Input | Output |
|---|---|---|
| `generate_report_card` | `studentId`, `studentName`, `program`, `year`, `grades[]` (`courseCode`, `courseName`, `score`) | writes `reports/report-<ID>.md` (course table with letters, average, overall letter, mention); returns path, average, letter, mention and content |
| `export_grades_csv` | `studentId`, `grades[]` | writes `exports/<ID>-grades.csv`; returns the path |
| `import_grades_csv` | `fileName` (in `imports/`) | the parsed `grades[]` (quoted fields supported, scores validated) |
| `rank_students` | `students[]` (`studentId`, `name`, `scores[]`) | ranking by average (ties share a rank) + statistics: count, mean, median, standard deviation, min, max |
| `list_generated_files` | none | files present in `reports/`, `exports/`, `imports/` |

Mentions: >=90 Excellent, >=80 Very good, >=70 Good, >=60 Satisfactory, otherwise Insufficient.

## Workspace and security

Files live in `mcp.stdio.workdir` (default `./workspace`; the client passes `--mcp.stdio.workdir=${STDIO_WORKDIR:../workspace}`,
i.e. `workspace/` at the repository root). `WorkspaceFiles` only accepts file names made of letters, digits, `.`, `_` and `-`,
so a tool call cannot escape the workspace (`../x.csv` or `a/b.csv` are rejected). Generated `reports/` and `exports/` are
git-ignored; `workspace/imports/S2001-grades.csv` is a sample to try the import.

## Configuration (`application.properties`)

- `spring.ai.mcp.server.stdio=true`: enable the stdio transport
- `spring.main.web-application-type=none`, `spring.main.banner-mode=off`, `logging.threshold.console=OFF`:
  stdout is the protocol channel, so nothing else may be printed to it. Logs go to `mcp-server-stdio.log`.
- `mcp.stdio.workdir`: workspace folder (see above)

## Build and manual test

```
./mvnw -pl mcp-server-stdio package
```

The jar is `mcp-server-stdio/target/mcp-server-stdio-0.0.1-SNAPSHOT.jar`. To talk to it by hand, pipe JSON-RPC
messages (one per line) into `java -jar <jar>`: `initialize`, then `notifications/initialized`, then `tools/list`
or `tools/call`. Keep stdin open a few seconds, the server exits when it closes.
