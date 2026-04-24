package com.meditrack.diagnosis;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class AiDiagnosisServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiDiagnosisServiceApplication.class, args);
    }
}
