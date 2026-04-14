package com.ragops.service;

import com.ragops.domain.RagStrategy;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RetrievalService {

    private final VectorStore vectorStore;

    public RetrievalService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public List<Document> retrieve(String query, RagStrategy strategy) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        Filter.Expression filter = b.eq("strategyId", strategy.getId().toString()).build();

        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(strategy.getKValue())
                .filterExpression(filter)
                .build();

        return vectorStore.similaritySearch(request);
    }
}
