package com.auroradou.travelbridge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EntityScan("com.auroradou.travelbridge.agent")
@EnableJpaRepositories("com.auroradou.travelbridge.agent")
@EnableAsync
@EnableScheduling
public class SpringflyApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpringflyApplication.class, args);
	}

}
