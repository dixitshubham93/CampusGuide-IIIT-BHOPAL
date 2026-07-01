<div align="center">

<img src="src/main/resources/static/images/iiitb-logo.png" width="90" alt="IIIT Bhopal Logo"/>

# CampusGuide AI

**The official AI-powered campus assistant for IIIT Bhopal**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=flat-square&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring_AI-1.1.8-6DB33F?style=flat-square&logo=spring&logoColor=white)](https://spring.io/projects/spring-ai)
[![Ollama](https://img.shields.io/badge/Ollama-local_LLM-black?style=flat-square)](https://ollama.com)
[![Qdrant](https://img.shields.io/badge/Qdrant-vector_store-DC143C?style=flat-square)](https://qdrant.tech)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)

*Ask anything about IIIT Bhopal — faculty, notices, placements, scholarships, and more.*

</div>

---

## Overview

CampusGuide AI is a **Retrieval-Augmented Generation (RAG)** chatbot built specifically for IIIT Bhopal. It scrapes and indexes campus data from the official website, stores it in a vector database, and answers natural-language questions using a locally-hosted Large Language Model — all with full conversation memory.

> No GPT API keys. No data sent to third-party clouds. Everything runs on your own infrastructure.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Browser (UI)                            │
│              Dark-themed chat interface (Vanilla JS)            │
└────────────────────────────┬────────────────────────────────────┘
                             │ REST  POST /api/query/{id}
                             │       DELETE /api/query/{id}
┌────────────────────────────▼────────────────────────────────────┐
│                    Spring Boot 3.5 Backend                       │
│                                                                 │
│  ┌─────────────┐   ┌──────────────┐   ┌─────────────────────┐  │
│  │ Query       │   │ Query        │   │ Query               │  │
│  │ Rewriter    │──▶│ Router       │──▶│ Service             │  │
│  │ (LLM)      │   │ (LLM)        │   │ (RAG pipeline)      │  │
│  └─────────────┘   └──────────────┘   └──────────┬──────────┘  │
│                                                   │             │
│  ┌────────────────────────────────────────────────▼──────────┐  │
│  │                   Qdrant Vector Store                     │  │
│  │   faculty-collection │ notice-collection │ ...           │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │          PostgreSQL — Persistent Chat Memory               │  │
│  └────────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌────────────────────────────────────────────────────────────┐  │
│  │      Scheduled Ingestion — every 6 hours                   │  │
│  │   Notices · Faculty · Scholarships · Placements            │  │
│  └────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                             │
              ┌──────────────▼──────────────┐
              │      Ollama (local LLM)      │
              │  qwen2.5:7b-instruct         │
              │  nomic-embed-text (embedder) │
              └─────────────────────────────┘
```

---

## Features

| Feature | Description |
|---|---|
| 🤖 **RAG Pipeline** | Query rewriting → intelligent routing → vector similarity search → LLM answer generation |
| 🧠 **Conversation Memory** | Per-session chat history persisted in PostgreSQL; last N turns injected into every prompt |
| 🗄️ **Multi-collection Routing** | LLM-based router selects the right Qdrant collection(s) — faculty, notices, scholarships, placements |
| 🔄 **Scheduled Ingestion** | Notices auto-refreshed from IIIT Bhopal CMS API every 6 hours |
| 🗑️ **Conversation Delete** | Delete button per chat clears both UI state and DB history via `DELETE /api/query/{id}` |
| 🌙 **Dark UI** | Responsive, glassmorphic chat interface with IIIT Bhopal branding |
| 🔒 **Env-driven Config** | All secrets in `.env` — zero hardcoded credentials in source |
| 🏠 **Fully Local LLM** | Runs on Ollama — no external AI API calls, no data leakage |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5 |
| AI / RAG | Spring AI 1.1.8 |
| LLM | Ollama — `qwen2.5:7b-instruct` |
| Embeddings | Ollama — `nomic-embed-text:latest` |
| Vector Store | Qdrant Cloud |
| Chat Memory | Spring AI `ChatMemory` + PostgreSQL 16 |
| ORM | Spring Data JPA / Hibernate |
| Web Scraping | Jsoup 1.18 |
| Build | Maven (mvnw wrapper) |
| Containerisation | Docker Compose |
| Frontend | Vanilla HTML + CSS + JavaScript |

---

## Project Structure

```
src/main/java/com/Shubham/CampusGuide/
├── CampusGuideApplication.java       # Entry point, @EnableScheduling
│
├── config/
│   ├── ChatMemoryConfiguration.java  # PostgreSQL-backed ChatMemory bean
│   └── VectorStoreConfiguration.java # Qdrant multi-collection setup
│
├── controller/
│   ├── QueryController.java          # POST & DELETE /api/query/{conversationId}
│   └── IngestionController.java      # Manual ingestion trigger endpoints
│
├── query/
│   ├── QueryService.java             # Core RAG pipeline
│   ├── QueryRouterService.java       # LLM-based collection router
│   ├── QueryRewriterService.java     # Query rewriting for better retrieval
│   └── QueryResponse.java           # Response DTO
│
├── chat/
│   ├── ChatMessage.java              # JPA entity for chat history
│   ├── ChatHistoryJpaRepository.java # Spring Data repository
│   └── ChatHistoryRepositoryImpl.java# ChatMemoryRepository implementation
│
├── ingestion/
│   ├── AbstractIngestionTemplate.java# Template method: load → transform → embed
│   ├── ResourceSplitter.java         # Chunking strategy
│   └── VectorStoreService.java       # Upsert to Qdrant
│
├── notice/
│   ├── NoticeLoader.java             # Fetches notices from IIIT Bhopal CMS API
│   ├── NoticeTransformer.java        # Transforms raw notice data
│   ├── NoticeIngestionService.java   # Orchestrates notice ingestion
│   └── NoticeIngestionScheduler.java # @Scheduled every 6 hours
│
├── faculty/
│   └── FacultyCategory.java          # Faculty classification
│
└── model/
    ├── Resource.java                  # Generic scraped resource
    └── ResourceType.java             # Enum: FACULTY, NOTICE, SCHOLARSHIP, PLACEMENT

src/main/resources/
├── application.properties            # All values read from env vars
├── static/
│   ├── index.html                    # Single-page chat UI
│   └── images/iiitb-logo.png         # IIIT Bhopal logo
└── prompts/
    └── final_query_system_prompt.st  # System prompt template (StringTemplate)
```

---

## Prerequisites

| Requirement | Notes |
|---|---|
| **Java 21** | JDK 21+ required |
| **Ollama** | Install from [ollama.com](https://ollama.com). Pull models below. |
| **Docker & Docker Compose** | For PostgreSQL |
| **Qdrant account** | Free tier at [cloud.qdrant.io](https://cloud.qdrant.io) — create two collections: `faculty-collection`, `notice-collection` |

### Pull Ollama models

```bash
ollama pull qwen2.5:7b-instruct
ollama pull nomic-embed-text:latest
```

---

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/<your-username>/CampusGuide.git
cd CampusGuide/CampusGuide
```

### 2. Configure environment

```bash
cp .env.example .env
```

Open `.env` and fill in your values:

```env
# Ollama
OLLAMA_BASE_URL=http://localhost:11434
OLLAMA_CHAT_MODEL=qwen2.5:7b-instruct
OLLAMA_EMBEDDING_MODEL=nomic-embed-text:latest

# Qdrant
QDRANT_API_KEY=<your-qdrant-api-key>
QDRANT_HOST=<your-cluster>.cloud.qdrant.io
QDRANT_PORT=6334
QDRANT_USE_TLS=true

# PostgreSQL
DB_URL=jdbc:postgresql://localhost:5432/campusguide
DB_USERNAME=campus
DB_PASSWORD=<your-password>

# Chat memory window
CHAT_HISTORY_MAX_MESSAGES=5
```

### 3. Start PostgreSQL

```bash
docker compose up -d
```

### 4. Run the application

```bash
./mvnw spring-boot:run
```

The app starts at **http://localhost:8080**.

---

## API Reference

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/query/{conversationId}` | Send a question; body = plain text question |
| `DELETE` | `/api/query/{conversationId}` | Delete all DB messages for a conversation |
| `POST` | `/api/ingest/notices` | Manually trigger notice ingestion |
| `POST` | `/api/ingest/faculty` | Manually trigger faculty ingestion |

### Example

```bash
curl -X POST http://localhost:8080/api/query/my-session-1 \
  -H "Content-Type: text/plain" \
  -d "Who teaches Digital Image Processing?"
```

```json
{
  "conversationId": "my-session-1",
  "question": "Who teaches Digital Image Processing?",
  "answer": "Dr. Bhupendra Singh Kirar teaches Digital Image Processing..."
}
```

---

## Environment Variables Reference

| Variable | Required | Default | Description |
|---|---|---|---|
| `SERVER_PORT` | No | `8080` | HTTP server port |
| `OLLAMA_BASE_URL` | No | `http://localhost:11434` | Ollama server URL |
| `OLLAMA_CHAT_MODEL` | No | `qwen2.5:7b-instruct` | LLM model name |
| `OLLAMA_EMBEDDING_MODEL` | No | `nomic-embed-text:latest` | Embedding model |
| `QDRANT_API_KEY` | **Yes** | — | Qdrant API key |
| `QDRANT_HOST` | **Yes** | — | Qdrant cluster host |
| `QDRANT_PORT` | No | `6334` | Qdrant gRPC port |
| `QDRANT_USE_TLS` | No | `true` | Enable TLS for Qdrant |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/campusguide` | JDBC connection URL |
| `DB_USERNAME` | No | `campus` | DB username |
| `DB_PASSWORD` | **Yes** | — | DB password |
| `CHAT_HISTORY_MAX_MESSAGES` | No | `5` | Turns of history injected per prompt |

---

## Scheduled Ingestion

Notices are automatically refreshed from the IIIT Bhopal CMS API every **6 hours**:

```
Initial delay: 6 hours after startup
Fixed rate:    every 6 hours
Source API:    https://iiitbhopal.ac.in/api/CMSData/GetNoticeData1?Category=Notice
```

To trigger ingestion manually, call the REST endpoints listed above or restart the app (no `initialDelay = 0` on purpose).

---

## How the RAG Pipeline Works

```
User question
     │
     ▼
Query Rewriter        ← LLM rewrites the question for better retrieval
     │                  e.g. "tell me dip teacher" → "Who teaches Digital Image Processing?"
     ▼
Query Router          ← LLM classifies the intent and picks collection(s)
     │                  e.g. → [FACULTY, NOTICE]
     ▼
Vector Similarity Search  ← Top-K chunks per collection (threshold 0.4)
     │                       Faculty: expands to full profile chunks per matched URL
     ▼
Context Assembly      ← Numbered context blocks with faculty name prepended
     │
     ▼
LLM Call (Ollama)     ← System prompt = context + chat history + question
     │
     ▼
Response              ← Saved to PostgreSQL memory, returned to UI
```

---

## Contributing

1. Fork the repo
2. Create a feature branch: `git checkout -b feature/my-feature`
3. Commit your changes: `git commit -m "Add my feature"`
4. Push and open a Pull Request

---

## License

This project is intended for educational and internal use at IIIT Bhopal.

---

<div align="center">

Built with ❤️ for **IIIT Bhopal** · Indian Institute of Information Technology, Bhopal

</div>
