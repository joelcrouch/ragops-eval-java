package com.ragops.service;

import com.ragops.domain.EvaluationResult;
import com.ragops.domain.GoldenDataset;
import com.ragops.domain.RagStrategy;
import com.ragops.repository.EvaluationResultRepository;
import com.ragops.repository.GoldenDatasetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class RetrievalEvaluator {

    private static final Logger log = LoggerFactory.getLogger(RetrievalEvaluator.class);

    private final RetrievalService retrievalService;
    private final GoldenDatasetRepository goldenDatasetRepository;
    private final EvaluationResultRepository evaluationResultRepository;

    public RetrievalEvaluator(RetrievalService retrievalService, 
                              GoldenDatasetRepository goldenDatasetRepository, 
                              EvaluationResultRepository evaluationResultRepository) {
        this.retrievalService = retrievalService;
        this.goldenDatasetRepository = goldenDatasetRepository;
        this.evaluationResultRepository = evaluationResultRepository;
    }

    public void evaluateStrategy(RagStrategy strategy) {
        log.info("Starting retrieval evaluation for strategy: {}", strategy.getName());
        List<GoldenDataset> tests = goldenDatasetRepository.findAll();
        if (tests.isEmpty()) {
            log.warn("No golden dataset entries found for evaluation.");
            return;
        }

        int hits = 0;
        long totalLatency = 0;

        for (GoldenDataset test : tests) {
            long startTime = System.currentTimeMillis();
            List<Document> retrieved = retrievalService.retrieve(test.getPrompt(), strategy);
            long latency = System.currentTimeMillis() - startTime;
            totalLatency += latency;

            boolean isHit = retrieved.stream()
                    .anyMatch(doc -> {
                        String source = (String) doc.getMetadata().get("source");
                        return source != null && source.equals(test.getExpectedSource());
                    });
            
            if (isHit) {
                hits++;
            }
        }

        BigDecimal hitRate = BigDecimal.valueOf(hits)
                .divide(BigDecimal.valueOf(tests.size()), 3, RoundingMode.HALF_UP);
        
        EvaluationResult result = new EvaluationResult();
        result.setStrategy(strategy);
        result.setMetricType("HIT_RATE");
        result.setScore(hitRate);
        result.setLatencyMs(totalLatency / tests.size());
        result.setModelName("nomic-embed-text");
        
        evaluationResultRepository.save(result);
        log.info("Completed retrieval evaluation. Hit Rate: {}", hitRate);
    }
}
