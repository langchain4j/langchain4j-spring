package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import dev.langchain4j.service.spring.AiService;

@AiService
interface AopProxiedToolsAiService {

    String chat(String userMessage);
}
