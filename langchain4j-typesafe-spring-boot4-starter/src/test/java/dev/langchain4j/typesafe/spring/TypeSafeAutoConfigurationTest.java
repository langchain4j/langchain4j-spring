package dev.langchain4j.typesafe.spring;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.spring.restclient.SpringRestClient;
import dev.langchain4j.http.client.spring.restclient.SpringRestClientBuilder;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.listener.DecisionModelListener;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.YesNoQuestion;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.typesafe.TypeSafeDecisionModel;
import dev.langchain4j.test.mock.MockDecisionModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

@WireMockTest
class TypeSafeAutoConfigurationTest {

    private static final String SYSTEM_ONE_PATH = "/v1/systemone";

    private static final String SYSTEM_ONE_RESPONSE =
            """
            {
              "model": "jev-latest",
              "answers": {
                "urgent": {
                  "type": "noul",
                  "noul": 0.85
                }
              },
              "usage": {
                "input_tokens": 12,
                "output_tokens": 0
              }
            }
            """;

    private static final DecisionRequest DECISION_REQUEST = DecisionRequest.builder()
            .input("Please help with double charge")
            .question("urgent", YesNoQuestion.from("Is this request urgent?"))
            .build();

    private String baseUrl;

    ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(TypeSafeAutoConfiguration.class));

    @BeforeEach
    void setUp(WireMockRuntimeInfo wireMock) {
        baseUrl = wireMock.getHttpBaseUrl() + "/";
    }

    @Test
    void should_provide_decision_model_with_api_key() {
        contextRunner
                .withPropertyValues(
                        "langchain4j.typesafe.decision-model.api-key=test-api-key",
                        "langchain4j.typesafe.decision-model.model-name=jev-latest")
                .run(context -> {
                    assertThat(context).hasSingleBean(DecisionModel.class);
                    assertThat(context).hasSingleBean(TypeSafeDecisionModel.class);
                });
    }

    @Test
    void should_provide_decision_model_with_base_url() {
        WireMock.stubFor(post(urlEqualTo(SYSTEM_ONE_PATH)).willReturn(okJson(SYSTEM_ONE_RESPONSE)));

        contextRunner
                .withPropertyValues(
                        "langchain4j.typesafe.decision-model.base-url=" + baseUrl,
                        "langchain4j.typesafe.decision-model.model-name=jev-latest")
                .run(context -> {
                    DecisionModel model = context.getBean(DecisionModel.class);
                    assertThat(model).isInstanceOf(TypeSafeDecisionModel.class);

                    DecisionResponse response = model.decide(DECISION_REQUEST);
                    assertThat(response.yesNo("urgent").probability()).isEqualTo(0.85);

                    DecisionResponse asyncResponse = model.decideAsync(DECISION_REQUEST).get(10, SECONDS);
                    assertThat(asyncResponse.yesNo("urgent").probability()).isEqualTo(0.85);

                    WireMock.verify(2, postRequestedFor(urlEqualTo(SYSTEM_ONE_PATH))
                            .withoutHeader("Authorization")
                            .withRequestBody(matchingJsonPath("$.model", equalTo("jev-latest"))));
                });
    }

    @Test
    void should_bind_all_decision_model_properties() {
        WireMock.stubFor(post(urlEqualTo("/custom/path")).willReturn(okJson(SYSTEM_ONE_RESPONSE)));

        contextRunner
                .withPropertyValues(
                        "langchain4j.typesafe.decision-model.base-url=" + baseUrl,
                        "langchain4j.typesafe.decision-model.api-path=custom/path",
                        "langchain4j.typesafe.decision-model.api-key=test-api-key",
                        "langchain4j.typesafe.decision-model.model-name=my-model",
                        "langchain4j.typesafe.decision-model.timeout=PT30S",
                        "langchain4j.typesafe.decision-model.max-retries=1",
                        "langchain4j.typesafe.decision-model.log-requests=true",
                        "langchain4j.typesafe.decision-model.log-responses=true",
                        "langchain4j.typesafe.decision-model.custom-headers.X-Custom=custom-value",
                        "langchain4j.typesafe.decision-model.custom-parameters.custom-key=custom-value")
                .run(context -> {
                    context.getBean(DecisionModel.class).decide(DECISION_REQUEST);

                    WireMock.verify(postRequestedFor(urlEqualTo("/custom/path"))
                            .withHeader("Authorization", equalTo("Bearer test-api-key"))
                            .withHeader("X-Custom", equalTo("custom-value"))
                            .withRequestBody(matchingJsonPath("$.model", equalTo("my-model")))
                            .withRequestBody(matchingJsonPath("$.custom-key", equalTo("custom-value"))));
                });
    }

    @Test
    void should_register_decision_model_listeners() {
        contextRunner
                .withPropertyValues("langchain4j.typesafe.decision-model.api-key=test-api-key")
                .withUserConfiguration(ListenerConfig.class)
                .run(context -> {
                    DecisionModelListener listener = context.getBean(DecisionModelListener.class);
                    assertThat(context.getBean(TypeSafeDecisionModel.class).listeners()).containsExactly(listener);
                });
    }

    @Test
    void should_provide_decision_model_next_to_another_decision_model() {
        contextRunner
                .withPropertyValues("langchain4j.typesafe.decision-model.api-key=test-api-key")
                .withBean("otherDecisionModel", DecisionModel.class,
                        () -> MockDecisionModel.thatAnswersYesNoQuestions(question -> 0.5))
                .run(context -> {
                    assertThat(context).hasSingleBean(TypeSafeDecisionModel.class);
                    assertThat(context).hasBean("otherDecisionModel");
                });
    }

    @Test
    void should_use_its_own_http_client_builder_when_other_models_have_theirs() {
        WireMock.stubFor(post(urlEqualTo(SYSTEM_ONE_PATH)).willReturn(okJson(SYSTEM_ONE_RESPONSE)));

        contextRunner
                .withPropertyValues(
                        "langchain4j.typesafe.decision-model.base-url=" + baseUrl,
                        "langchain4j.typesafe.decision-model.model-name=jev-latest")
                .withBean("openAiChatModelHttpClientBuilder", HttpClientBuilder.class, SpringRestClient::builder)
                .withBean("openAiEmbeddingModelHttpClientBuilder", HttpClientBuilder.class, SpringRestClient::builder)
                .run(context -> {
                    assertThat(context.getBean("typeSafeDecisionModelHttpClientBuilder"))
                            .isNotSameAs(context.getBean("openAiChatModelHttpClientBuilder"))
                            .isNotSameAs(context.getBean("openAiEmbeddingModelHttpClientBuilder"));

                    context.getBean(DecisionModel.class).decide(DECISION_REQUEST);

                    WireMock.verify(postRequestedFor(urlEqualTo(SYSTEM_ONE_PATH)));
                });
    }

    @Test
    void should_use_http_client_builder_defined_by_the_application() {
        SpringRestClientBuilder applicationHttpClientBuilder = SpringRestClient.builder();

        contextRunner
                .withPropertyValues("langchain4j.typesafe.decision-model.api-key=test-api-key")
                .withBean("typeSafeDecisionModelHttpClientBuilder", HttpClientBuilder.class,
                        () -> applicationHttpClientBuilder)
                .run(context -> assertThat(context.getBean("typeSafeDecisionModelHttpClientBuilder"))
                        .isSameAs(applicationHttpClientBuilder));
    }

    @Test
    void should_not_provide_decision_model_when_no_properties() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(DecisionModel.class));
    }

    @Configuration
    static class ListenerConfig {

        @Bean
        DecisionModelListener decisionModelListener() {
            return new DecisionModelListener() {
            };
        }
    }
}
