package dev.langchain4j.typesafe.spring;

import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.spring.restclient.SpringRestClientBuilders;
import dev.langchain4j.model.decision.listener.DecisionModelListener;
import dev.langchain4j.model.typesafe.TypeSafeDecisionModel;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.AnyNestedCondition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;

import static dev.langchain4j.typesafe.spring.TypeSafeProperties.PREFIX;

@AutoConfiguration(after = RestClientAutoConfiguration.class)
@ConditionalOnClass(TypeSafeDecisionModel.class)
@EnableConfigurationProperties(TypeSafeProperties.class)
public class TypeSafeAutoConfiguration {

    private static final String DECISION_MODEL_HTTP_CLIENT_BUILDER = "typeSafeDecisionModelHttpClientBuilder";

    static class TypeSafeDecisionModelCondition extends AnyNestedCondition {

        public TypeSafeDecisionModelCondition() {
            super(ConfigurationPhase.REGISTER_BEAN);
        }

        @ConditionalOnProperty(PREFIX + ".decision-model.api-key")
        static class ApiKeyCondition {}

        @ConditionalOnProperty(PREFIX + ".decision-model.base-url")
        static class BaseUrlCondition {}

        @ConditionalOnProperty(PREFIX + ".decision-model.model-name")
        static class ModelNameCondition {}
    }

    @Bean
    @Conditional(TypeSafeDecisionModelCondition.class)
    TypeSafeDecisionModel typeSafeDecisionModel(
            TypeSafeProperties properties,
            @Qualifier(DECISION_MODEL_HTTP_CLIENT_BUILDER) HttpClientBuilder httpClientBuilder,
            ObjectProvider<DecisionModelListener> listeners) {
        TypeSafeDecisionModelProperties modelProperties = properties.getDecisionModel();

        return TypeSafeDecisionModel.builder()
                .httpClientBuilder(httpClientBuilder)
                .baseUrl(modelProperties.getBaseUrl())
                .apiPath(modelProperties.getApiPath())
                .apiKey(modelProperties.getApiKey())
                .modelName(modelProperties.getModelName())
                .timeout(modelProperties.getTimeout())
                .maxRetries(modelProperties.getMaxRetries())
                .logRequests(modelProperties.getLogRequests())
                .logResponses(modelProperties.getLogResponses())
                .customHeaders(modelProperties.getCustomHeaders())
                .customParameters(modelProperties.getCustomParameters())
                .listeners(listeners.orderedStream().toList())
                .build();
    }

    @Bean(DECISION_MODEL_HTTP_CLIENT_BUILDER)
    @Conditional(TypeSafeDecisionModelCondition.class)
    @ConditionalOnMissingBean(name = DECISION_MODEL_HTTP_CLIENT_BUILDER)
    HttpClientBuilder typeSafeDecisionModelHttpClientBuilder(ListableBeanFactory beanFactory) {
        return SpringRestClientBuilders.fromSpringBoot(beanFactory)
                // executor is not needed for non-streaming TypeSafeDecisionModel
                .createDefaultStreamingRequestExecutor(false);
    }
}
