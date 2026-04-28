package com.auroradou.travelbridge.mcp;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = "com.auroradou.travelbridge.mcp")
@EntityScan("com.auroradou.travelbridge.mcp")
@EnableJpaRepositories("com.auroradou.travelbridge.mcp")
@EnableAsync
@Profile("mcp-server")
public class McpServerApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(McpServerApplication.class)
            .profiles("mcp-server")
            .run(args);
    }
}
