# ILoveTokens

ILoveTokens is a prompt compression and token optimization gateway for LLM applications. It sits ahead of model API calls to trim conversational boilerplate, deduplicate retrieved RAG chunks, minify fenced code blocks, prune redundant few-shot exemplars, and enforce semantic-retention targets before prefill.

## Key Capabilities

- **Deterministic Compression Passes**: Combines linear-time prefix-trie filler pruning, regex-based fenced code minification, few-shot exemplar capping, and TextRank/PageRank sentence centrality scoring.
- **Bounded Agentic Optimization Loop**: Wraps the compression tools in a `Plan → Act → Observe → Reflect` control loop that selects an optimization strategy based on prompt structure, verifies semantic retention against mode SLAs, relaxes overly aggressive graph pruning when recall drops, and guards optional generative rewrites against structural or code-block loss.
- **Optional Live Generative Integration**: Integrates with the Gemini API (when `GEMINI_API_KEY` is configured) for structured JSON prompt distillation and live side-by-side output verification, while falling back cleanly to zero-dependency local heuristics when running offline.
- **Interactive Prompt Studio**: Web UI served on port `8080` featuring live token diffs, an interactive TextRank sentence graph with manual keep/prune overrides, an agent execution trace viewer, model cost/latency comparisons, and SDK snippet export.
- **Embedded SQL Audit Ledger**: Persists job history, prompt templates, and aggregate token/cost metrics in an embedded H2 database without requiring external database servers.

## System Architecture

```
+-------------------------------------------------------------------+
|                  Interactive Prompt Studio (UI)                   |
|   (Visual Diff, TextRank Graph, Agent Trace, AI Simulator, SDK)   |
+---------------------------------+---------------------------------+
                                  | HTTP JSON (:8080)
                                  v
+-------------------------------------------------------------------+
|                      Java 23 Backend Gateway                      |
|                                                                   |
|   OptimizationAgent (Plan -> Act -> Observe -> Reflect Loop)      |
|     ├── CodeBlockMinifier      (comment & docstring stripping)    |
|     ├── FewShotPruner          (exemplar deduplication)           |
|     ├── TrieFillerPruner       (O(N) conversational fluff removal)|
|     └── GraphTextRankCompressor(PageRank centrality + overrides)  |
+----------------+---------------------------------+----------------+
                 | HTTP (:5050)                    | JDBC (H2)
                 v                                 v
+---------------------------------+ +-------------------------------+
|    Python NLP & LLM Service     | |    Embedded H2 SQL Ledger     |
|                                 | |                               |
| - BPE Subword Token Estimator   | | - prompt_jobs                 |
| - Retention & Trigram Scorer    | | - prompt_templates            |
| - Generative Distiller (/refine)| | - compression_rules           |
| - Gemini Live / Sim Verifier    | | - savings_analytics.sql       |
+---------------------------------+ +-------------------------------+
```

## Optimization Pipeline

1. **Plan**: Inspects incoming prompt characteristics (fenced code blocks, few-shot `Input:/Output:` pairs, chunk headers) to assign a pipeline strategy and target semantic retention threshold (`CONSERVATIVE`, `BALANCED`, or `AGGRESSIVE`).
2. **Act**: Runs enabled deterministic tools (`CodeBlockMinifier`, `FewShotPruner`, `TrieFillerPruner`, whitespace condensing, and `GraphTextRankCompressor`).
3. **Observe**: Evaluates token reduction, multi-model cost/latency deltas, and semantic retention via the Python NLP service (`/api/analyze`).
4. **Reflect**: If sentence centrality pruning drops semantic retention below target, the loop relaxes compression aggressiveness and re-evaluates. When generative refinement is enabled, `/api/refine` produces a concise candidate rewrite that is committed only if it passes token-budget, code-fence, and semantic-retention checks.

## Project Structure

```
ilovetokens-prompt-optimizer/
├── dashboard/
│   └── index.html                  # Prompt Studio UI served by the Java backend
├── java-backend/
│   ├── pom.xml                     # Maven config (Java 23, H2, org.json)
│   └── src/main/java/com/ilovetokens/
│       ├── ILoveTokensApplication.java
│       ├── agent/                  # Plan-Act-Observe-Reflect optimization agent
│       ├── algorithm/              # Trie, CodeMinifier, FewShot, TextRank
│       ├── controller/             # REST endpoints & static file handler
│       ├── model/                  # Request, response & ledger record models
│       ├── repository/             # H2 connection & SQL analytics queries
│       └── service/                # Pipeline service & Python HTTP client
├── python-nlp-engine/
│   ├── engine.py                   # Standard-library HTTP server on port 5050
│   ├── llm_client.py               # Gemini REST client & local clause distiller
│   ├── tokenizer_service.py        # Tokenization, semantic scoring & pricing
│   └── test_compression.py         # Unit tests for NLP & refine utilities
├── sql/
│   ├── schema.sql                  # H2 / ANSI SQL table definitions
│   ├── seed.sql                    # Sample prompts & filler rules
│   └── savings_analytics.sql       # Analytical window queries
├── run.ps1                         # Windows PowerShell launcher
├── run.bat                         # Windows Batch launcher
└── test_complete_suite.py          # End-to-end integration test suite
```

## Prerequisites

- **Java 23+**
- **Apache Maven 3.9+**
- **Python 3.10+** (standard library only; no `pip install` required)
- **Optional**: Set `GEMINI_API_KEY` (and optionally `GEMINI_MODEL`, defaulting to `gemini-2.5-flash`) to enable live Gemini distillation and live output fidelity verification.

## Getting Started

### Windows (PowerShell)

```powershell
.\run.ps1
```

### Windows (Batch)

```cmd
run.bat
```

### Manual Startup (Cross-Platform)

Start the Python NLP microservice on port `5050`:

```bash
# Optional: enable live Gemini refinement and target verification
# export GEMINI_API_KEY="your-api-key"

python python-nlp-engine/engine.py
```

In a second terminal, compile and launch the Java 23 gateway on port `8080`:

```bash
cd java-backend
mvn compile exec:java -Dexec.mainClass="com.ilovetokens.ILoveTokensApplication"
```

Open [http://localhost:8080](http://localhost:8080) to access the Prompt Studio. The embedded H2 database (`java-backend/data/ilovetokens_db`) initializes automatically on first launch from `sql/schema.sql` and `sql/seed.sql`.

## REST API Reference

### Java Gateway (`http://localhost:8080`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/status` | Service health, Java version, Virtual Threads, and active LLM mode |
| `POST` | `/api/compress` | Run prompt optimization (returns compressed prompt, spans, graph, and agent trace) |
| `POST` | `/api/simulate` | Compare original vs. compressed prompt outputs and prefill latency |
| `GET` | `/api/templates` | Fetch pre-loaded prompt test scenarios |
| `GET` | `/api/history` | List the 25 most recent compression runs |
| `GET` | `/api/stats` | Retrieve cumulative token, retention, and cost metrics |

### Python NLP Engine (`http://localhost:5050`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/health` | Service health, active LLM mode, and supported model pricing keys |
| `POST` | `/api/analyze` | Calculate token counts, semantic retention score, and cost savings |
| `POST` | `/api/refine` | Distill a compressed prompt draft (Gemini structured JSON or local fallback) |
| `POST` | `/api/simulate` | Execute live Gemini comparison or deterministic output simulation |

### Example Request

```bash
curl -X POST http://localhost:8080/api/compress \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Production Gateway Call",
    "prompt": "Hello! You are an advanced AI assistant. Please kindly note that you should summarize the attached log.",
    "mode": "BALANCED",
    "minifyCode": true,
    "pruneFewShot": true,
    "agenticMode": true,
    "enableGenerativeRefine": true
  }'
```

## Testing

Run the Python unit tests:

```bash
python python-nlp-engine/test_compression.py
```

With both services running on ports `5050` and `8080`, run the end-to-end suite:

```bash
python test_complete_suite.py
```

## License

Licensed under the [MIT License](LICENSE).
