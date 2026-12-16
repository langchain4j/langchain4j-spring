package dev.langchain4j.service.spring.mode.explicit.toolCallPolicy;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
class AiServiceWithToolCallPolicyApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiServiceWithToolCallPolicyApplication.class, args);
    }

    @Bean
    ChatMemory chatMemory() {
        return MessageWindowChatMemory.withMaxMessages(20);
    }

    @Bean
    ToolCallPolicy bankingPolicy() {
        return ToolCallPolicy.requireApprovalFor("transferMoney");
    }
}
