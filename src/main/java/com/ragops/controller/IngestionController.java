package com.ragops.controller;

import com.ragops.domain.RagStrategy;
import com.ragops.repository.RagStrategyRepository;
import com.ragops.service.ChunkingService;
import com.ragops.service.DocumentLoaderService;
import com.ragops.service.EmbeddingIngestionService;
import org.springframework.ai.document.Document;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ingest")
public class IngestionController {

    private final DocumentLoaderService loaderService;
    private final ChunkingService chunkingService;
    private final EmbeddingIngestionService ingestionService;
    private final RagStrategyRepository strategyRepository;

    public IngestionController(DocumentLoaderService loaderService,
                               ChunkingService chunkingService,
                               EmbeddingIngestionService ingestionService,
                               RagStrategyRepository strategyRepository) {
        this.loaderService = loaderService;
        this.chunkingService = chunkingService;
        this.ingestionService = ingestionService;
        this.strategyRepository = strategyRepository;
    }

    @PostMapping("/all")
    public ResponseEntity<Map<String, String>> ingestAll(@RequestParam String directoryPath) {
        List<Document> rawDocs = loaderService.loadFromDirectory(directoryPath);
        List<RagStrategy> strategies = strategyRepository.findAll();

        for (RagStrategy strategy : strategies) {
            List<Document> chunks = chunkingService.chunk(rawDocs, strategy);
            ingestionService.ingest(chunks, strategy);
        }

        return ResponseEntity.ok(Map.of("status", "Ingested into " + strategies.size() + " strategies"));
    }
}
