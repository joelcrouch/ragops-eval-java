package com.ragops.service;

import com.ragops.domain.RagStrategy;
import com.ragops.repository.RagStrategyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExplorationService {

    private static final Logger log = LoggerFactory.getLogger(ExplorationService.class);

    private final RagStrategyRepository strategyRepository;
    private final DocumentLoaderService loaderService;
    private final ChunkingService chunkingService;
    private final EmbeddingIngestionService ingestionService;
    private final RetrievalEvaluator retrievalEvaluator;
    private final SemanticEvaluator semanticEvaluator;

    public ExplorationService(RagStrategyRepository strategyRepository,
                              DocumentLoaderService loaderService,
                              ChunkingService chunkingService,
                              EmbeddingIngestionService ingestionService,
                              RetrievalEvaluator retrievalEvaluator,
                              SemanticEvaluator semanticEvaluator) {
        this.strategyRepository = strategyRepository;
        this.loaderService = loaderService;
        this.chunkingService = chunkingService;
        this.ingestionService = ingestionService;
        this.retrievalEvaluator = retrievalEvaluator;
        this.semanticEvaluator = semanticEvaluator;
    }

    public void runGridSearch(String directoryPath, List<Integer> sizes, List<Integer> overlaps) {
        log.info("Starting Grid Search exploration for {} sizes and {} overlaps", sizes.size(), overlaps.size());
        
        List<Document> rawDocs = loaderService.loadFromDirectory(directoryPath);

        for (int size : sizes) {
            for (int overlap : overlaps) {
                // 1. Create and Save Strategy
                String name = "exp-" + size + "-" + overlap;
                log.info("Testing Strategy: {}", name);
                
                RagStrategy strategy = new RagStrategy();
                strategy.setName(name);
                strategy.setChunkSize(size);
                strategy.setOverlap(overlap);
                strategy.setKValue(5); // Default k=5 for now
                strategy = strategyRepository.save(strategy);

                try {
                    // 2. Ingest
                    List<Document> chunks = chunkingService.chunk(rawDocs, strategy);
                    ingestionService.ingest(chunks, strategy);

                    // 3. Evaluate
                    log.info("Evaluating Retrieval for {}", name);
                    retrievalEvaluator.evaluateStrategy(strategy);
                    
                    log.info("Evaluating Semantics for {}", name);
                    semanticEvaluator.evaluateStrategy(strategy);
                    
                    log.info("Successfully completed exploration for {}", name);
                } catch (Exception e) {
                    log.error("Failed exploration for strategy {}: {}", name, e.getMessage());
                }
            }
        }
        log.info("Grid Search Exploration Completed.");
    }
}
