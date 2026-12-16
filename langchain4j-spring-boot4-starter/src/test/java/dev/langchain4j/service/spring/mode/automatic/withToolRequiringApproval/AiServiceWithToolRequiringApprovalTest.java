package dev.langchain4j.service.spring.mode.automatic.withToolRequiringApproval;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The automatic wiring mode gives every AI Service every tool bean, so one tool that requires approval changes what
 * every AI Service of the application needs. Here the AI Service has no chat memory and a method that cannot return a
 * suspension, and building it fails with a message that names what is missing.
 */
class AiServiceWithToolRequiringApprovalTest {

    @Test
    void should_fail_to_build_an_AI_service_that_gets_a_tool_requiring_approval_and_cannot_suspend() {

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean("openAiChatModel", ChatModel.class, () -> MockChatModel.thatResponds("Answer"))
                .withUserConfiguration(AiServiceWithToolRequiringApprovalApplication.class)
                .run(context -> assertThatThrownBy(
                                () -> context.getBean(AiServiceWithToolRequiringApproval.class))
                        .hasStackTraceContaining("configure a chat memory"));
    }
}
