package com.alive.backend;

import com.alive.backend.config.AliveProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AliveProperties.class)
public class AliveBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(AliveBackendApplication.class, args);
    }
}
