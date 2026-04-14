package com.ragops.service;

import com.ragops.domain.RagStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChunkingService {
    private static final Logger log= LoggerFactory.getLogger(ChunkingService.class);

    public List<Document> chunk(List<Document> documents, RagStrategy strategy) {
        log.info("Chunking {} documents with chunksize = {} overlap = {}", 
                documents.size(), strategy.getChunkSize(), strategy.getOverlap());

        TokenTextSplitter splitter = new TokenTextSplitter(
            strategy.getChunkSize(),
            strategy.getOverlap(),
            5, 10000, true
        );

        List<Document> chunks =splitter.apply(documents);
        log.info("Produced {} chunks", chunks.size());
        return chunks;
    }
}
