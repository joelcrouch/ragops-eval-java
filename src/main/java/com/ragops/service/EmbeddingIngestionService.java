package com.ragops.service;

import com.ragops.domain.RagStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmbeddingIngestionService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingIngestionService.class);

    private final VectorStore vectorStore;

    public EmbeddingIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int ingest(List<Document> chunks, RagStrategy strategy) {
        log.info("Embedding and ingesting {} chunks for strategy '{}'",
                chunks.size(), strategy.getName());

        chunks.forEach(chunk -> 
            chunk.getMetadata().put("strategyId", strategy.getId().toString())
        );

        vectorStore.add(chunks);
        log.info("Successfully stored {} chunks in pgvector", chunks.size());
        return chunks.size();
    }
}