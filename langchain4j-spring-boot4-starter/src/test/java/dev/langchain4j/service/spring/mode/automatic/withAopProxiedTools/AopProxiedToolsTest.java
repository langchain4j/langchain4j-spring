package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.spring.AiServicesAutoConfiguration;
import dev.langchain4j.test.mock.MockChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.AopProxiedGenericTools.CUSTOMER;
import static dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.AopProxiedTools.FOUND_BY_NUMBER_AS_INT;
import static dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.AopProxiedTools.FOUND_BY_NUMBER_AS_STRING;
import static dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.AopProxiedTools.ORDER_STATUS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.type;

/**
 * A bean with {@code @Tool} methods can be proxied by an application's aspect. The AI Service must then keep everything
 * the {@code @Tool} annotation says about each method, and must call the very method the model asked for.
 */
class AopProxiedToolsTest {

    private static ApplicationContextRunner contextRunnerWith(ChatModel chatModel) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AiServicesAutoConfiguration.class))
                .withBean(ChatModel.class, () -> chatModel);
    }

    @Test
    void should_return_the_result_of_a_proxied_tool_whose_return_behavior_is_IMMEDIATE() {

        MockChatModel chatModel = MockChatModel.thatResponds(
                AiMessage.from(MockChatModel.toolCall("getOrderStatus", "{\"orderId\":\"42\"}")),
                AiMessage.from("The model must not be asked again."));

        contextRunnerWith(chatModel)
                .withUserConfiguration(AopProxiedToolsApplication.class)
                .run(context -> {

                    // given
                    AopProxiedToolsAiService aiService = context.getBean(AopProxiedToolsAiService.class);

                    // when
                    String answer = aiService.chat("What is the delivery status of order 42?");

                    // then the result of the tool is returned, without asking the model again
                    assertThat(answer).isEqualTo(ORDER_STATUS);
                    assertThat(chatModel.requests()).hasSize(1);

                    // and the proxied tool ran, through the aspect
                    assertThat(context.getBean(AopProxiedTools.class).invokedMethods())
                            .containsExactly("getOrderStatus(String)");
                    assertThat(context.getBean(ObservingAspect.class).observedMethods()).hasSize(1);
                });
    }

    @Test
    void should_call_the_overload_of_a_proxied_tool_that_the_model_called() {

        MockChatModel chatModel = MockChatModel.thatResponds(
                AiMessage.from(
                        MockChatModel.toolCall("findOrderByNumberAsString", "{\"number\":\"42\"}"),
                        MockChatModel.toolCall("findOrderByNumberAsInt", "{\"number\":42}")),
                AiMessage.from("Both orders were found."));

        contextRunnerWith(chatModel)
                .withUserConfiguration(AopProxiedToolsApplication.class)
                .run(context -> {

                    // given
                    AopProxiedToolsAiService aiService = context.getBean(AopProxiedToolsAiService.class);

                    // when
                    String answer = aiService.chat("Find order 42, once by its number as a string and once as an int.");

                    // then each call ran the overload of its own tool
                    assertThat(answer).isEqualTo("Both orders were found.");
                    assertThat(chatModel.requests().get(1).messages())
                            .filteredOn(ToolExecutionResultMessage.class::isInstance)
                            .extracting(message -> ((ToolExecutionResultMessage) message).text())
                            .containsExactlyInAnyOrder(FOUND_BY_NUMBER_AS_STRING, FOUND_BY_NUMBER_AS_INT);

                    // and the bean ran the two overloads, not one of them twice
                    assertThat(context.getBean(AopProxiedTools.class).invokedMethods())
                            .containsExactlyInAnyOrder("findOrder(String)", "findOrder(int)");
                });
    }

    @Test
    void should_expose_a_proxied_tool_that_implements_a_generic_interface_once() {

        MockChatModel chatModel = modelThatFindsCustomer();

        assertProxiedGenericToolWorks(chatModel, contextRunnerWith(chatModel));
    }

    @Test
    void should_expose_a_tool_proxied_by_a_JDK_proxy_of_a_generic_interface_with_its_own_parameters() {

        MockChatModel chatModel = modelThatFindsCustomer();

        // a JDK proxy implements the interfaces of the bean, so it declares findCustomer(Object), not findCustomer(String)
        assertProxiedGenericToolWorks(
                chatModel, contextRunnerWith(chatModel).withPropertyValues("spring.aop.proxy-target-class=false"));
    }

    private static MockChatModel modelThatFindsCustomer() {
        return MockChatModel.thatResponds(
                AiMessage.from(MockChatModel.toolCall("findCustomer", "{\"customerId\":\"7\"}")),
                AiMessage.from("Customer 7 is Alice."));
    }

    private static void assertProxiedGenericToolWorks(MockChatModel chatModel, ApplicationContextRunner contextRunner) {
        contextRunner
                .withUserConfiguration(AopProxiedToolsApplication.class)
                .run(context -> {

                    // given
                    assertThat(context).hasNotFailed();
                    AopProxiedToolsAiService aiService = context.getBean(AopProxiedToolsAiService.class);

                    // when
                    String answer = aiService.chat("Who is customer 7?");

                    // then the model got the tool once, with the parameter of the method, not of its bridge method
                    assertThat(answer).isEqualTo("Customer 7 is Alice.");
                    assertThat(chatModel.requests().get(0).toolSpecifications())
                            .filteredOn(toolSpecification -> toolSpecification.name().equals("findCustomer"))
                            .singleElement()
                            .extracting(ToolSpecification::parameters)
                            .satisfies(parameters -> assertThat(parameters.properties()).containsOnlyKeys("customerId"));

                    // and the tool ran, through the aspect
                    assertThat(chatModel.requests().get(1).messages())
                            .last(type(ToolExecutionResultMessage.class))
                            .satisfies(message -> assertThat(message.text()).isEqualTo(CUSTOMER));
                    assertThat(context.getBean(ObservingAspect.class).observedMethods())
                            .singleElement()
                            .asString()
                            .contains("findCustomer");
                });
    }
}
