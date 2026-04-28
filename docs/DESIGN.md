# Design Notes

## 1. Why a 5-Intent Router (not single supervisor agent)

The earliest version used a `SupervisorAgent` with sub-agents, but the prompt drift was hard to debug and even harder to evaluate per intent. Splitting the system into five handlers gives up some implicit cross-intent coordination, but it makes the routing layer testable through `IntentClassificationEvalTest` and keeps each handler small. It also lowers token cost because each request only attaches the tools and context that path needs. HYBRID is handled explicitly rather than hoping a supervisor keeps all mixed cases straight. The current eval shows `95.00%` accuracy; the only miss is `推荐东京三天行程，再说一下行李限制`, which was classified as TOOL instead of HYBRID and points to a real boundary that needs more mixed-intent samples.

## 2. Why Real MCP (not just @Tool)

Spring AI `@Tool` is a convenient wrapper around function calling, but it keeps tools coupled to the app process that owns the chat client. MCP gives the tools a protocol boundary: JSON-RPC 2.0 over SSE, exposed by an independent server that any MCP-compatible client can consume. An earlier same-JVM client/server setup hit a bootstrap deadlock with WebFlux SSE transport inside a Servlet app, so the MCP server was split into its own process on port `8090`. That split made the demo closer to a production deployment shape, where tools often live outside the main application. `send_itinerary_summary` runs in the MCP server process, so it is intentionally verified through MCP server logs and the outbox table rather than through the main app `agent_trace`.

## 3. Why DeepSeek + Local ONNX Embedding

DeepSeek-Chat is OpenAI-compatible and much cheaper for iterative portfolio work, roughly an order of magnitude below the cost of using frontier OpenAI chat models for every test run. Embeddings run locally with `all-MiniLM-L6-v2` through ONNX, which means retrieval has zero API cost and policy text does not leave the app. This is a good fit for a portfolio project and for bilingual Chinese/English travel workflows. In production, the chat model could be swapped to GPT-4-class models and the embedding model to `text-embedding-3-large` or another managed embedding service. The bilingual RAG corpus has English and Chinese versions of refund, change, and baggage policies, and the current eval reports `100.00%` Recall@3.

## 4. Agent Trace as a Debug Surface

The ReAct planner writes every main-app step to the `agent_trace` table: `GOAL`, `TOOL_CALL`, `TOOL_RESULT`, and `FINAL`. This makes the agent's decisions inspectable after the response is generated, which is more useful than only reading logs after the fact. Session propagation uses `InheritableThreadLocal`, which works for the synchronous call path but is not a general distributed tracing mechanism. It does not cross process boundaries and should not be expected to survive arbitrary reactive scheduler hops. The trace table is useful for debugging LLM decisions, comparing system prompts, and generating offline eval samples from real executions.
