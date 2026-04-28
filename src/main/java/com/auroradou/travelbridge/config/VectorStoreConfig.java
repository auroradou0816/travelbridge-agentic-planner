package com.auroradou.travelbridge.config;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class VectorStoreConfig {

    private static final Logger logger = LoggerFactory.getLogger(VectorStoreConfig.class);

    private final Path persistPath;
    private SimpleVectorStore vectorStore;

    public VectorStoreConfig(@Value("${travel.vector-store.persist-path:./data/vector-store.json}") String persistPath) {
        this.persistPath = Path.of(persistPath);
    }

    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();

        if (Files.exists(persistPath)) {
            logger.info("Loading vector store from {}", persistPath.toAbsolutePath());
            store.load(persistPath.toFile());
        }

        this.vectorStore = store;
        return store;
    }

    @Scheduled(fixedDelay = 300_000)
    public void persistVectorStore() {
        saveVectorStore();
    }

    @PreDestroy
    public void flushVectorStore() {
        saveVectorStore();
    }

    private void saveVectorStore() {
        if (vectorStore == null) {
            return;
        }

        try {
            createParentDirectoryIfNeeded(persistPath);
            File targetFile = persistPath.toFile();
            vectorStore.save(targetFile);
            logger.debug("Saved vector store to {}", targetFile.getAbsolutePath());
        } catch (IOException e) {
            logger.warn("Unable to save vector store to {}: {}", persistPath.toAbsolutePath(), e.getMessage(), e);
        }
    }

    private void createParentDirectoryIfNeeded(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }
}
