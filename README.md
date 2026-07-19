<div align="center">

<img src="src/main/resources/static/images/iiitb-logo.png" width="90" alt="IIIT Bhopal Logo"/>

# CampusGuide AI

**AI-powered campus assistant for IIIT Bhopal, built on Retrieval-Augmented Generation**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=flat-square&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring_AI-1.1.8-6DB33F?style=flat-square&logo=spring&logoColor=white)](https://spring.io/projects/spring-ai)
[![Qdrant](https://img.shields.io/badge/Qdrant-vector_store-DC143C?style=flat-square)](https://qdrant.tech)
[![Redis](https://img.shields.io/badge/Redis-semantic_cache-DC382D?style=flat-square&logo=redis&logoColor=white)](https://redis.io)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)

[Live Repo](https://github.com/dixitshubham93/CampusGuide-IIIT-BHOPAL) · [Report Bug](https://github.com/dixitshubham93/CampusGuide-IIIT-BHOPAL/issues) · [Request Feature](https://github.com/dixitshubham93/CampusGuide-IIIT-BHOPAL/issues)

</div>

---

## Overview

CampusGuide AI is a Retrieval-Augmented Generation (RAG) assistant purpose-built for IIIT Bhopal. It continuously ingests campus data — faculty profiles, notices, scholarships, and placements — embeds it into a vector store, and answers natural-language questions by grounding LLM responses in that retrieved context rather than the model's general knowledge alone.

The system is designed around three production concerns: **low latency** (semantic caching), **answer accuracy** (routed retrieval over per-domain collections), and **provider flexibility** (pluggable LLM backends via Spring profiles, including a fully local, zero-API-key option through Ollama).

---

## Key Features

| Feature | Description |
|---|---|
| **RAG Pipeline** | Query rewriting → intent-based routing → vector retrieval → grounded generation |
| **Semantic Caching** | Redis-backed HNSW index returns near-duplicate queries in milliseconds, bypassing retrieval and generation entirely |
| **Multi-Collection Retrieval** | Separate Qdrant collections per domain (faculty, notices, scholarships, placements), selected per query by an LLM router |
| **Faculty Profile Expansion** | When a faculty chunk matches, the system retrieves all chunks tied to that profile URL so answers aren't based on a fragment |
| **Persistent Conversation Memory** | Per-conversation chat history stored in PostgreSQL and injected into every prompt |
| **Pluggable LLM Providers** | Switch between Gemini, Groq, and local Ollama via a single Spring profile — no code changes |
| **Scheduled Ingestion** | Notices refresh automatically from the IIIT Bhopal CMS every 6 hours |
| **Config-Driven Secrets** | All credentials and endpoints live in `.env`; nothing hardcoded in source |

---

## Technology Stack

**Backend**
- Java 21
- Spring Boot 3.5
- Spring Data JPA / Hibernate
- Maven

**AI / RAG**
- Spring AI 1.1.8
- Gemini 2.0 Flash · Groq Llama 3.3 70B · Ollama (qwen2.5:7b-instruct) — pluggable chat models
- text-embedding-004 / nomic-embed-text — pluggable embedding models

**Data Layer**
- Qdrant Cloud — vector store, per-domain collections
- Redis Stack — semantic response cache (HNSW index)
- PostgreSQL 16 — persistent chat memory

**Ingestion**
- Jsoup — web scraping (faculty, notices)
- Apache POI — PDF parsing (scholarships)

**Frontend / Ops**
- Vanilla HTML, CSS, JavaScript — chat UI
- Docker Compose — local infrastructure

---

## System Architecture

```mermaid
flowchart TB
    Client["Client\n(Web UI / REST Consumer)"] --> API["Spring Boot API\n/api/query, /admin/ingest"]

    subgraph Pipeline["AI Query Pipeline"]
        API --> QS["QueryService\n(Orchestrator)"]
    end

    QS --> Cache[("Redis\nSemantic Cache")]
    QS --> Vector[("Qdrant\nVector Store")]
    QS --> Memory[("PostgreSQL\nChat Memory")]
    QS --> LLM["LLM Provider\n(Gemini / Groq / Ollama)"]

    Ingest["Ingestion Services\n(Faculty / Notice / Scholarship)"] --> Vector

    style Client fill:#f6f8fa,stroke:#57606a,color:#24292f
    style API fill:#f6f8fa,stroke:#57606a,color:#24292f
    style QS fill:#eaeef2,stroke:#57606a,color:#24292f
    style Cache fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Vector fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Memory fill:#f6f8fa,stroke:#57606a,color:#24292f
    style LLM fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Ingest fill:#f6f8fa,stroke:#57606a,color:#24292f
```

---

## RAG Query Flow

Every incoming question passes through a cache check before touching retrieval or generation. On a cache hit, the response returns in milliseconds; on a miss, the full pipeline runs and the result is cached for future reuse.

```mermaid
flowchart LR
    Q["Question"] --> C{"Semantic\ncache hit?"}
    C -- "Yes" --> R1["Return cached answer"]
    C -- "No" --> RW["Rewrite query\n(using chat history)"]
    RW --> RT["Route to relevant\ncollection(s)"]
    RT --> VR["Retrieve top-K chunks\nfrom Qdrant"]
    VR --> GEN["Generate answer\nwith retrieved context"]
    GEN --> SAVE["Persist to memory\n+ cache"]
    SAVE --> R2["Return answer"]

    style Q fill:#f6f8fa,stroke:#57606a,color:#24292f
    style C fill:#eaeef2,stroke:#57606a,color:#24292f
    style R1 fill:#f6f8fa,stroke:#57606a,color:#24292f
    style RW fill:#f6f8fa,stroke:#57606a,color:#24292f
    style RT fill:#f6f8fa,stroke:#57606a,color:#24292f
    style VR fill:#f6f8fa,stroke:#57606a,color:#24292f
    style GEN fill:#f6f8fa,stroke:#57606a,color:#24292f
    style SAVE fill:#f6f8fa,stroke:#57606a,color:#24292f
    style R2 fill:#f6f8fa,stroke:#57606a,color:#24292f
```

**Why this design:**
- **Rewriting** resolves follow-up questions ("What is his email?") into standalone ones using recent chat history, which materially improves retrieval quality.
- **Routing** avoids searching every collection for every query; a lightweight classifier decides whether a question concerns faculty, notices, scholarships, or placements.
- **Faculty profile expansion**: if a matched chunk belongs to a faculty member, the system fetches every chunk tied to that profile URL, so the LLM answers from a complete profile rather than an isolated fragment.

---

## Data Ingestion Pipeline

```mermaid
flowchart LR
    Source["Source\n(Website / PDF / CMS API)"] --> Load["Load & Transform"]
    Load --> Split["Chunk\n(token splitter, overlap)"]
    Split --> Embed["Embed"]
    Embed --> Store[("Qdrant Collection")]

    style Source fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Load fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Split fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Embed fill:#f6f8fa,stroke:#57606a,color:#24292f
    style Store fill:#f6f8fa,stroke:#57606a,color:#24292f
```

Each domain (faculty, notices, scholarships) has its own loader and transformer, but all of them funnel through a shared `AbstractIngestionTemplate` → splitter → embedder → Qdrant path. Notices additionally run on a 6-hour schedule against the IIIT Bhopal CMS API; everything else is triggered on demand through admin endpoints.

---

## Project Structure

```
com.Shubham.CampusGuide/
├── query/        Orchestration: rewriting, routing, response generation
├── cache/        Redis-backed semantic cache
├── chat/         PostgreSQL-backed conversation memory
├── faculty/      Faculty scraping, transformation, profile expansion
├── notice/       Notice ingestion + scheduled refresh
├── scholarship/  PDF-based scholarship ingestion
├── ingestion/    Shared chunking + vector store pipeline
├── config/       Chat memory, vector store, cache, and provider configuration
├── controller/   Public and admin REST endpoints
└── model/        Shared domain types
```

---

## Getting Started

### Prerequisites

| Requirement | Notes |
|---|---|
| Java 21 | JDK 21+ |
| Docker & Docker Compose | For PostgreSQL and Redis |
| Qdrant account | Free tier at [cloud.qdrant.io](https://cloud.qdrant.io) |
| LLM provider credentials | API key for Gemini or Groq, **or** a local [Ollama](https://ollama.com) install |

### 1. Clone the repository

```bash
git clone https://github.com/dixitshubham93/CampusGuide-IIIT-BHOPAL.git
cd CampusGuide-IIIT-BHOPAL
```

### 2. Configure environment

```bash
cp .env.example .env
```

Set your LLM provider profile, Qdrant credentials, and database settings in `.env` (see [Environment Variables](#environment-variables) below).

### 3. Start local infrastructure

```bash
docker compose up -d
```

This brings up PostgreSQL and Redis. Qdrant runs as a managed cloud instance.

### 4. Run the application

```bash
./mvnw spring-boot:run
```

The app starts at `http://localhost:8080`.

---

## Configuration

Provider selection is controlled entirely by `SPRING_PROFILES_ACTIVE`:

| Profile | Chat Model | Embedding Model |
|---|---|---|
| `gemini` | Gemini 2.0 Flash | text-embedding-004 |
| `groq` | Llama 3.3 70B Versatile | nomic-embed-text (via Ollama) |
| `ollama` | qwen2.5:7b-instruct | nomic-embed-text |

Switching providers requires no code changes — only the active profile and corresponding API key.

---

## Environment Variables

| Variable | Required | Default | Description |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Yes | — | LLM provider: `gemini`, `groq`, or `ollama` |
| `SERVER_PORT` | No | `8080` | HTTP server port |
| `QDRANT_API_KEY` | Yes | — | Qdrant API key |
| `QDRANT_HOST` | Yes | — | Qdrant cluster host |
| `QDRANT_PORT` | No | `6334` | Qdrant gRPC port |
| `QDRANT_USE_TLS` | No | `true` | Enable TLS for Qdrant |
| `REDIS_HOST` | No | `localhost` | Redis host |
| `REDIS_PORT` | No | `6379` | Redis port |
| `REDIS_CACHE_TTL_SECONDS` | No | `86400` | Semantic cache entry lifetime |
| `REDIS_SIMILARITY_THRESHOLD` | No | `0.92` | Cosine similarity threshold for a cache hit |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/campusguide` | JDBC connection URL |
| `DB_USERNAME` | No | `campus` | Database username |
| `DB_PASSWORD` | Yes | — | Database password |
| `CHAT_HISTORY_MAX_MESSAGES` | No | `5` | Turns of history injected per prompt |

---

## API Reference

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/query/{conversationId}` | Ask a question; body is plain text |
| `DELETE` | `/api/query/{conversationId}` | Clear stored history for a conversation |

**Example**

```bash
curl -X POST http://localhost:8080/api/query/session-1 \
  -H "Content-Type: text/plain" \
  -d "Who teaches Digital Image Processing?"
```

```json
{
  "conversationId": "session-1",
  "question": "Who teaches Digital Image Processing?",
  "answer": "Dr. Bhupendra Singh Kirar teaches Digital Image Processing...",
  "cacheHit": false
}
```

---

## Example Workflow

1. Admin triggers ingestion for a data source (faculty page, notice feed, or scholarship PDF).
2. The pipeline chunks, embeds, and stores the content in the corresponding Qdrant collection.
3. A student sends a question through the chat UI or REST API.
4. Redis is checked for a semantically similar prior answer; on a hit, the response returns immediately.
5. On a miss, the question is rewritten using chat history, routed to the relevant collection(s), and matched against stored embeddings.
6. The retrieved context, along with recent conversation history, is sent to the active LLM provider.
7. The generated answer is returned to the user, then persisted to PostgreSQL and Redis for future turns and future cache hits.

---

## Future Improvements

- Hybrid search combining vector similarity with keyword filtering across all collections
- Streaming responses over SSE/WebSocket for lower perceived latency
- Admin dashboard for ingestion monitoring and cache inspection
- Automated evaluation harness for retrieval and answer quality

---

## Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/my-feature`
3. Commit your changes: `git commit -m "Add my feature"`
4. Push and open a pull request

---

## License

Intended for educational and internal use at IIIT Bhopal.

---

## Author

**Shubham Dixit**
[GitHub](https://github.com/dixitshubham93) · [LinkedIn](https://linkedin.com/in/shubhamdt1/)

<div align="center">

Built for **IIIT Bhopal** — Indian Institute of Information Technology, Bhopal

</div>