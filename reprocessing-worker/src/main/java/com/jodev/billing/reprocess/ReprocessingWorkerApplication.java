package com.jodev.billing.reprocess;

import com.jodev.billing.reprocess.config.ReprocessProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ReprocessProperties.class)
public class ReprocessingWorkerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ReprocessingWorkerApplication.class, args);
    }
}
