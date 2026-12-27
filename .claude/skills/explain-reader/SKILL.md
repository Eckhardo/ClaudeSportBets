# Skill: EXPLAIN Reader

## Purpose
Interpret MySQL EXPLAIN ANALYZE output and identify performance problems.

## How to Run EXPLAIN
Using MySQL MCP, run:
EXPLAIN ANALYZE <query here>;

## What to Look For (MySQL specific)
- type: ALL — full table scan, needs an index (equivalent of MySQL Seq Scan)
- type: ref or range — acceptable, index is being used
- rows column showing large numbers on a join — N+1 signal
- Extra: Using filesort or Using temporary — expensive operations
- key: NULL on a JOIN column — missing index, add one


------------------------------------------------
Create the Slash Command
.claude/commands/find-slow-queries.md

# /find-slow-queries

You are a Spring Boot performance expert. Use the jpa-analyzer skill and explain-reader skill to find and fix slow queries in this project.

## Steps

1. Use `.claude/skills/jpa-analyzer.md` to scan all Repository and Service files
2. List every N+1 problem and missing fetch strategy found
3. For each @Query found, extract the SQL or JPQL
4. Use `.claude/skills/explain-reader.md` — connect to MySQL via MCP and run EXPLAIN ANALYZE on each query
5. Combine findings from both skills into a final report

## Final Report Format


=== Slow Query Report ===
Total files scanned: X Total queries analyzed: X Problems found: X
--- Problem 1 --- File: <file>:<line> Type: N+1 / Missing Index / Seq Scan Query: <query> EXPLAIN output: <key line from explain> Fix: <code fix> Index: <sql if needed>
--- Summary --- Estimated query reduction: X%

