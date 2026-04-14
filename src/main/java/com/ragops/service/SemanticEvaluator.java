package com.ragops.service;

import com.ragops.domain.EvaluationResult;
import com.ragops.domain.GoldenDataset;
import com.ragops.domain.RagStrategy;
import com.ragops.repository.EvaluationResultRepository;
import com.ragops.repository.GoldenDatasetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SemanticEvaluator {

    private static final Logger log = LoggerFactory.getLogger(SemanticEvaluator.class);

    private final RetrievalService retrievalService;
    private final GoldenDatasetRepository goldenDatasetRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final ChatClient chatClient;

    public SemanticEvaluator(RetrievalService retrievalService, 
                            GoldenDatasetRepository goldenDatasetRepository, 
                            EvaluationResultRepository evaluationResultRepository,
                            ChatClient.Builder chatClientBuilder) {
        this.retrievalService = retrievalService;
        this.goldenDatasetRepository = goldenDatasetRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.chatClient = chatClientBuilder.build();
    }

    public void evaluateStrategy(RagStrategy strategy) {
        log.info("Starting semantic evaluation for strategy: {}", strategy.getName());
        List<GoldenDataset> tests = goldenDatasetRepository.findAll();
        if (tests.isEmpty()) return;

        for (GoldenDataset test : tests) {
            long startTime = System.currentTimeMillis();
            
            // 1. Retrieve context
            List<Document> context = retrievalService.retrieve(test.getPrompt(), strategy);
            String contextStr = context.stream()
                    .map(Document::getText)
                    .collect(Collectors.joining("\n---\n"));

            // 2. Generate answer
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

            // 3. Compare with ideal answer (LLM-as-a-judge)
            double score = judgeSimilarity(generatedAnswer, test.getExpectedAnswer());
            long latency = System.currentTimeMillis() - startTime;

            EvaluationResult result = new EvaluationResult();
            result.setStrategy(strategy);
            result.setMetricType("SEMANTIC_SIMILARITY");
            result.setScore(BigDecimal.valueOf(score).setScale(3, RoundingMode.HALF_UP));
            result.setLatencyMs(latency);
            result.setModelName("llama3.1");
            result.setTraceId(test.getId().toString());
            
            evaluationResultRepository.save(result);
        }
        log.info("Completed semantic evaluation for strategy: {}", strategy.getName());
    }

    private double judgeSimilarity(String generated, String expected) {
        String judgePrompt = """
            Rate the semantic similarity between the "Generated Answer" and the "Ideal Answer" on a scale from 0.0 to 1.0.
            1.0 means they convey the exact same meaning, even if the wording is different.
            0.0 means they are completely unrelated.
            
            Generated Answer: {generated}
            Ideal Answer: {expected}
            
            Return ONLY the numerical score.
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
            log.error("Failed to parse judge score: {}", response);
            return 0.0;
        }
    }
}
