package com.ragops.service;

import com.ragops.domain.GoldenDataset;
import com.ragops.repository.GoldenDatasetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GoldenDatasetGenerator {

    private static final Logger log = LoggerFactory.getLogger(GoldenDatasetGenerator.class);

    private final ChatClient chatClient;
    private final GoldenDatasetRepository goldenDatasetRepository;

    public GoldenDatasetGenerator(ChatClient.Builder chatClientBuilder, GoldenDatasetRepository goldenDatasetRepository) {
        this.chatClient = chatClientBuilder.build();
        this.goldenDatasetRepository = goldenDatasetRepository;
    }

    public void generate(List<Document> documents, int count) {
        log.info("Generating {} golden dataset entries from {} documents", count, documents.size());
        
        for (int i = 0; i < count; i++) {
            Document doc = documents.get(i % documents.size());
            
            String systemPrompt = "You are a helpful assistant that generates high-quality question-answer pairs for RAG evaluation.";
            String userPrompt = """
                Based on the following text, create a question and its ideal answer.
                The question should be something a user would realistically ask about the content.
                The answer should be comprehensive and based solely on the text provided.
                
                Format your response as:
                QUESTION: [Your question]
                ANSWER: [Your answer]
                
                Text:
                {text}
                """;

            String response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(u -> u.text(userPrompt).param("text", doc.getText()))
                    .call()
                    .content();

            try {
                String question = extractValue(response, "QUESTION:");
                String answer = extractValue(response, "ANSWER:");
                
                if (question != null && answer != null) {
                    GoldenDataset entry = new GoldenDataset();
                    entry.setPrompt(question);
                    entry.setExpectedAnswer(answer);
                    entry.setExpectedSource((String) doc.getMetadata().get("source"));
                    goldenDatasetRepository.save(entry);
                }
            } catch (Exception e) {
                log.error("Failed to generate golden dataset entry from response: {}", response, e);
            }
        }
    }

    private String extractValue(String text, String prefix) {
        int start = text.indexOf(prefix);
        if (start == -1) return null;
        start += prefix.length();
        int end = text.indexOf("ANSWER:", start); // If extracting QUESTION, stop at ANSWER
        if (prefix.equals("ANSWER:")) end = -1; // If extracting ANSWER, go to end
        
        if (end == -1) {
             end = text.indexOf("\n", start);
             if (end == -1) end = text.length();
        }
        
        // Refined extraction for multiline answers
        if (prefix.equals("ANSWER:")) {
            return text.substring(start).trim();
        } else {
            return text.substring(start, end).trim();
        }
    }
}
