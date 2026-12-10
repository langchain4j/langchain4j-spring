package dev.langchain4j.service.spring.mode.automatic.withToolRequiringApproval;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
class AiServiceWithToolRequiringApprovalApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiServiceWithToolRequiringApprovalApplication.class, args);
    }
}
