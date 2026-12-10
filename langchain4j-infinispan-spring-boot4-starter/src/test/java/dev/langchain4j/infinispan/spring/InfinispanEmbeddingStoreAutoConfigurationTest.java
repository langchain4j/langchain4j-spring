package dev.langchain4j.infinispan.spring;

import static dev.langchain4j.infinispan.spring.InfinispanEmbeddingStoreAutoConfiguration.ensureSupportedInfinispanVersion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockConstruction;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.infinispan.InfinispanEmbeddingStore;
import dev.langchain4j.store.embedding.infinispan.InfinispanStoreConfiguration;
import dev.langchain4j.test.mock.MockEmbeddingModel;
import java.util.ArrayList;
import java.util.List;
import org.infinispan.client.hotrod.configuration.Configuration;
import org.infinispan.client.hotrod.configuration.ConfigurationBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class InfinispanEmbeddingStoreAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(InfinispanEmbeddingStoreAutoConfiguration.class));

    private final List<List<?>> storeConstructorArguments = new ArrayList<>();
    private MockedConstruction<InfinispanEmbeddingStore> storeConstruction;

    @BeforeEach
    void intercept_store_creation() {
        // the real store connects to the server in its constructor
        storeConstruction = mockConstruction(
                InfinispanEmbeddingStore.class,
                (store, context) -> storeConstructorArguments.add(context.arguments()));
    }

    @AfterEach
    void release_construction_mock() {
        storeConstruction.close();
    }

    @Test
    void should_create_store_with_defaults() {
        contextRunner
                .withPropertyValues("langchain4j.infinispan.embedding-store.dimension=384")
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(InfinispanEmbeddingStore.class);

                    Configuration client = clientConfiguration();
                    assertThat(client.servers()).hasSize(1);
                    assertThat(client.servers().get(0).host()).isEqualTo("localhost");
                    assertThat(client.servers().get(0).port()).isEqualTo(11222);
                    assertThat(client.security().authentication().enabled()).isFalse();

                    InfinispanStoreConfiguration store = storeConfiguration();
                    assertThat(store.cacheName()).isEqualTo("langchain4j-cache");
                    assertThat(store.dimension()).isEqualTo(384);
                    assertThat(store.distance()).isEqualTo(InfinispanStoreConfiguration.DEFAULT_DISTANCE);
                    assertThat(store.similarity()).isEqualTo(InfinispanStoreConfiguration.DEFAULT_SIMILARITY);
                    assertThat(store.cacheConfig()).isNull();
                    assertThat(store.createCache()).isTrue();
                    assertThat(store.registerSchema()).isTrue();
                    assertThat(store.textFieldAnnotation())
                            .isEqualTo(InfinispanStoreConfiguration.TEXT_FIELD_ANNOTATION_BASIC);
                    assertThat(store.packageItem()).isEqualTo(InfinispanStoreConfiguration.DEFAULT_ITEM_PACKAGE);
                });
    }

    @Test
    void should_bind_all_properties() {
        contextRunner
                .withPropertyValues(
                        "langchain4j.infinispan.host=infinispan.example.com",
                        "langchain4j.infinispan.port=11333",
                        "langchain4j.infinispan.username=user",
                        "langchain4j.infinispan.password=secret",
                        "langchain4j.infinispan.embedding-store.cache-name=documents",
                        "langchain4j.infinispan.embedding-store.dimension=3",
                        "langchain4j.infinispan.embedding-store.distance=7",
                        "langchain4j.infinispan.embedding-store.similarity=L2",
                        "langchain4j.infinispan.embedding-store.cache-config=<distributed-cache/>",
                        "langchain4j.infinispan.embedding-store.create-cache=false",
                        "langchain4j.infinispan.embedding-store.register-schema=false",
                        "langchain4j.infinispan.embedding-store.text-field-annotation="
                                + InfinispanStoreConfiguration.TEXT_FIELD_ANNOTATION_FULLTEXT,
                        "langchain4j.infinispan.embedding-store.package-name=my.app",
                        "langchain4j.infinispan.embedding-store.file-name=my-app.proto",
                        "langchain4j.infinispan.embedding-store.langchain-item-name=MyItem",
                        "langchain4j.infinispan.embedding-store.metadata-item-name=MyMetadata")
                .run(context -> {
                    assertThat(context).hasNotFailed();

                    Configuration client = clientConfiguration();
                    assertThat(client.servers().get(0).host()).isEqualTo("infinispan.example.com");
                    assertThat(client.servers().get(0).port()).isEqualTo(11333);
                    assertThat(client.security().authentication().enabled()).isTrue();

                    InfinispanStoreConfiguration store = storeConfiguration();
                    assertThat(store.cacheName()).isEqualTo("documents");
                    assertThat(store.dimension()).isEqualTo(3);
                    assertThat(store.distance()).isEqualTo(7);
                    assertThat(store.similarity()).isEqualTo("L2");
                    assertThat(store.cacheConfig()).isEqualTo("<distributed-cache/>");
                    assertThat(store.createCache()).isFalse();
                    assertThat(store.registerSchema()).isFalse();
                    assertThat(store.textFieldAnnotation())
                            .isEqualTo(InfinispanStoreConfiguration.TEXT_FIELD_ANNOTATION_FULLTEXT);
                    assertThat(store.packageItem()).isEqualTo("my.app");
                    assertThat(store.fileName()).isEqualTo("my-app.proto");
                    assertThat(store.langchainItemFullType()).isEqualTo("my.app.MyItem");
                    assertThat(store.metadataFullType()).isEqualTo("my.app.MyMetadata");
                });
    }

    @Test
    void should_not_create_beans_when_disabled() {
        contextRunner
                .withPropertyValues(
                        "langchain4j.infinispan.embedding-store.enabled=false",
                        "langchain4j.infinispan.embedding-store.dimension=384")
                .run(context -> assertThat(context)
                        .hasNotFailed()
                        .doesNotHaveBean(InfinispanEmbeddingStore.class)
                        .doesNotHaveBean(ConfigurationBuilder.class));
        assertThat(storeConstruction.constructed()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"langchain4j.infinispan.username=user", "langchain4j.infinispan.password=secret"})
    void should_fail_when_only_one_credential_is_set(String credential) {
        contextRunner
                .withPropertyValues(credential, "langchain4j.infinispan.embedding-store.dimension=384")
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("Set both 'langchain4j.infinispan.username' and "
                                + "'langchain4j.infinispan.password', or neither of them"));
        assertThat(storeConstruction.constructed()).isEmpty();
    }

    @Test
    void should_use_the_configuration_builder_bean_of_the_user() {
        ConfigurationBuilder userBuilder = new ConfigurationBuilder();
        userBuilder.addServers("first:11222;second:11222");

        contextRunner
                .withBean(ConfigurationBuilder.class, () -> userBuilder)
                .withPropertyValues(
                        "langchain4j.infinispan.host=ignored",
                        "langchain4j.infinispan.username=only-user-is-ignored-too",
                        "langchain4j.infinispan.embedding-store.dimension=384")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(storeConstructorArguments.get(0).get(0)).isSameAs(userBuilder);
                    assertThat(clientConfiguration().servers())
                            .extracting(server -> server.host())
                            .containsExactly("first", "second");
                });
    }

    @Test
    void should_back_off_when_the_user_defines_a_store() {
        InfinispanEmbeddingStore userStore = new InfinispanEmbeddingStore((ConfigurationBuilder) null, null);

        contextRunner
                .withBean(InfinispanEmbeddingStore.class, () -> userStore)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(InfinispanEmbeddingStore.class)).isSameAs(userStore);
                });
        assertThat(storeConstruction.constructed()).containsExactly(userStore);
    }

    @Test
    void should_take_dimension_from_embedding_model() {
        contextRunner
                .withBean(EmbeddingModel.class, () -> MockEmbeddingModel.thatEmbeds(1f, 2f, 3f))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(storeConfiguration().dimension()).isEqualTo(3);
                });
    }

    @Test
    void should_prefer_explicit_dimension_without_resolving_embedding_models() {
        contextRunner
                .withBean("first", EmbeddingModel.class, () -> MockEmbeddingModel.thatEmbeds(1f, 2f, 3f))
                .withBean("second", EmbeddingModel.class, () -> MockEmbeddingModel.thatEmbeds(1f, 2f))
                .withPropertyValues("langchain4j.infinispan.embedding-store.dimension=384")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(storeConfiguration().dimension()).isEqualTo(384);
                });
    }

    @Test
    void should_reject_ambiguous_embedding_models() {
        contextRunner
                .withBean("first", EmbeddingModel.class, () -> MockEmbeddingModel.thatEmbeds(1f, 2f, 3f))
                .withBean("second", EmbeddingModel.class, () -> MockEmbeddingModel.thatEmbeds(1f, 2f))
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .isInstanceOf(NoUniqueBeanDefinitionException.class));
    }

    @Test
    void should_require_dimension_without_embedding_model() {
        contextRunner.run(context -> assertThat(context)
                .getFailure()
                .rootCause()
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Set 'langchain4j.infinispan.embedding-store.dimension'"));
        assertThat(storeConstruction.constructed()).isEmpty();
    }

    @Test
    void should_reject_infinispan_client_older_than_16() {
        assertThatThrownBy(() -> ensureSupportedInfinispanVersion("15.2.6.Final", "15"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("needs the Infinispan client 16 or later, but found 15.2.6.Final")
                .hasMessageContaining("'infinispan.version'");
    }

    @ParameterizedTest
    @ValueSource(strings = {"16", "17", "unknown"})
    void should_accept_infinispan_client_16_or_later(String majorVersion) {
        assertThatCode(() -> ensureSupportedInfinispanVersion("x", majorVersion)).doesNotThrowAnyException();
    }

    @Test
    void should_be_registered_as_auto_configuration() {
        assertThat(ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader()))
                .contains(InfinispanEmbeddingStoreAutoConfiguration.class.getName());
    }

    private Configuration clientConfiguration() {
        return ((ConfigurationBuilder) storeConstructorArguments.get(0).get(0)).build();
    }

    private InfinispanStoreConfiguration storeConfiguration() {
        return (InfinispanStoreConfiguration) storeConstructorArguments.get(0).get(1);
    }
}
