package com.example.demo.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

@Service
public class IngestionService {

    private static final Logger logger = LoggerFactory.getLogger(IngestionService.class);

    private final VectorStore vectorStore;

    @Value("classpath:/data/report.pdf")
    private Resource pdfResource;

    public IngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void ingest() {
        if (!pdfResource.exists()) {
             logger.warn("PDF file not found at: " + pdfResource);
             return;
        }
        logger.info("Starting ingestion for: {}", pdfResource.getFilename());

        // 1. Load Documents
        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(pdfResource,
                org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig.builder()
                        .withPageTopMargin(0)
                        .withPageBottomMargin(0)
                        .build());
        List<Document> documents = pdfReader.get();
        logger.info("Loaded {} documents/pages", documents.size());

        // 2. Split/Chunk Documents
        // Increased chunk size to keep tables/comparisons together
        // Size: 1000 tokens (approx 3000-4000 chars), Overlap: 200
        TokenTextSplitter splitter = new TokenTextSplitter(1000, 350, 10, 10000, true, List.of('.', '?', '!', '\n'));
        List<Document> chunks = splitter.apply(documents);
        logger.info("Split into {} chunks (resized for context)", chunks.size());

        // 3. Store in Vector Database
        vectorStore.add(chunks);
        logger.info("Ingestion complete.");
    }
}
