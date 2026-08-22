package com.sajhastock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SajhaStock — AI Agent-to-Agent Group Buying Platform for Small Retailers.
 *
 * Entry point for the Spring Boot backend. Scheduling is enabled so the pooling
 * engine can close expired pools automatically.
 */
@SpringBootApplication
@EnableScheduling
public class SajhaStockApplication {

    public static void main(String[] args) {
        SpringApplication.run(SajhaStockApplication.class, args);
    }
}
