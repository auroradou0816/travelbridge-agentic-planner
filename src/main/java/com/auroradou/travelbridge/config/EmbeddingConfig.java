package com.auroradou.travelbridge.config;

import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class EmbeddingConfig {

    @Bean
    @Primary
    public TransformersEmbeddingModel embeddingModel() {
        TransformersEmbeddingModel embeddingModel = new TransformersEmbeddingModel();
        embeddingModel.setDisableCaching(true);
        embeddingModel.setTokenizerResource("classpath:onnx/all-MiniLM-L6-v2/tokenizer.json");
        embeddingModel.setModelResource("classpath:onnx/all-MiniLM-L6-v2/model.onnx");
        embeddingModel.setModelOutputName("last_hidden_state");
        return embeddingModel;
    }
}
