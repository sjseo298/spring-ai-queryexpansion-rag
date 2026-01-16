package com.example.demo.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class QueryExpansionService {

    private static final Logger logger = LoggerFactory.getLogger(QueryExpansionService.class);
    private final ChatClient chatClient;

    @Value("classpath:/prompts/multi-query.st")
    private Resource promptTemplate;

    public QueryExpansionService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public List<String> expandQuery(String originalQuery) {
        logger.info("Expanding query: {}", originalQuery);

        BeanOutputConverter<MultiQueryResponse> converter = new BeanOutputConverter<>(MultiQueryResponse.class);
        String format = converter.getFormat();

        MultiQueryResponse response = chatClient.prompt()
                .user(u -> u.text(promptTemplate)
                        .param("query", originalQuery)
                        .param("format", format))
                .call()
                .entity(MultiQueryResponse.class);

        if (response == null || response.questions() == null) {
            logger.warn("Failed to generate multi-queries, returning original only.");
            return List.of(originalQuery);
        }

        // Return original query + generated queries
        List<String> allQueries = new ArrayList<>();
        allQueries.add(originalQuery);
        allQueries.addAll(response.questions());
        
        logger.info("Generated {} queries total: {}", allQueries.size(), allQueries);
        return allQueries;
    }
}
