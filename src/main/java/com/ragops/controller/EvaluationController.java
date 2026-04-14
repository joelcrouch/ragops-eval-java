package com.ragops.controller;

import com.ragops.domain.GoldenDataset;
import com.ragops.domain.RagStrategy;
import com.ragops.repository.GoldenDatasetRepository;
import com.ragops.repository.RagStrategyRepository;
import com.ragops.service.DocumentLoaderService;
import com.ragops.service.GoldenDatasetGenerator;
import com.ragops.service.RetrievalEvaluator;
import com.ragops.service.SemanticEvaluator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/eval")
public class EvaluationController {

    private final RagStrategyRepository strategyRepository;
    private final RetrievalEvaluator retrievalEvaluator;
    private final SemanticEvaluator semanticEvaluator;
    private final GoldenDatasetGenerator goldenDatasetGenerator;
    private final DocumentLoaderService documentLoaderService;
    private final GoldenDatasetRepository goldenDatasetRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private final com.ragops.service.ExplorationService explorationService;
    private final com.ragops.service.KValueExplorationService kValueExplorationService;

    public EvaluationController(RagStrategyRepository strategyRepository, 
                               RetrievalEvaluator retrievalEvaluator, 
                               SemanticEvaluator semanticEvaluator,
                               GoldenDatasetGenerator goldenDatasetGenerator, 
                               DocumentLoaderService documentLoaderService,
                               GoldenDatasetRepository goldenDatasetRepository,
                               org.springframework.jdbc.core.JdbcTemplate jdbcTemplate,
                               com.ragops.service.ExplorationService explorationService,
                               com.ragops.service.KValueExplorationService kValueExplorationService) {
        this.strategyRepository = strategyRepository;
        this.retrievalEvaluator = retrievalEvaluator;
        this.semanticEvaluator = semanticEvaluator;
        this.goldenDatasetGenerator = goldenDatasetGenerator;
        this.documentLoaderService = documentLoaderService;
        this.goldenDatasetRepository = goldenDatasetRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.explorationService = explorationService;
        this.kValueExplorationService = kValueExplorationService;
    }

    @PostMapping("/explore-k/{strategyId}")
    public ResponseEntity<String> exploreK(@PathVariable UUID strategyId) {
        List<Integer> kValues = List.of(3, 5, 8, 10, 15, 20);
        
        new Thread(() -> kValueExplorationService.exploreKValues(strategyId, kValues)).start();
        
        return ResponseEntity.ok("K-Value Exploration started for values: " + kValues + ". Watch logs for progress.");
    }

    @PostMapping("/explore")
    public ResponseEntity<String> explore(@RequestParam String directoryPath) {
        List<Integer> sizes = List.of(256, 512, 1024, 2048);
        List<Integer> overlaps = List.of(30, 50, 100, 200);
        
        // Run in a separate thread to avoid HTTP timeout
        new Thread(() -> explorationService.runGridSearch(directoryPath, sizes, overlaps)).start();
        
        return ResponseEntity.ok("Exploration started for " + (sizes.size() * overlaps.size()) + " combinations. Watch logs for progress.");
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<Map<String, Object>>> getLeaderboard() {
        String sql = """
            SELECT s.name as strategy_name, 
                   er.metric_type, 
                   AVG(er.score) as avg_score, 
                   AVG(er.latency_ms) as avg_latency,
                   COUNT(er.id) as sample_count
            FROM evaluation_results er
            JOIN rag_strategies s ON er.strategy_id = s.id
            GROUP BY s.name, er.metric_type
            ORDER BY er.metric_type, avg_score DESC
            """;
        return ResponseEntity.ok(jdbcTemplate.queryForList(sql));
    }

    @PostMapping("/generate-dataset")
    public ResponseEntity<String> generateDataset(@RequestParam String directoryPath, @RequestParam int count) {
        var documents = documentLoaderService.loadFromDirectory(directoryPath);
        goldenDatasetGenerator.generate(documents, count);
        return ResponseEntity.ok("Generated " + count + " golden dataset entries.");
    }

    @PostMapping("/prompt")
    public ResponseEntity<GoldenDataset> addPrompt(@RequestBody GoldenDataset entry) {
        return ResponseEntity.ok(goldenDatasetRepository.save(entry));
    }

    @PostMapping("/run/{strategyId}")
    public ResponseEntity<String> runEval(@PathVariable UUID strategyId, @RequestParam(defaultValue = "both") String type) {
        RagStrategy strategy = strategyRepository.findById(strategyId)
                .orElseThrow(() -> new RuntimeException("Strategy not found"));
        
        if ("retrieval".equals(type) || "both".equals(type)) {
            retrievalEvaluator.evaluateStrategy(strategy);
        }
        if ("semantic".equals(type) || "both".equals(type)) {
            semanticEvaluator.evaluateStrategy(strategy);
        }
        
        return ResponseEntity.ok("Evaluation completed for strategy: " + strategy.getName());
    }

    @PostMapping("/run-all")
    public ResponseEntity<Map<String, String>> runAllEvals() {
        List<RagStrategy> strategies = strategyRepository.findAll();
        for (RagStrategy strategy : strategies) {
            retrievalEvaluator.evaluateStrategy(strategy);
            semanticEvaluator.evaluateStrategy(strategy);
        }
        return ResponseEntity.ok(Map.of("status", "Evaluation triggered for " + strategies.size() + " strategies"));
    }
}
