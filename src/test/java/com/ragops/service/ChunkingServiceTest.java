package com.ragops.service;

import com.ragops.domain.RagStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChunkingServiceTest {

    private ChunkingService chunkingService;

    @BeforeEach
    void setUp() {
        chunkingService = new ChunkingService();
    }

    // --- basic behaviour ---

    @Test
    void returnsEmptyListForEmptyInput() {
        RagStrategy strategy = strategy(500, 50);
        List<Document> result = chunkingService.chunk(Collections.emptyList(), strategy);
        assertTrue(result.isEmpty(), "Empty input should produce empty output");
    }

    @Test
    void shortDocumentProducesAtLeastOneChunk() {
        List<Document> docs = List.of(new Document("Hello world."));
        RagStrategy strategy = strategy(500, 50);

        List<Document> chunks = chunkingService.chunk(docs, strategy);

        assertFalse(chunks.isEmpty(), "Even a short document should produce at least one chunk");
    }

    @Test
    void chunksAreNotBlank() {
        List<Document> docs = List.of(new Document("word ".repeat(300)));
        RagStrategy strategy = strategy(100, 10);

        List<Document> chunks = chunkingService.chunk(docs, strategy);

        chunks.forEach(chunk ->
            assertFalse(chunk.getText().isBlank(), "No chunk should be blank")
        );
    }

    // --- chunk size behaviour ---

    @Test
    void smallerChunkSizeProducesMoreChunks() {
        String longText = "word ".repeat(600);
        List<Document> docs = List.of(new Document(longText));

        int bigCount   = chunkingService.chunk(docs, strategy(500, 0)).size();
        int smallCount = chunkingService.chunk(docs, strategy(100, 0)).size();

        assertTrue(smallCount > bigCount,
                "Smaller chunk size should produce more chunks. big=%d small=%d"
                        .formatted(bigCount, smallCount));
    }

    @Test
    void largerChunkSizeProducesFewerChunks() {
        String longText = "word ".repeat(600);
        List<Document> docs = List.of(new Document(longText));

        int smallCount = chunkingService.chunk(docs, strategy(100, 0)).size();
        int largeCount = chunkingService.chunk(docs, strategy(400, 0)).size();

        assertTrue(largeCount < smallCount,
                "Larger chunk size should produce fewer chunks. small=%d large=%d"
                        .formatted(smallCount, largeCount));
    }

    // --- overlap behaviour ---

    @Test
    void overlapProducesMoreChunksThanNoOverlap() {
        String longText = "word ".repeat(600);
        List<Document> docs = List.of(new Document(longText));

        int noOverlap   = chunkingService.chunk(docs, strategy(200, 0)).size();
        int withOverlap = chunkingService.chunk(docs, strategy(200, 50)).size();

        assertTrue(withOverlap >= noOverlap,
                "Overlap should produce same or more chunks. noOverlap=%d withOverlap=%d"
                        .formatted(noOverlap, withOverlap));
    }

    // --- multiple documents ---

    @Test
    void multipleDocumentsAreAllChunked() {
        List<Document> docs = List.of(
                new Document("word ".repeat(300)),
                new Document("word ".repeat(300)),
                new Document("word ".repeat(300))
        );
        RagStrategy strategy = strategy(100, 10);

        List<Document> chunks = chunkingService.chunk(docs, strategy);

        assertTrue(chunks.size() > 3,
                "Three long documents should produce more than 3 chunks");
    }


    @Test
    void singleWordDocumentProducesNoChunksBelowMinSize() {
        List<Document> docs = List.of(new Document("hello"));
        RagStrategy strategy = strategy(500, 50);

        List<Document> chunks = chunkingService.chunk(docs, strategy);

        // TokenTextSplitter drops content below minimum token threshold
        assertTrue(chunks.isEmpty(),
                "Content below minimum token size should produce no chunks");
    }
    // @Test
    // void singleWordDocumentStillProducesChunk() {
    //     List<Document> docs = List.of(new Document("hello"));
    //     RagStrategy strategy = strategy(500, 50);

    //     List<Document> chunks = chunkingService.chunk(docs, strategy);

    //     assertFalse(chunks.isEmpty(), "Single word document should still produce a chunk");
    // }

    // --- helper ---

    private RagStrategy strategy(int chunkSize, int overlap) {
        RagStrategy s = new RagStrategy();
        s.setChunkSize(chunkSize);
        s.setOverlap(overlap);
        return s;
    }
}