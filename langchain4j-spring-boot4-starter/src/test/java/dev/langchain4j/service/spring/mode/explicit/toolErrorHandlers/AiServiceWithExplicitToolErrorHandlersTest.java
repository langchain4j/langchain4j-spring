package dev.langchain4j.service.spring.mode.explicit.toolErrorHandlers;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.test.mock.MockChatModel;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static dev.langchain4j.service.spring.mode.explicit.toolErrorHandlers.AiServiceWithExplicitToolErrorHandlersApplication.NOT_WIRED;
import static org.assertj.core.api.Assertions.assertThat;

class AiServiceWithExplicitToolErrorHandlersTest {

    @Test
    void should_wire_tool_execution_error_handler_by_bean_name() {

        // given the tool throws, and there are two ToolExecutionErrorHandler beans
        MockChatModel chatModel = chatModelRequesting("{\"arg0\": \"42\"}");

        contextRunner(chatModel).run(context -> {

            AiServiceWithExplicitToolErrorHandlers aiService =
                    context.getBean(AiServiceWithExplicitToolErrorHandlers.class);

            // when
            aiService.chat("What is the status of order 42?");

            // then the handler named in the annotation was wired, not the other one
            assertThat(chatModel.requests().get(1).messages())
                    .filteredOn(ToolExecutionResultMessage.class::isInstance)
                    .map(ToolExecutionResultMessage.class::cast)
                    .map(ToolExecutionResultMessage::text)
                    .containsExactly("The order service is unavailable.");
            assertThat(chatModel.requests().get(1).messages().toString()).doesNotContain(NOT_WIRED);
        });
    }

    @Test
    void should_wire_tool_arguments_error_handler_by_bean_name() {

        // given the LLM generated arguments that cannot be parsed,
        // and there are two ToolArgumentsErrorHandler beans
        MockChatModel chatModel = chatModelRequesting("{\"arg0\": ");

        contextRunner(chatModel).run(context -> {

            AiServiceWithExplicitToolErrorHandlers aiService =
                    context.getBean(AiServiceWithExplicitToolErrorHandlers.class);

            // when
            aiService.chat("What is the status of order 42?");

            // then the handler named in the annotation was wired, not the other one
            assertThat(chatModel.requests().get(1).messages())
                    .filteredOn(ToolExecutionResultMessage.class::isInstance)
                    .map(ToolExecutionResultMessage.class::cast)
                    .map(ToolExecutionResultMessage::text)
                    .containsExactly("The order ID could not be read.");
            assertThat(chatModel.requests().get(1).messages().toString()).doesNotContain(NOT_WIRED);
        });
    }

    @Test
    void should_wire_hallucinated_tool_name_handler_by_bean_name() {

        // given the LLM requested a tool that does not exist,
        // and there are two HallucinatedToolNameHandler beans
        MockChatModel chatModel = MockChatModel.thatResponds(
                AiMessage.from(ToolExecutionRequest.builder()
                        .id("1")
                        .name("cancelOrder")
                        .arguments("{\"arg0\": \"42\"}")
                        .build()),
                AiMessage.from("I cannot cancel orders."));

        contextRunner(chatModel).run(context -> {

            AiServiceWithExplicitToolErrorHandlers aiService =
                    context.getBean(AiServiceWithExplicitToolErrorHandlers.class);

            // when
            aiService.chat("Cancel order 42");

            // then the handler named in the annotation was wired, not the other one
            assertThat(chatModel.requests().get(1).messages())
                    .filteredOn(ToolExecutionResultMessage.class::isInstance)
                    .map(ToolExecutionResultMessage.class::cast)
                    .map(ToolExecutionResultMessage::text)
                    .containsExactly("There is no tool called cancelOrder.");
            assertThat(chatModel.requests().get(1).messages().toString()).doesNotContain(NOT_WIRED);
        });
    }

    private static MockChatModel chatModelRequesting(String toolArguments) {
        return MockChatModel.thatResponds(
                AiMessage.from(ToolExecutionRequest.builder()
                        .id("1")
                        .name("orderStatus")
                        .arguments(toolArguments)
                        .build()),
                AiMessage.from("I could not check the order"));
    }

    private static ApplicationContextRunner contextRunner(ChatModel chatModel) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean("chatModel", ChatModel.class, () -> chatModel)
                .withUserConfiguration(AiServiceWithExplicitToolErrorHandlersApplication.class);
    }
}
