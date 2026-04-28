package com.auroradou.travelbridge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Service
@Order(1) // Run first
public class DocumentIngestionService implements ApplicationRunner {

    private static final String AIRLINE = "Springfly Airlines";
    private static final String LAST_UPDATED = "2025-05-31";
    private static final String CATEGORY = "category";
    private static final String SOURCE = "source";

    private static final Logger logger = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final VectorStore vectorStore;
    private final ResourcePatternResolver resourcePatternResolver;
    private final String knowledgeAutoLoadPath;

    public DocumentIngestionService(VectorStore vectorStore, ResourcePatternResolver resourcePatternResolver,
            @Value("${travel.knowledge.auto-load-path:classpath:knowledge/}") String knowledgeAutoLoadPath) {
        this.vectorStore = vectorStore;
        this.resourcePatternResolver = resourcePatternResolver;
        this.knowledgeAutoLoadPath = knowledgeAutoLoadPath;
    }
    
    @Override
    public void run(ApplicationArguments args) throws Exception {
        logger.info("Starting document ingestion process...");
        ingestKnowledgeDocuments();
        logger.info("Document ingestion completed successfully.");
    }

    private void ingestKnowledgeDocuments() throws IOException {
        Resource[] resources = resourcePatternResolver.getResources(toMarkdownPattern(knowledgeAutoLoadPath));
        List<Resource> knowledgeResources = Arrays.stream(resources)
            .filter(Resource::exists)
            .sorted(Comparator.comparing(this::resourceName))
            .toList();

        if (knowledgeResources.isEmpty()) {
            logger.warn("No knowledge documents found at {}", knowledgeAutoLoadPath);
            return;
        }

        for (Resource resource : knowledgeResources) {
            ingestResource(resource);
        }
    }

    private void ingestResource(Resource resource) {
        try {
            String filename = resourceName(resource);
            String sourceId = sourceId(filename);
            logger.info("Loading knowledge document {}", resourceName(resource));

            TextReader textReader = new TextReader(resource);
            textReader.getCustomMetadata().putAll(baseMetadata(filename));
            List<Document> documents = textReader.get();

            List<Document> splitDocuments = new TokenTextSplitter().apply(documents);
            List<Document> documentsToStore = IntStream.range(0, splitDocuments.size())
                .mapToObj(index -> withStableId(splitDocuments.get(index), filename, sourceId, index))
                .toList();

            logger.info("Split {} into {} chunks", resourceName(resource), documentsToStore.size());

            if (shouldIngestDocuments(filename, sourceId)) {
                vectorStore.add(documentsToStore);
                logger.info("Successfully ingested {} chunks for {}", documentsToStore.size(), sourceId);
            } else {
                logger.info("Knowledge documents for {} already exist in the vector store, skipping ingestion", sourceId);
            }
        } catch (Exception e) {
            logger.error("Error during document ingestion: {}", e.getMessage(), e);
        }
    }

    private boolean shouldIngestDocuments(String filename, String sourceId) {
        try {
            SearchRequest searchRequest = SearchRequest.builder()
                .query(sourceId.replace('-', ' '))
                .topK(5)
                .build();
            List<Document> existingDocs = vectorStore.similaritySearch(searchRequest);
            boolean hasExisting = existingDocs != null && !existingDocs.isEmpty() &&
                existingDocs.stream().anyMatch(doc -> 
                    filename.equals(doc.getMetadata().get(SOURCE)));

            return !hasExisting;
        } catch (Exception e) {
            logger.warn("Could not check for existing documents, proceeding with ingestion: {}", e.getMessage());
            return true;
        }
    }

    private Document withStableId(Document document, String filename, String sourceId, int index) {
        Map<String, Object> metadata = new LinkedHashMap<>(document.getMetadata());
        metadata.putAll(baseMetadata(filename));

        return document.mutate()
            .id(sourceId + "-" + index)
            .metadata(metadata)
            .build();
    }

    private Map<String, Object> baseMetadata(String filename) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put(SOURCE, filename);
        metadata.put(CATEGORY, deriveCategory(filename));
        metadata.put("type", "terms-of-service");
        metadata.put("airline", AIRLINE);
        metadata.put("last-updated", LAST_UPDATED);
        return metadata;
    }

    private String deriveCategory(String filename) {
        String normalized = filename.endsWith(".md")
            ? filename.substring(0, filename.length() - 3)
            : filename;
        if (normalized.endsWith("-zh")) {
            normalized = normalized.substring(0, normalized.length() - 3);
        }
        return switch (normalized) {
            case "springfly-terms-of-service" -> "terms";
            case "refund-policy" -> "refund";
            case "change-policy" -> "change";
            case "baggage-policy" -> "baggage";
            default -> "misc";
        };
    }

    private String sourceId(Resource resource) {
        return sourceId(resourceName(resource));
    }

    private String sourceId(String filename) {
        int extensionSeparator = filename.lastIndexOf('.');
        return extensionSeparator > 0 ? filename.substring(0, extensionSeparator) : filename;
    }

    private String resourceName(Resource resource) {
        return resource.getFilename() == null ? resource.getDescription() : resource.getFilename();
    }

    private String toMarkdownPattern(String autoLoadPath) {
        return autoLoadPath.endsWith("/") ? autoLoadPath + "*.md" : autoLoadPath + "/*.md";
    }
}
