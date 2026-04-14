// package com.ragops.service;

// import org.springframework.ai.document.Document;
// import org.springframework.ai.reader.TextReader;
// import org.springframework.core.io.Resource;
// import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
// import org.springframework.stereotype.Service;

// import java.io.IOException;
// import java.util.ArrayList;
// import java.util.List;

// @Service
// public class DocumentLoaderService {
    
//     private final PathMatchingResourcePatternResolver resolver = 
//         new PathMatchingResourcePatternResolver();

//     public List<Document> loadFromDirectory(String directoryPath) throws IOException {
//         Resource[] resources = resolver.getResources("file:" + directoryPath + "/*.txt");
//         List<Document> documents = new ArrayList<>();
//         for (Resource resouce : resources) {
//             TextReader reader = new TextReader(resouce);
//             documents.addAll(reader.get());
//         }
//         return documents;
//     }
   
// }

package com.ragops.service;

import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class DocumentLoaderService {

    private static final Logger log = LoggerFactory.getLogger(DocumentLoaderService.class);

    private final PathMatchingResourcePatternResolver resolver =
            new PathMatchingResourcePatternResolver();

    public List<Document> loadFromDirectory(String directoryPath) {
        List<Document> documents = new ArrayList<>();

        String[] patterns = {"/**/*.txt", "/**/*.pdf", "/**/*.html", "/**/*.htm"};

        List<Resource> resources = new ArrayList<>();
        for (String pattern : patterns) {
            try {
                resources.addAll(Arrays.asList(
                        resolver.getResources("file:" + directoryPath + pattern)
                ));
            } catch (Exception ignored) {}
        }

        for (Resource resource : resources) {
            try {
                List<Document> docs = readResource(resource);
                for (Document doc : docs) {
                    enrichMetadata(doc, resource);
                    documents.add(doc);
                }
            } catch (Exception e) {
                log.warn("Failed to process: {}", resource.getFilename(), e);
            }
        }

        return documents;
    }

    private List<Document> readResource(Resource resource) throws Exception {
        String filename = resource.getFilename().toLowerCase();

        if (filename.endsWith(".txt")) {
            return new TextReader(resource).get();
        }
        if (filename.endsWith(".pdf")) {
            return new PagePdfDocumentReader(resource).get();
        }
        if (filename.endsWith(".html") || filename.endsWith(".htm")) {
            return readHtml(resource);
        }
        return List.of();
    }

    private List<Document> readHtml(Resource resource) throws Exception {
        try (InputStream is = resource.getInputStream()) {
            org.jsoup.nodes.Document html = Jsoup.parse(is, "UTF-8", "");
            html.select("script, style, nav, footer, header, aside").remove();
            String text = html.body().text();
            return List.of(new Document(text));
        }
    }

    private void enrichMetadata(Document doc, Resource resource) {
        String filename = resource.getFilename();
        doc.getMetadata().put("source", filename);
        doc.getMetadata().put("file_type", getFileType(filename));
    }

    private String getFileType(String filename) {
        if (filename.endsWith(".pdf")) return "pdf";
        if (filename.endsWith(".txt")) return "txt";
        if (filename.endsWith(".html") || filename.endsWith(".htm")) return "html";
        return "unknown";
    }
}