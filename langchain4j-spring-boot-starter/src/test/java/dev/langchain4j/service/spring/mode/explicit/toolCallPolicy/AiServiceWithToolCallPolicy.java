package dev.langchain4j.service.spring.mode.explicit.toolCallPolicy;

import dev.langchain4j.service.Result;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;

import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;

@AiService(
        wiringMode = EXPLICIT,
        chatModel = "openAiChatModel",
        chatMemory = "chatMemory",
        tools = "bankingTools",
        toolCallPolicy = "bankingPolicy")
interface AiServiceWithToolCallPolicy {

    Result<String> chat(String userMessage);

    Result<String> resume(ToolApprovalResponse toolApprovalResponse);
}
