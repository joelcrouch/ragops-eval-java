package com.ragops.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.io.File;
import java.net.URL;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentLoaderServiceTest {

    private DocumentLoaderService service;
    private String testDataPath;

    @BeforeEach
    void setUp() {
        service = new DocumentLoaderService();
        URL resource = getClass().getClassLoader().getResource("test-data");
        assertNotNull(resource, "test-data folder must exist in src/test/resources");
        testDataPath = new File(resource.getFile()).getAbsolutePath();
    }

    // --- loadFromDirectory ---

    @Test
    void loadsAllSupportedFileTypes() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        // txt = 1 doc, html = 1 doc, pdf = 1+ docs
        assertTrue(docs.size() >= 3,
                "Should load at least one document per file, got: " + docs.size());
    }

    @Test
    void returnsEmptyListForEmptyDirectory() throws Exception {
        File emptyDir = new File(System.getProperty("java.io.tmpdir"), "ragops-empty-test");
        emptyDir.mkdirs();
        List<Document> docs = service.loadFromDirectory(emptyDir.getAbsolutePath());
        assertTrue(docs.isEmpty(), "Empty directory should return empty list");
    }

    @Test
    void doesNotThrowWhenDirectoryDoesNotExist() {
        assertDoesNotThrow(() ->
            service.loadFromDirectory("/tmp/ragops-nonexistent-dir-xyz")
        );
    }

    // --- txt loading ---

    @Test
    void txtDocumentHasContent() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        Document txtDoc = docs.stream()
                .filter(d -> "txt".equals(d.getMetadata().get("file_type")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No txt document found"));

        assertFalse(txtDoc.getText().isBlank(), "txt document should have content");
        assertTrue(txtDoc.getText().contains("sample text document"),
                "txt content should match file contents");
    }

    @Test
    void txtDocumentHasCorrectMetadata() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        Document txtDoc = docs.stream()
                .filter(d -> "txt".equals(d.getMetadata().get("file_type")))
                .findFirst()
                .orElseThrow();

        assertEquals("sample.txt", txtDoc.getMetadata().get("source"));
        assertEquals("txt", txtDoc.getMetadata().get("file_type"));
    }

    // --- html loading ---

    @Test
    void htmlDocumentStripsNoiseElements() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        Document htmlDoc = docs.stream()
                .filter(d -> "html".equals(d.getMetadata().get("file_type")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No html document found"));

        String text = htmlDoc.getText();
        assertFalse(text.contains("nav content should be stripped"),
                "nav content should be removed");
        assertFalse(text.contains("header should be stripped"),
                "header content should be removed");
        assertFalse(text.contains("footer should be stripped"),
                "footer content should be removed");
        assertFalse(text.contains("alert("),
                "script content should be removed");
    }

    @Test
    void htmlDocumentKeepsMainContent() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        Document htmlDoc = docs.stream()
                .filter(d -> "html".equals(d.getMetadata().get("file_type")))
                .findFirst()
                .orElseThrow();

        assertTrue(htmlDoc.getText().contains("main content we want to keep"),
                "Main body content should be preserved");
    }

    @Test
    void htmlDocumentHasCorrectMetadata() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        Document htmlDoc = docs.stream()
                .filter(d -> "html".equals(d.getMetadata().get("file_type")))
                .findFirst()
                .orElseThrow();

        assertEquals("sample.html", htmlDoc.getMetadata().get("source"));
        assertEquals("html", htmlDoc.getMetadata().get("file_type"));
    }

    // --- pdf loading ---

    @Test
    void pdfDocumentHasContent() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        List<Document> pdfDocs = docs.stream()
                .filter(d -> "pdf".equals(d.getMetadata().get("file_type")))
                .toList();

        assertFalse(pdfDocs.isEmpty(), "Should load at least one PDF document");
        pdfDocs.forEach(doc ->
            assertFalse(doc.getText().isBlank(), "PDF document content should not be blank")
        );
    }

    @Test
    void pdfDocumentHasCorrectMetadata() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        Document pdfDoc = docs.stream()
                .filter(d -> "pdf".equals(d.getMetadata().get("file_type")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No pdf document found"));

        assertEquals("sample.pdf", pdfDoc.getMetadata().get("source"));
        assertEquals("pdf", pdfDoc.getMetadata().get("file_type"));
    }

    // --- metadata ---

    @Test
    void allDocumentsHaveSourceAndFileTypeMetadata() {
        List<Document> docs = service.loadFromDirectory(testDataPath);
        for (Document doc : docs) {
            assertNotNull(doc.getMetadata().get("source"),
                    "Every document must have a source metadata field");
            assertNotNull(doc.getMetadata().get("file_type"),
                    "Every document must have a file_type metadata field");
        }
    }
}