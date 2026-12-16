package dev.langchain4j.service.spring.mode.automatic.withToolCallPolicyInAutomaticMode;

import dev.langchain4j.service.Result;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;

@AiService(toolCallPolicy = "bankingPolicy", chatMemory = "chatMemory")
interface AiServiceWithToolCallPolicyInAutomaticMode {

    Result<String> chat(String userMessage);

    Result<String> resume(ToolApprovalResponse toolApprovalResponse);
}
