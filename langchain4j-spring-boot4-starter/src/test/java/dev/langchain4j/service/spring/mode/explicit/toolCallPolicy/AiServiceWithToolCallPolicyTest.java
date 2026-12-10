package dev.langchain4j.service.spring.mode.explicit.toolCallPolicy;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.test.mock.MockChatModel;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@code toolCallPolicy} attribute of {@code @AiService} wires a tool call policy bean into the AI Service, so an
 * invocation of it can suspend and be resumed, like an AI Service built by hand with
 * {@code AiServices.builder(...).toolCallPolicy(...)}.
 */
class AiServiceWithToolCallPolicyTest {

    private static final String TRANSFER = "Transfer 100 EUR to Bob.";
    private static final String REJECTED = "the person who had to approve the transfer rejected it";

    private static ApplicationContextRunner contextRunnerWith(ChatModel chatModel) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean("openAiChatModel", ChatModel.class, () -> chatModel);
    }

    private static MockChatModel modelThatTransfersMoney() {
        return MockChatModel.thatResponds(
                AiMessage.from(MockChatModel.toolCall("transferMoney", "{\"to\":\"Bob\"}")),
                AiMessage.from("The money was transferred."));
    }

    @Test
    void should_suspend_the_invocation_when_the_wired_policy_requires_approval() {

        MockChatModel chatModel = modelThatTransfersMoney();

        contextRunnerWith(chatModel)
                .withUserConfiguration(AiServiceWithToolCallPolicyApplication.class)
                .run(context -> {

                    // given
                    AiServiceWithToolCallPolicy aiService = context.getBean(AiServiceWithToolCallPolicy.class);

                    // when
                    Result<String> result = aiService.chat(TRANSFER);

                    // then the invocation suspended, with the call that waits for approval
                    assertThat(result.toolApprovalRequest()).isNotNull();
                    assertThat(result.toolApprovalRequest().pendingToolCalls())
                            .extracting(call -> call.toolExecutionRequest().name())
                            .containsExactly("transferMoney");

                    // and the tool did not run yet, and the model was not asked again
                    assertThat(context.getBean(BankingTools.class).calledTools()).isEmpty();
                    assertThat(chatModel.requests()).hasSize(1);
                });
    }

    @Test
    void should_run_the_approved_call_and_resume_the_invocation() {

        MockChatModel chatModel = modelThatTransfersMoney();

        contextRunnerWith(chatModel)
                .withUserConfiguration(AiServiceWithToolCallPolicyApplication.class)
                .run(context -> {

                    // given
                    AiServiceWithToolCallPolicy aiService = context.getBean(AiServiceWithToolCallPolicy.class);
                    Result<String> suspended = aiService.chat(TRANSFER);

                    // when
                    Result<String> resumed =
                            aiService.resume(suspended.toolApprovalRequest().approveAll());

                    // then the tool ran and the model gave the final answer
                    assertThat(context.getBean(BankingTools.class).calledTools())
                            .containsExactly("transferMoney Bob");
                    assertThat(resumed.content()).isEqualTo("The money was transferred.");
                    assertThat(resumed.toolApprovalRequest()).isNull();
                });
    }

    @Test
    void should_not_run_a_rejected_call() {

        MockChatModel chatModel = modelThatTransfersMoney();

        contextRunnerWith(chatModel)
                .withUserConfiguration(AiServiceWithToolCallPolicyApplication.class)
                .run(context -> {

                    // given
                    AiServiceWithToolCallPolicy aiService = context.getBean(AiServiceWithToolCallPolicy.class);
                    Result<String> suspended = aiService.chat(TRANSFER);

                    // when
                    aiService.resume(suspended.toolApprovalRequest().rejectAll(REJECTED));

                    // then the tool did not run
                    assertThat(context.getBean(BankingTools.class).calledTools()).isEmpty();

                    // and the model got the reason of the rejection as the result of the call
                    assertThat(chatModel.requests().get(1).messages())
                            .last(InstanceOfAssertFactories.type(ToolExecutionResultMessage.class))
                            .satisfies(message -> assertThat(message.text()).isEqualTo(REJECTED));
                });
    }
}
