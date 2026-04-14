# RAG Optimization Engine

An automated evaluation pipeline for optimizing Retrieval-Augmented Generation (RAG) systems. This tool moves beyond "vibes-based" development by running systematic grid searches across chunking strategies and retrieval depths to find the mathematical "sweet spot" for your specific documentation.
You can see a 'walk-through' example and explanation here: https://coderuncookies.vercel.app/blog/rag_optimization.  

## 🚀 Overview

- **Multi-Strategy Ingestion:** Benchmarks 18+ different chunking/overlap configurations simultaneously.
- **AI-Generated Ground Truth:** Autonomously generates a "Golden Dataset" of 100+ expert Q&A pairs from your PDFs.
- **LLM-as-a-Judge:** Uses local LLMs to score semantic similarity and retrieval hit rates.
- **Hyperparameter Tuning:** Automates K-value exploration to identify the "Context Ceiling."
- **100% Local:** Powered by Ollama, Spring Boot, and PostgreSQL (pgvector). Zero API costs.

---

## 🛠️ Prerequisites

1.  **Docker & Docker Compose**
2.  **Java 17+**
3.  **Ollama** (Running on your host machine)
    -   `ollama pull llama3.1` (The Judge/Generator)
    -   `ollama pull nomic-embed-text` (The Indexer)

---

## 🚦 Getting Started

### 1. Start Infrastructure
Start the PostgreSQL database with the `pgvector` extension:
```bash
docker compose up -d
```

### 2. Run the Application
```bash
mvn clean spring-boot:run
```
*Verify health at: `http://localhost:8081/health`*

---

## 🧪 The Evaluation Workflow

### Phase 1: Bootstrap Strategies & Indexing
Create the 16-strategy grid search and index your documents:
```bash
# Point to your directory of PDFs
curl -X POST "http://localhost:8081/api/eval/explore?directoryPath=/path/to/your/pdfs"
```

### Phase 2: Generate the Golden Dataset (The "Exam")
Create 100 ground-truth questions based on your library:
```bash
curl -X POST "http://localhost:8081/api/eval/generate-dataset?directoryPath=/path/to/your/pdfs&count=100"
```

### Phase 3: Run the Full Evaluation
Grade all strategies against the exam (This can take several hours on a laptop GPU):
```bash
curl -X POST "http://localhost:8081/api/eval/run-all"
```

---

## 📊 Monitoring & Results

### Watch Progress (SQL)
Monitor how many evaluations have been completed:
```bash
docker exec -it ragops-postgres psql -U ragops -d ragops -c "SELECT COUNT(*) FROM evaluation_results;"
```

### View the Leaderboard (API)
Identify the winning chunking strategy:
```bash
curl -G "http://localhost:8081/api/eval/leaderboard" | jq .
```

---

## 🔬 Advanced: K-Value Exploration
Once you identify a winning strategy, optimize its retrieval depth (K):
```bash
# Get the ID of your winner from the leaderboard, then:
curl -X POST "http://localhost:8081/api/eval/explore-k/<WINNER_ID>"
```

---

## 📜 Findings from Technical Data (Docker/Terraform)  
These are findings from our results where i used two o'reilly books as src material.  YMMV.
- **The Winner:** 256-character chunks with 200-character overlap (High Precision).
- **The Ceiling:** Accuracy peaked at **K=15**.
- **The Collapse:** Accuracy plummeted by **13% at K=20** due to noise injection (Lost in the Middle).

---

## 🛠️ Tech Stack
- **Framework:** Spring Boot / Spring AI
- **Database:** PostgreSQL + pgvector
- **LLM Orchestration:** Ollama
- **Models:** Llama 3.1, Nomic-Embed-Text
