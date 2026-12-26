package dev.langchain4j.service.spring.mode.automatic.withHallucinatedToolNameHandler;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.service.tool.HallucinatedToolNameHandler;
import dev.langchain4j.test.mock.MockStreamingChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

class AiServiceWithHallucinatedToolNameHandlerTest {

    @Test
    void should_wire_hallucinated_tool_name_handler_into_streaming_ai_service() {

        MockStreamingChatModel streamingModel = MockStreamingChatModel.thatResponds(
                AiMessage.from(ToolExecutionRequest.builder()
                        .id("1")
                        .name("sayHi")
                        .arguments("{\"arg0\": \"George\"}")
                        .build()),
                AiMessage.from(ToolExecutionRequest.builder()
                        .id("2")
                        .name("greet")
                        .arguments("{\"arg0\": \"George\"}")
                        .build()),
                AiMessage.from("Hello George!"));

        contextRunner(streamingModel)
                .withBean(
                        HallucinatedToolNameHandler.class,
                        () -> request -> ToolExecutionResultMessage.from(
                                request, "Error: there is no tool called " + request.name()))
                .run(context -> {
                    StreamingAiServiceWithHallucinatedToolNameHandler aiService =
                            context.getBean(StreamingAiServiceWithHallucinatedToolNameHandler.class);

                    CompletableFuture<ChatResponse> completed = new CompletableFuture<>();
                    aiService.chat("Greet George")
                            .onPartialResponse(ignored -> {})
                            .onCompleteResponse(completed::complete)
                            .onError(completed::completeExceptionally)
                            .start();

                    ChatResponse response = completed.get(10, SECONDS);
                    assertThat(response.aiMessage().text()).isEqualTo("Hello George!");
                });
    }

    @Test
    void should_not_wire_plain_function_bean_in_automatic_mode() {

        MockStreamingChatModel streamingModel = MockStreamingChatModel.thatResponds(
                AiMessage.from(ToolExecutionRequest.builder()
                        .id("1")
                        .name("sayHi")
                        .arguments("{\"arg0\": \"George\"}")
                        .build()));

        contextRunner(streamingModel)
                .withUserConfiguration(PlainFunctionBeanConfig.class)
                .run(context -> {
                    StreamingAiServiceWithHallucinatedToolNameHandler aiService =
                            context.getBean(StreamingAiServiceWithHallucinatedToolNameHandler.class);

                    CompletableFuture<Throwable> failed = new CompletableFuture<>();
                    aiService.chat("Greet George")
                            .onPartialResponse(ignored -> {})
                            .onCompleteResponse(r -> failed.completeExceptionally(
                                    new AssertionError("Expected tool hallucination error")))
                            .onError(failed::complete)
                            .start();

                    Throwable error = failed.get(10, SECONDS);
                    assertThat(error)
                            .isInstanceOf(RuntimeException.class)
                            .hasMessageContaining("no such tool exists");
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class PlainFunctionBeanConfig {

        @Bean
        Function<ToolExecutionRequest, ToolExecutionResultMessage> plainFunctionStrategy() {
            return request -> ToolExecutionResultMessage.from(request, "Should not be wired");
        }
    }

    private static ApplicationContextRunner contextRunner(StreamingChatModel streamingModel) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean(StreamingChatModel.class, () -> streamingModel)
                .withBean(ChatMemory.class, () -> MessageWindowChatMemory.withMaxMessages(10))
                .withUserConfiguration(AiServiceWithHallucinatedToolNameHandlerApplication.class);
    }
}
