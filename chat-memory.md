# CampusGuide Chat Context & Development Log (chat-memory)

This document captures the entire context of our pair-programming session, details the changes made, explains why they were made, and outlines what is remaining.

---

## 1. System Context & Architecture
We are developing the **CampusGuide** Spring Boot backend application (using Spring AI, PostgreSQL, and Qdrant).
* The `college-help-desk-main` project is only used as a reference.
* All active modifications must be made inside the **`CampusGuide`** workspace.

---

## 2. Changes Made & Completed

### A. Stripped Sources from API & UI Responses
* **Backend:**
  * Modified `QueryResponse.java` to remove the `sources` list field and its inner `Source` static class entirely.
  * Cleaned up `QueryService.java` to stop building sources or mapping Qdrant document metadata into the final response payload.
* **Frontend:**
  * Cleaned up `static/index.html` in `CampusGuide` by removing all CSS styling related to sources, deleting the `buildSources()` helper JavaScript function, and dropping the `buildSources()` call in the chat message render template.
  * The frontend now displays only the plain text query answers from the LLM.

### B. Improved LLM Request Flow (Rewritten Query)
* **Problem:** Weak local models (like `qwen:4b`) were struggling to interpret highly abbreviated/slang student questions such as *"who teaches dip in cs"*.
* **Fix:** We adjusted `QueryService.java` to pass the **`rewrittenQuery`** (e.g. *"Who teaches Digital Image Processing in Computer Science?"*) to the LLM as the main user message and question parameter in the prompt template, rather than the raw user query. The raw `question` is still returned to the UI so the student sees their original wording.

### C. Added Complete Faculty Chunk Retrieval (URL Grouping)
* **Goal:** If Qdrant returns a slice of a faculty profile, we want to grab *every* chunk corresponding to that faculty member so the LLM gets a complete picture.
* **Implementation:** 
  1. If similarity search matches a `FACULTY` document type, we extract the unique `url` metadata from the matched chunks.
  2. We run secondary queries with Qdrant metadata filters (`url == '<url>'`, `similarityThreshold(0.0)`) to retrieve all chunks sharing the same profile URL.
  3. We deduplicate using chunk IDs and append them all to the system prompt's `{available-information}` block.

### D. Configured Qdrant Payload Indexing
* **Problem:** The newly added `url` filter expression crashed the query execution, throwing `io.grpc.StatusRuntimeException: INVALID_ARGUMENT` due to a missing keyword index in Qdrant.
* **Fix:** Modified `VectorStoreConfiguration.java` to register an `ApplicationRunner` bean. On startup, this runner calls `qdrantClient.createPayloadIndexAsync(...)` to dynamically create a keyword payload index on the `url` field for the `faculty-collection`.

---

## 3. Current State & Remaining Work
* **Port 8080 Conflicts:** Spring Boot attempts to start on port `8080` but sometimes fails when old process instances (or background tasks) are already listening on it. To clear it, identify and kill the listening process PID (via `netstat -ano | grep :8080` and `taskkill //F //PID <PID>`).
* **Next Task:** Configure **Prompt Compression** inside the application. We noted that the reference project contains a `query_compressor_system_prompt.st` prompt resource, and we should check its logic to implement a clean compressor in the CampusGuide application.
