package dev.langchain4j.service.spring.mode.explicit.withAopProxiedToolRequiringApproval;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.ObservingAspect;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(ObservingAspect.class)
class AopProxiedToolRequiringApprovalApplication {

    public static void main(String[] args) {
        SpringApplication.run(AopProxiedToolRequiringApprovalApplication.class, args);
    }

    @Bean
    ChatMemory chatMemory() {
        return MessageWindowChatMemory.withMaxMessages(20);
    }
}
