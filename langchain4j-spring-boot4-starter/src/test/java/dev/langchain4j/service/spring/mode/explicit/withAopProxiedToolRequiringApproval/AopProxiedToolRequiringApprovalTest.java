package dev.langchain4j.service.spring.mode.explicit.withAopProxiedToolRequiringApproval;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.ObservingAspect;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A {@code @Tool(requiresApproval = true)} method of a bean proxied by an application's aspect must still be approved
 * before it runs.
 */
class AopProxiedToolRequiringApprovalTest {

    @Test
    void should_suspend_before_a_proxied_tool_requiring_approval_runs_and_run_it_through_the_proxy_once_approved() {

        MockChatModel chatModel = MockChatModel.thatResponds(
                AiMessage.from(MockChatModel.toolCall("transferMoney", "{\"to\":\"Bob\"}")),
                AiMessage.from("The money was transferred."));

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean("openAiChatModel", ChatModel.class, () -> chatModel)
                .withUserConfiguration(AopProxiedToolRequiringApprovalApplication.class)
                .run(context -> {

                    // given
                    AopProxiedTransferTools tools = context.getBean(AopProxiedTransferTools.class);
                    assertThat(AopUtils.isAopProxy(tools)).isTrue();
                    AopProxiedToolRequiringApprovalAiService aiService =
                            context.getBean(AopProxiedToolRequiringApprovalAiService.class);

                    // when
                    Result<String> suspended = aiService.chat("Transfer 100 EUR to Bob.");

                    // then the invocation suspended, and the tool did not run
                    assertThat(suspended.toolApprovalRequest()).isNotNull();
                    assertThat(suspended.toolApprovalRequest().pendingToolCalls())
                            .extracting(call -> call.toolExecutionRequest().name())
                            .containsExactly("transferMoney");
                    assertThat(tools.calledTools()).isEmpty();

                    // when
                    Result<String> resumed = aiService.resume(suspended.toolApprovalRequest().approveAll());

                    // then the approved call ran, through the aspect
                    assertThat(resumed.content()).isEqualTo("The money was transferred.");
                    assertThat(tools.calledTools()).containsExactly("transferMoney Bob");
                    assertThat(context.getBean(ObservingAspect.class).observedMethods()).hasSize(1);
                });
    }
}
