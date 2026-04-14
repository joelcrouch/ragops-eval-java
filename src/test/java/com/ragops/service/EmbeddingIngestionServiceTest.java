package com.ragops.service;

import com.ragops.domain.RagStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class EmbeddingIngestionServiceTest {

    private VectorStore vectorStore;
    private EmbeddingIngestionService service;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        service = new EmbeddingIngestionService(vectorStore);
    }

    @Test
    void returnsCorrectChunkCount() {
        RagStrategy strategy = strategy();
        List<Document> chunks = List.of(
                new Document("chunk one"),
                new Document("chunk two"),
                new Document("chunk three")
        );

        int count = service.ingest(chunks, strategy);

        assertEquals(3, count, "Should return the number of chunks ingested");
    }

    @Test
    void callsVectorStoreWithAllChunks() {
        RagStrategy strategy = strategy();
        List<Document> chunks = List.of(
                new Document("chunk one"),
                new Document("chunk two")
        );

        service.ingest(chunks, strategy);

        verify(vectorStore, times(1)).add(chunks);
    }

    @Test
    void tagsEveryChunkWithStrategyId() {
        RagStrategy strategy = strategy();
        List<Document> chunks = List.of(
                new Document("chunk one"),
                new Document("chunk two")
        );

        service.ingest(chunks, strategy);

        chunks.forEach(chunk ->
            assertEquals(
                strategy.getId().toString(),
                chunk.getMetadata().get("strategyId"),
                "Every chunk must be tagged with the strategyId"
            )
        );
    }

    @Test
    void returnsZeroForEmptyChunkList() {
        RagStrategy strategy = strategy();

        int count = service.ingest(List.of(), strategy);

        assertEquals(0, count, "Empty chunk list should return 0");
        verify(vectorStore, times(1)).add(List.of());
    }

    @Test
    void strategyIdTagIsCorrectUUID() {
        UUID expectedId = UUID.randomUUID();
        RagStrategy strategy = strategy();
        strategy.setId(expectedId);

        List<Document> chunks = List.of(new Document("some text"));
        service.ingest(chunks, strategy);

        assertEquals(expectedId.toString(),
                chunks.get(0).getMetadata().get("strategyId"));
    }

    private RagStrategy strategy() {
        RagStrategy s = new RagStrategy();
        s.setId(UUID.randomUUID());
        s.setName("test-strategy");
        s.setChunkSize(500);
        s.setOverlap(50);
        return s;
    }
}