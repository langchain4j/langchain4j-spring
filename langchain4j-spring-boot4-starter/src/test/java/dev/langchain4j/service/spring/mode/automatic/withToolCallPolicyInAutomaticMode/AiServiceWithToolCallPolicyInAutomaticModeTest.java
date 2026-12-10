package dev.langchain4j.service.spring.mode.automatic.withToolCallPolicyInAutomaticMode;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.IllegalConfigurationException;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A tool call policy (like a tool call approver) can make an invocation suspend, which changes what every method of an
 * AI Service must be able to return. Wiring it into every AI Service, as the automatic wiring mode does with the other
 * components, would break the AI Services that cannot suspend, so asking for it there is a configuration error.
 */
class AiServiceWithToolCallPolicyInAutomaticModeTest {

    @Test
    void should_reject_a_tool_call_policy_in_the_automatic_wiring_mode() {

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean("openAiChatModel", ChatModel.class, () -> MockChatModel.thatResponds("Answer"))
                .withUserConfiguration(AiServiceWithToolCallPolicyInAutomaticModeApplication.class)
                .run(context -> {

                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining(IllegalConfigurationException.class.getName())
                            .hasStackTraceContaining("'toolCallPolicy'")
                            .hasStackTraceContaining("requires the EXPLICIT wiring mode");
                });
    }
}
