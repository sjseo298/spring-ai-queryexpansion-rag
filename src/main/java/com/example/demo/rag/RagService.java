package com.example.demo.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RagService {

    private static final Logger logger = LoggerFactory.getLogger(RagService.class);

    private final QueryExpansionService queryExpansionService;
    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    @Value("classpath:/prompts/qa.st")
    private Resource qaPromptTemplate;

    public RagService(QueryExpansionService queryExpansionService, VectorStore vectorStore, ChatClient.Builder chatClientBuilder) {
        this.queryExpansionService = queryExpansionService;
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.build();
    }

    public String retrieveAndGenerate(String userQuery) {
        // 1. Expand Query
        List<String> queries = queryExpansionService.expandQuery(userQuery);

        // 2. Retrieve Documents for each query
        Map<String, Document> uniqueDocuments = new HashMap<>();
        
        for (String q : queries) {
            // Increased TopK to ensure we catch the summary tables, matches can be lower score
            List<Document> docs = vectorStore.similaritySearch(
                    SearchRequest.builder().query(q).topK(5).build()
            );
            
            for (Document doc : docs) {
                // Deduplicate by ID
                uniqueDocuments.putIfAbsent(doc.getId(), doc);
            }
        }
        
        List<Document> consolidatedDocs = new ArrayList<>(uniqueDocuments.values());
        logger.info("Retrieved {} unique documents from multi-query expansion", consolidatedDocs.size());
        
        consolidatedDocs.forEach(doc -> 
            logger.info("Doc ID: {}, Content Preview: {}", doc.getId(), doc.getText().substring(0, Math.min(doc.getText().length(), 100)).replace("\n", " "))
        );

        // 3. Generate Answer
        String context = consolidatedDocs.stream()
                .map(Document::getText)
                .collect(Collectors.joining(System.lineSeparator() + "---" + System.lineSeparator()));

        return chatClient.prompt()
                .user(u -> u.text(qaPromptTemplate)
                        .param("context", context)
                        .param("query", userQuery))
                .call()
                .content();
    }
}
