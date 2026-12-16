# Calling the MCP tools through the client

Prerequisites: `mcp-server` running on 8080, `mcp-server-stdio` built (`./mvnw -pl mcp-server-stdio package`),
`CLAUDE_KEY` set, client running on 8090. The same requests are in `requests.http` (IntelliJ / VS Code REST Client).

```
# Discover the tools (SSE: get_student_*, stdio: calculate_average, score_to_letter_grade)
curl "http://localhost:8090/tools"

# SSE tools
curl -G "http://localhost:8090/chat" --data-urlencode "question=Give me the profile of student S1001"
curl -G "http://localhost:8090/chat" --data-urlencode "question=What are the grades of student S1002?"
curl -G "http://localhost:8090/chat" --data-urlencode "question=Which courses is S1003 enrolled in?"

# stdio tools
curl -G "http://localhost:8090/chat" --data-urlencode "question=What is the average of 92, 85 and 88?"
curl -G "http://localhost:8090/chat" --data-urlencode "question=Which letter grade is a score of 87?"

# Both transports in a single question
curl -G "http://localhost:8090/chat" --data-urlencode "question=Fetch the grades of S1001, compute their average and the matching letter grade"
```

Expected for the last one: Claude calls `get_student_grades` (SSE, S1001 = 92, 85, 88), then `calculate_average`
(stdio, 88.33) and `score_to_letter_grade` (stdio, B), and answers with the three results.

## Student data and report cards (stdio server)

Files are read/written in the workspace folder (`workspace/` at the repository root by default, `STDIO_WORKDIR` to change it):
`reports/` (report cards), `exports/` (CSV exports), `imports/` (CSV to import, `S2001-grades.csv` is provided).

```
# Report card: grades from SSE, file written by stdio -> workspace/reports/report-S1001.md
curl -G "http://localhost:8090/chat" --data-urlencode "question=Generate the report card of student S1001"

# CSV export / import
curl -G "http://localhost:8090/chat" --data-urlencode "question=Export the grades of S1002 to a CSV file"
curl -G "http://localhost:8090/chat" --data-urlencode "question=Import the file S2001-grades.csv and tell me the average and letter grade"

# Ranking and class statistics
curl -G "http://localhost:8090/chat" --data-urlencode "question=Rank S1001, S1002 and S1003 by average and give the class statistics"

# Full scenario
curl -G "http://localhost:8090/chat" --data-urlencode "question=For S1001, S1002 and S1003, rank them by average and generate a report card for each"
```

Expected for the report card of S1001: Claude calls `get_student_profile` and `get_student_grades` (SSE), then
`generate_report_card` (stdio) with average 88.33, letter B, mention "Very good".
