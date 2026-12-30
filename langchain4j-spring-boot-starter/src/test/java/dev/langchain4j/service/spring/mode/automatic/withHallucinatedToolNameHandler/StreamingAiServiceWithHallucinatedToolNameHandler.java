package dev.langchain4j.service.spring.mode.automatic.withHallucinatedToolNameHandler;

import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.spring.AiService;

@AiService
interface StreamingAiServiceWithHallucinatedToolNameHandler {

    TokenStream chat(String userMessage);
}
