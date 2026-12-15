package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.aop.support.AopUtils.isCglibProxy;

@ExtendWith(OutputCaptureExtension.class)
class FinalToolMethodTest {

    @Test
    void should_not_expose_a_final_tool_method_of_a_proxied_bean_and_should_log_a_warning(CapturedOutput output) {

        MockChatModel chatModel = MockChatModel.thatResponds(AiMessage.from("Hello!"));

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean(ChatModel.class, () -> chatModel)
                .withUserConfiguration(AopProxiedToolsApplication.class)
                .withBean(FinalToolMethodTools.class)
                .run(context -> {

                    // given
                    assertThat(isCglibProxy(context.getBean(FinalToolMethodTools.class))).isTrue();
                    AopProxiedToolsAiService aiService = context.getBean(AopProxiedToolsAiService.class);

                    // when
                    aiService.chat("Hi");

                    // then the model does not get the final method as a tool
                    assertThat(chatModel.requests().get(0).toolSpecifications())
                            .extracting(ToolSpecification::name)
                            .contains("getCustomerName")
                            .doesNotContain("deleteCustomer");

                    // and a warning names the skipped method
                    assertThat(output.getAll())
                            .containsPattern("WARN.*@Tool method " + FinalToolMethodTools.class.getName().replace(".", "\\.")
                                    + "\\.deleteCustomer is skipped");
                });
    }
}
