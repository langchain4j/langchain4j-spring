package dev.langchain4j.service.spring.mode.automatic.withGuardrails;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.guardrail.InputGuardrailResult;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailException;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import dev.langchain4j.guardrail.ToolInputGuardrail;
import dev.langchain4j.guardrail.ToolInputGuardrailRequest;
import dev.langchain4j.guardrail.ToolInputGuardrailResult;
import dev.langchain4j.guardrail.ToolOutputGuardrail;
import dev.langchain4j.guardrail.ToolOutputGuardrailRequest;
import dev.langchain4j.guardrail.ToolOutputGuardrailResult;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.guardrail.OutputGuardrails;
import dev.langchain4j.service.guardrail.ToolInputGuardrails;
import dev.langchain4j.service.guardrail.ToolOutputGuardrails;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.service.tool.DefaultToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderResult;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiServiceWithGuardrailsTest {

    /**
     * Stands for any dependency of a guardrail, for example a ModerationModel.
     */
    record Policy(String name) {
    }

    static class InputPolicyGuardrail implements InputGuardrail {

        private final Policy policy;

        InputPolicyGuardrail(Policy policy) {
            this.policy = policy;
        }

        @Override
        public InputGuardrailResult validate(UserMessage userMessage) {
            return fatal("input blocked by " + policy.name());
        }
    }

    static class OutputPolicyGuardrail implements OutputGuardrail {

        private final Policy policy;

        OutputPolicyGuardrail(Policy policy) {
            this.policy = policy;
        }

        @Override
        public OutputGuardrailResult validate(AiMessage responseFromLLM) {
            return fatal("output blocked by " + policy.name());
        }
    }

    static class ToolPolicyGuardrail implements ToolInputGuardrail {

        private final Policy policy;

        ToolPolicyGuardrail(Policy policy) {
            this.policy = policy;
        }

        @Override
        public ToolInputGuardrailResult validate(ToolInputGuardrailRequest request) {
            return fatal("tool blocked by " + policy.name());
        }
    }

    public static class DefaultConstructorGuardrail implements InputGuardrail {

        @Override
        public InputGuardrailResult validate(UserMessage userMessage) {
            return fatal("blocked by the default constructor");
        }
    }

    static class ToolResultPolicyGuardrail implements ToolOutputGuardrail {

        private final Policy policy;

        ToolResultPolicyGuardrail(Policy policy) {
            this.policy = policy;
        }

        @Override
        public ToolOutputGuardrailResult validate(ToolOutputGuardrailRequest request) {
            return fatal("tool result blocked by " + policy.name());
        }
    }

    static class ResultGuardedTools {

        @Tool
        @ToolOutputGuardrails(ToolResultPolicyGuardrail.class)
        public String ping() {
            return "pong";
        }
    }

    static class GuardedTools {

        @Tool
        @ToolInputGuardrails(ToolPolicyGuardrail.class)
        public String ping() {
            return "pong";
        }
    }

    @AiService
    interface InputGuardedAiService {

        @InputGuardrails(InputPolicyGuardrail.class)
        String chat(String userMessage);

        @InputGuardrails(DefaultConstructorGuardrail.class)
        String chatGuardedByDefaultConstructor(String userMessage);

        @InputGuardrails(InputPolicyGuardrail.class)
        TokenStream stream(String userMessage);

        String chatWithoutGuardrail(String userMessage);
    }

    @AiService
    interface OutputGuardedAiService {

        @OutputGuardrails(OutputPolicyGuardrail.class)
        String chat(String userMessage);
    }

    @SpringBootApplication
    static class Application {
    }

    private static ApplicationContextRunner contextRunner(String policy) {
        return contextRunner(policy, MockChatModel.thatResponds("Hello"));
    }

    private static ApplicationContextRunner contextRunner(String policy, ChatModel chatModel) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withUserConfiguration(Application.class)
                .withBean(ChatModel.class, () -> chatModel)
                .withBean(Policy.class, () -> new Policy(policy));
    }

    @Test
    void should_use_input_guardrail_bean() {
        contextRunner("A").withBean(InputPolicyGuardrail.class).run(context -> {

            InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

            assertThatThrownBy(() -> aiService.chat("Hi"))
                    .isInstanceOf(InputGuardrailException.class)
                    .hasMessageContaining("input blocked by A");
            assertThat(aiService.chatWithoutGuardrail("Hi")).isEqualTo("Hello");
        });
    }

    @Test
    void should_use_output_guardrail_bean() {
        contextRunner("A").withBean(OutputPolicyGuardrail.class).run(context -> {

            OutputGuardedAiService aiService = context.getBean(OutputGuardedAiService.class);

            assertThatThrownBy(() -> aiService.chat("Hi"))
                    .isInstanceOf(OutputGuardrailException.class)
                    .hasMessageContaining("output blocked by A");
        });
    }

    @Test
    void should_use_tool_guardrail_bean() {
        contextRunner("A", callingPing())
                .withBean(InputPolicyGuardrail.class)
                .withBean(ToolPolicyGuardrail.class)
                .withBean(GuardedTools.class)
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chatWithoutGuardrail("Hi"))
                            .hasStackTraceContaining("tool blocked by A");
                });
    }

    @Test
    void should_use_default_constructor_when_guardrail_is_not_a_bean() {
        contextRunner("A").withBean(InputPolicyGuardrail.class).run(context -> {

            InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

            assertThatThrownBy(() -> aiService.chatGuardedByDefaultConstructor("Hi"))
                    .isInstanceOf(InputGuardrailException.class)
                    .hasMessageContaining("blocked by the default constructor");
        });
    }

    @Test
    void should_fail_when_guardrail_is_not_a_bean_and_has_no_default_constructor() {
        contextRunner("A").run(context -> {

            InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

            assertThatThrownBy(() -> aiService.chat("Hi"))
                    .hasRootCauseInstanceOf(NoSuchMethodException.class)
                    .hasStackTraceContaining(InputPolicyGuardrail.class.getName());
        });
    }

    @Test
    void should_fail_when_there_are_several_candidate_beans() {
        contextRunner("A")
                .withBean("first", InputPolicyGuardrail.class)
                .withBean("second", InputPolicyGuardrail.class)
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chat("Hi")).isInstanceOf(NoUniqueBeanDefinitionException.class);
                });
    }

    @Test
    void should_use_primary_bean_when_there_are_several_candidates() {
        contextRunner("A")
                .withBean("first", InputPolicyGuardrail.class)
                .withBean("second", InputPolicyGuardrail.class, () -> new InputPolicyGuardrail(new Policy("primary")),
                        definition -> definition.setPrimary(true))
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chat("Hi")).hasMessageContaining("input blocked by primary");
                });
    }

    @Test
    void should_use_guardrail_of_its_own_context() {
        contextRunner("A").withBean(InputPolicyGuardrail.class).run(contextA ->
                contextRunner("B").withBean(InputPolicyGuardrail.class).run(contextB -> {

                    InputGuardedAiService aiServiceA = contextA.getBean(InputGuardedAiService.class);
                    InputGuardedAiService aiServiceB = contextB.getBean(InputGuardedAiService.class);

                    // the guardrails are created at the first call, when both contexts are running
                    assertThatThrownBy(() -> aiServiceA.chat("Hi")).hasMessageContaining("input blocked by A");
                    assertThatThrownBy(() -> aiServiceB.chat("Hi")).hasMessageContaining("input blocked by B");
                }));
    }

    private static ChatModel callingPing() {
        return MockChatModel.thatResponds(AiMessage.from(MockChatModel.toolCall("ping", "{}")));
    }

    @Test
    void should_use_tool_output_guardrail_bean() {
        contextRunner("A", callingPing())
                .withBean(InputPolicyGuardrail.class)
                .withBean(ToolResultPolicyGuardrail.class)
                .withBean(ResultGuardedTools.class)
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chatWithoutGuardrail("Hi"))
                            .hasStackTraceContaining("tool result blocked by A");
                });
    }

    @Test
    void should_use_tool_guardrail_bean_when_tool_is_proxied_by_spring() {
        contextRunner("A", callingPing())
                .withBean(InputPolicyGuardrail.class)
                .withBean(ToolPolicyGuardrail.class)
                .withBean(GuardedTools.class, () -> {
                    ProxyFactory proxyFactory = new ProxyFactory(new GuardedTools());
                    proxyFactory.setProxyTargetClass(true);
                    return (GuardedTools) proxyFactory.getProxy();
                })
                .run(context -> {

                    assertThat(AopUtils.isCglibProxy(context.getBean(GuardedTools.class))).isTrue();
                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chatWithoutGuardrail("Hi"))
                            .hasStackTraceContaining("tool blocked by A");
                });
    }

    @Test
    void should_use_tool_guardrail_bean_when_tool_comes_from_a_tool_provider() throws Exception {
        Method ping = GuardedTools.class.getMethod("ping");
        ToolProvider toolProvider = request -> ToolProviderResult.builder()
                .add(ToolSpecifications.toolSpecificationFrom(ping), new DefaultToolExecutor(new GuardedTools(), ping))
                .build();

        contextRunner("A", callingPing())
                .withBean(InputPolicyGuardrail.class)
                .withBean(ToolPolicyGuardrail.class)
                .withBean(ToolProvider.class, () -> toolProvider)
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chatWithoutGuardrail("Hi"))
                            .hasStackTraceContaining("tool blocked by A");
                });
    }

    @Test
    void should_fail_to_create_ai_service_when_there_are_several_candidate_beans_for_a_tool_guardrail() {
        contextRunner("A", callingPing())
                .withBean("first", ToolPolicyGuardrail.class)
                .withBean("second", ToolPolicyGuardrail.class)
                .withBean(GuardedTools.class)
                .run(context -> assertThatThrownBy(() -> context.getBean(InputGuardedAiService.class))
                        .hasRootCauseInstanceOf(NoUniqueBeanDefinitionException.class));
    }

    @Test
    void should_use_input_guardrail_bean_when_streaming() {
        contextRunner("A")
                .withBean(StreamingChatModel.class, () -> new StreamingChatModel() {
                })
                .withBean(InputPolicyGuardrail.class)
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);
                    CompletableFuture<Throwable> error = new CompletableFuture<>();

                    aiService.stream("Hi")
                            .onPartialResponse(token -> {
                            })
                            .onError(error::complete)
                            .start();

                    assertThat(error.get(5, TimeUnit.SECONDS))
                            .isInstanceOf(InputGuardrailException.class)
                            .hasMessageContaining("input blocked by A");
                });
    }

    @Test
    void should_use_the_bean_even_if_the_guardrail_has_a_default_constructor() {
        contextRunner("A")
                .withBean(InputPolicyGuardrail.class)
                .withBean(DefaultConstructorGuardrail.class, () -> new DefaultConstructorGuardrail() {
                    @Override
                    public InputGuardrailResult validate(UserMessage userMessage) {
                        return fatal("blocked by the bean");
                    }
                })
                .run(context -> {

                    InputGuardedAiService aiService = context.getBean(InputGuardedAiService.class);

                    assertThatThrownBy(() -> aiService.chatGuardedByDefaultConstructor("Hi"))
                            .hasMessageContaining("blocked by the bean");
                });
    }
}
