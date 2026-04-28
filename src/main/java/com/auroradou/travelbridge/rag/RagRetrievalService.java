package com.auroradou.travelbridge.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagRetrievalService {

    private final VectorStore vectorStore;

    public List<Document> retrieve(String query, int topK) {
        return retrieve(query, topK, null);
    }

    public List<Document> retrieve(String query, int topK, Set<String> categories) {
        SearchRequest.Builder builder = SearchRequest.builder()
            .query(query)
            .topK(topK);
        if (categories != null && !categories.isEmpty()) {
            FilterExpressionBuilder filterBuilder = new FilterExpressionBuilder();
            Filter.Expression expression = filterBuilder.in("category", categories.toArray()).build();
            builder.filterExpression(expression);
        }
        List<Document> results = vectorStore.similaritySearch(builder.build());
        log.info("RAG retrieved {} docs for query='{}' categories={}",
            results == null ? 0 : results.size(), truncate(query), categories);
        return results == null ? List.of() : results;
    }

    private String truncate(String value) {
        return value == null ? "" : (value.length() > 60 ? value.substring(0, 60) + "..." : value);
    }
}
