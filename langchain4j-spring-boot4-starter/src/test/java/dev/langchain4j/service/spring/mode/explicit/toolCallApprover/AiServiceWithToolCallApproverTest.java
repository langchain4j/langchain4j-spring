package dev.langchain4j.service.spring.mode.explicit.toolCallApprover;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@code toolCallApprover} attribute of {@code @AiService} wires a tool call approver bean into the AI Service, so a
 * call that requires approval is decided by that bean, without suspending the invocation.
 */
class AiServiceWithToolCallApproverTest {

    @Test
    void should_let_the_wired_approver_decide_a_call_that_requires_approval() {

        MockChatModel chatModel = MockChatModel.thatResponds(
                AiMessage.from(MockChatModel.toolCall("transferMoney", "{\"to\":\"Bob\"}")),
                AiMessage.from("The money was transferred."));

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean("openAiChatModel", ChatModel.class, () -> chatModel)
                .withUserConfiguration(AiServiceWithToolCallApproverApplication.class)
                .run(context -> {

                    // given
                    AiServiceWithToolCallApprover aiService = context.getBean(AiServiceWithToolCallApprover.class);

                    // when
                    Result<String> result = aiService.chat("Transfer 100 EUR to Bob.");

                    // then the approver decided about the call, so the invocation did not suspend
                    assertThat(result.toolApprovalRequest()).isNull();
                    assertThat(context.getBean(RecordingToolCallApprover.class).decidedTools())
                            .containsExactly("transferMoney");

                    // and the approved call ran
                    assertThat(context.getBean(BankingTools.class).calledTools())
                            .containsExactly("transferMoney Bob");
                    assertThat(result.content()).isEqualTo("The money was transferred.");
                });
    }
}
