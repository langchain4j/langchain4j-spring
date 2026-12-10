package dev.langchain4j.service.spring.mode.automatic.withToolRequiringApproval;

import dev.langchain4j.service.spring.AiService;

/**
 * In the automatic wiring mode every AI Service gets every tool bean, so the tool that requires approval makes this AI
 * Service need what a suspension needs, and this method cannot return one.
 */
@AiService
interface AiServiceWithToolRequiringApproval {

    String chat(String userMessage);
}
