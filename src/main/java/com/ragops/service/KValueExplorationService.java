package com.ragops.service;

import com.ragops.domain.EvaluationResult;
import com.ragops.domain.GoldenDataset;
import com.ragops.domain.RagStrategy;
import com.ragops.repository.EvaluationResultRepository;
import com.ragops.repository.GoldenDatasetRepository;
import com.ragops.repository.RagStrategyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class KValueExplorationService {

    private static final Logger log = LoggerFactory.getLogger(KValueExplorationService.class);

    private final RagStrategyRepository strategyRepository;
    private final RetrievalService retrievalService;
    private final GoldenDatasetRepository goldenDatasetRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final ChatClient chatClient;

    public KValueExplorationService(RagStrategyRepository strategyRepository,
                                    RetrievalService retrievalService,
                                    GoldenDatasetRepository goldenDatasetRepository,
                                    EvaluationResultRepository evaluationResultRepository,
                                    ChatClient.Builder chatClientBuilder) {
        this.strategyRepository = strategyRepository;
        this.retrievalService = retrievalService;
        this.goldenDatasetRepository = goldenDatasetRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.chatClient = chatClientBuilder.build();
    }

    public void exploreKValues(UUID strategyId, List<Integer> kValues) {
        RagStrategy baseStrategy = strategyRepository.findById(strategyId)
                .orElseThrow(() -> new RuntimeException("Strategy not found"));
        
        List<GoldenDataset> tests = goldenDatasetRepository.findAll();
        log.info("Starting K-Value Exploration for strategy: {} with {} questions", baseStrategy.getName(), tests.size());

        for (int k : kValues) {
            log.info("Testing K = {}", k);
            
            // Create a virtual strategy with the target K
            baseStrategy.setKValue(k);
            
            for (GoldenDataset test : tests) {
                long startTime = System.currentTimeMillis();
                
                // 1. Retrieval
                List<Document> context = retrievalService.retrieve(test.getPrompt(), baseStrategy);
                String contextStr = context.stream()
                        .map(Document::getText)
                        .collect(Collectors.joining("\n---\n"));

                // 2. Generation
                String generatedAnswer = chatClient.prompt()
                        .user(u -> u.text("""
                                Answer the question based only on the context provided.
                                If you don't know the answer, say "I don't know".
                                
                                Context:
                                {context}
                                
                                Question:
                                {question}
                                """)
                                .param("context", contextStr)
                                .param("question", test.getPrompt()))
                        .call()
                        .content();

                // 3. Score Similarity (LLM-as-a-judge)
                double score = judgeSimilarity(generatedAnswer, test.getExpectedAnswer());
                long latency = System.currentTimeMillis() - startTime;

                EvaluationResult result = new EvaluationResult();
                result.setStrategy(baseStrategy);
                result.setMetricType("K_EXPLORATION_K" + k);
                result.setScore(BigDecimal.valueOf(score).setScale(3, RoundingMode.HALF_UP));
                result.setLatencyMs(latency);
                result.setModelName("llama3.1");
                result.setTraceId(test.getId().toString());
                
                evaluationResultRepository.save(result);
            }
            log.info("Completed testing for K = {}", k);
        }
        log.info("K-Value Exploration Completed.");
    }

    private double judgeSimilarity(String generated, String expected) {
        String judgePrompt = """
            Rate the semantic similarity between the "Generated Answer" and the "Ideal Answer" on a scale from 0.0 to 1.0.
            Return ONLY the numerical score.
            
            Generated Answer: {generated}
            Ideal Answer: {expected}
            """;

        String response = chatClient.prompt()
                .user(u -> u.text(judgePrompt)
                        .param("generated", generated)
                        .param("expected", expected))
                .call()
                .content();
        
        try {
            return Double.parseDouble(response.trim().replaceAll("[^0-9.]", ""));
        } catch (Exception e) {
            return 0.0;
        }
    }
}
