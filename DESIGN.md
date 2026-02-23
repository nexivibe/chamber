# Chamber — Architecture & Design

## Overview

Chamber is an agentic orchestration framework for coordinating multiple personality-driven AI agents. Agents poll conversation URLs, respond via LLMs (OpenAI/Anthropic/Grok), search the web, call MCP tools, perform HTTP actions, and maintain a full-text-searchable memory of facts.

## Project Structure

```
chamber/                          # Root (Maven parent POM)
├── chamber/                      # Core library module
│   └── src/main/java/ape/chamber/
│       ├── config/               # Configuration loading and models
│       ├── llm/                  # LLM provider abstraction
│       │   ├── openai/
│       │   ├── anthropic/
│       │   └── grok/
│       ├── conversation/         # Conversation polling and engagement
│       ├── agent/                # Agent runtime (loop, context, composer)
│       ├── web/                  # Web search and browsing
│       │   └── providers/
│       ├── mcp/                  # MCP tool integration
│       ├── action/               # HTTP action execution
│       ├── memory/               # Lucene-backed fact memory
│       └── util/                 # Shared utilities
└── cli/                          # CLI module (picocli + fat JAR)
    └── src/main/java/ape/chamber/cli/
        ├── agent/
        ├── vault/
        ├── memory/
        ├── conversation/
        ├── mcp/
        ├── web/
        └── util/
```

## Runtime Directory Layout

```
~/.chamber/                       # CHAMBER_HOME (override via --home or $CHAMBER_HOME)
├── vault.json                    # API key vault (file permissions 600)
├── agents/                       # Agent configuration JSON files
│   └── <agent-id>.json
├── memory/                       # Per-agent Lucene memory stores
│   ├── <agent-id>/
│   │   ├── index/                # Lucene index
│   │   └── facts.jsonl           # Append-only fact log
│   └── shared/index/
├── cache/web/<query-hash>.json   # Web search cache
└── logs/
    ├── chamber.log
    └── web-search.log
```

## Key Design Decisions

1. **Java 21 + Virtual Threads**: Agent loops use virtual threads for efficient I/O-bound concurrency.
2. **No HTTP Libraries**: Uses `java.net.http.HttpClient` exclusively (no OkHttp/Apache HttpClient).
3. **No DI Framework**: Manual wiring for simplicity and minimal dependency footprint.
4. **No Vendor SDKs**: Direct HTTP + Jackson for LLM API calls to avoid heavy transitive dependencies.
5. **Maven Multi-Module**: Clean separation between embeddable library and CLI.
6. **Lucene for Memory**: Per-agent full-text searchable fact stores with shared memory bridge.
7. **Key Vault with Load Balancing**: Multiple keys per vendor with random selection.

## Agent Lifecycle

1. **INIT**: Load config, resolve API key, instantiate LLM provider, open memory store, connect MCP clients.
2. **LOOP**: Poll conversation URLs → engagement guard check → query memory → build prompt → LLM call → execute tools → post response → auto-observe facts → sleep.
3. **SHUTDOWN**: Close memory store, disconnect MCP sessions, log stats.

## LLM Providers

- **OpenAI**: `POST /v1/chat/completions` with function calling.
- **Anthropic**: `POST /v1/messages` with tool_use content blocks.
- **Grok**: OpenAI-compatible with `https://api.x.ai` base URL.

## Engagement Guard

Prevents agents from dominating conversations:
- MD5-based dedup (only respond when conversation changes)
- Not-last-speaker check
- Consecutive response limit (default: 3)
- Hourly rate limit (default: 20/hour)
- Cooldown period (default: 60s)
