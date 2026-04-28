# TravelBridge — Agentic Travel Planner with MCP

An autonomous agent that plans, books, and follows up on travel,
built on Spring AI, DeepSeek, and Model Context Protocol.

## Why this exists

Most LLM travel demos are a single prompt wrapped around a chat endpoint. TravelBridge is a production-style agent pattern: real MCP protocol integration, explicit multi-intent routing, bilingual RAG over airline policies, and an autonomous ReAct loop with a durable execution trace. The goal is not just to answer travel questions, but to show how an agent decides, calls tools, records what happened, and follows up across process boundaries.

## Architecture

```mermaid
flowchart TD
    User[User]
    Chat[ChatController<br/>port 8080]
    Agent[AgentController<br/>port 8080]
    Classifier[IntentClassifier]
    ChatH[Chat Handler]
    PolicyH[Policy Handler]
    ToolH[Tool Handler]
    BookingH[Booking Handler]
    HybridH[Hybrid Handler]
    RAG[Bilingual RAG<br/>SimpleVectorStore]
    LocalTools[Local Tools<br/>Weather / Delay / Trip / Booking]
    AgentTrace[(agent_trace table)]
    McpClient[MCP Client<br/>WebFlux SSE]
    McpServer[MCP Server<br/>port 8090]
    SummaryTool[ItinerarySummaryMcpTool]
    Outbox[(DB Outbox)]
    Notifier[Async Notifier]

    User --> Chat
    User --> Agent
    Chat --> Classifier
    Classifier --> ChatH
    Classifier --> PolicyH
    Classifier --> ToolH
    Classifier --> BookingH
    Classifier --> HybridH
    PolicyH --> RAG
    HybridH --> RAG
    ToolH --> LocalTools
    BookingH --> LocalTools
    HybridH --> LocalTools
    Agent --> LocalTools
    Agent --> AgentTrace
    ToolH --> McpClient
    Agent --> McpClient
    McpClient -- JSON-RPC 2.0 over SSE --> McpServer
    McpServer --> SummaryTool
    SummaryTool --> Outbox
    Outbox --> Notifier
```

## Key Components

### 🔌 Real MCP Server (independent process)

- `send_itinerary_summary` is exposed through JSON-RPC 2.0 over SSE.
- The MCP server runs as an independent process on port `8090`; the main app on port `8080` consumes it through Spring AI's MCP client.
- See [docs/DESIGN.md](docs/DESIGN.md#2-why-real-mcp-not-just-tool) for why the server was split into its own process.

```bash
curl -N http://localhost:8090/mcp/sse
# Expected: an SSE event stream with the MCP session endpoint.
```

### 🤖 Autonomous ReAct Agent

- `POST /api/agent/plan-and-book` accepts a high-level travel goal.
- The LLM autonomously calls tools, combines results into a plan, and calls `send_itinerary_summary`.
- Each main-app step is stored in `agent_trace` and can be replayed through `GET /api/agent/trace/{sessionId}`.
- By design, `agent_trace` covers local tools in the main app process; cross-process MCP tool execution is traced through the MCP server logs and outbox table.

### 🎯 5-Intent Router

- Routes user requests into `CHAT`, `POLICY`, `TOOL`, `BOOKING`, or `HYBRID`.
- Uses a DeepSeek few-shot classifier before selecting the relevant handler.
- The eval harness reports `95.00%` intent accuracy.

### 📚 Bilingual RAG

- Policy knowledge is stored in parallel English and Chinese documents for refund, change, and baggage rules.
- Embeddings run locally with `all-MiniLM-L6-v2` through ONNX, so retrieval has no API cost.
- `SimpleVectorStore` persists to JSON for a lightweight portfolio setup.
- The eval harness reports `100.00%` Recall@3.

## Eval Results

| Test | Metric | Score |
| --- | --- | ---: |
| Intent Classification | Accuracy | 95.00% |
| RAG Retrieval | Recall@3 | 100.00% |
| Tool Calling | Hit Rate | 100.00% |

Run `./scripts/run-eval.sh` to reproduce. Full report: [docs/eval-report-sample.md](docs/eval-report-sample.md).

## Quick Start

```bash
# Prereq: MySQL 8 on localhost:3306, Java 25, and DEEPSEEK_API_KEY.
# MySQL defaults to an empty password; set MYSQL_PASSWORD if yours is different.

# Download the local embedding model used by bilingual RAG.
./scripts/download-onnx-model.sh

# Terminal 1: MCP server (port 8090)
./scripts/run-mcp-server.sh

# Terminal 2: main app (port 8080)
export DEEPSEEK_API_KEY=<your-deepseek-api-key>
./scripts/run-app.sh

# Terminal 3: try the agent
curl -X POST http://localhost:8080/api/agent/plan-and-book \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"demo","goal":"下周去东京玩 3 天，告诉我天气并生成完整行程"}'
```

## API Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/chat/sync` | Single-turn chat through the 5-intent router |
| `POST` | `/api/chat/stream` | Same router, streamed through SSE |
| `POST` | `/api/agent/plan-and-book` | Autonomous multi-step planning |
| `GET` | `/api/agent/trace/{sessionId}` | Query the agent execution trace |
| `GET` | `/mcp/sse` on port `8090` | MCP server SSE endpoint |

## Tech Stack

- Spring Boot 3.5 + Spring AI 1.0.0 GA
- DeepSeek-Chat through an OpenAI-compatible API
- ONNX Runtime + `all-MiniLM-L6-v2` local embeddings
- `spring-ai-starter-mcp-server-webmvc` for the MCP server
- `spring-ai-starter-mcp-client-webflux` for the MCP client
- MySQL 8 + Hibernate
- Java 25

## Design Decisions

Full design tradeoffs are in [docs/DESIGN.md](docs/DESIGN.md).

## Project Layout

```text
src/main/java/com/loiane/springfly/
├── SpringflyApplication.java       # main app entry
├── controller/                     # ChatController, GlobalExceptionHandler
├── intent/                         # IntentClassifier, IntentRouter
├── handler/                        # 5 intent handlers
├── tools/                          # WeatherTool, FlightDelayTool, TripRecommendationTool
├── service/                        # BookingTools, ValidationTools, RAG ingestion
├── rag/                            # RagRetrievalService
├── agent/                          # Autonomous planner + agent_trace
├── mcp/                            # MCP server (independent process)
│   ├── McpServerApplication.java   # MCP server entry (port 8090, profile mcp-server)
│   ├── ItinerarySummaryMcpServer.java
│   ├── ItinerarySummaryMcpTool.java
│   ├── ItineraryOutbox.java
│   └── ItinerarySummaryNotifier.java
├── config/                         # SecurityConfig
└── debug/                          # Dev-only diagnostic controllers (@Profile dev)

src/main/resources/knowledge/
├── *.md                            # English policy docs
└── *-zh.md                         # Chinese parallel policy docs
```

## Limitations & Roadmap

- Booking modification tools require the `bookingNumber + firstName + lastName` triplet; authentication is a demo stub.
- `FlightDelayTool` returns hash-based mock data, not a real flight-status API.
- `agent_trace` does not cross process boundaries; MCP tool calls are tracked through the MCP server logs and outbox table.
- HYBRID intent accuracy is currently `75.00%`; more mixed-intent training samples would improve that boundary.
- The vector store is `SimpleVectorStore` + JSON persistence; production should use PgVector, Redis, or another managed vector store.

Roadmap:

- Multi-model routing for different task types.
- OpenTelemetry integration with a Grafana dashboard.
- Real flight API integration through FlightAware, OAG, or a similar provider.
