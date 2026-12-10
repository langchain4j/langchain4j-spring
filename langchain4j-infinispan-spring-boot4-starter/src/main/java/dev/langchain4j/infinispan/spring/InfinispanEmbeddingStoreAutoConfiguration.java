package dev.langchain4j.infinispan.spring;

import static dev.langchain4j.infinispan.spring.InfinispanEmbeddingStoreProperties.EMBEDDING_STORE_PREFIX;
import static dev.langchain4j.infinispan.spring.InfinispanEmbeddingStoreProperties.PREFIX;
import static dev.langchain4j.internal.Utils.isNullOrBlank;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.infinispan.InfinispanEmbeddingStore;
import java.util.Optional;
import org.infinispan.client.hotrod.configuration.ConfigurationBuilder;
import org.infinispan.commons.util.Version;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration of an {@link InfinispanEmbeddingStore} that connects to an Infinispan server through Hot Rod.
 * <p>
 * The Hot Rod client is configured by a {@link ConfigurationBuilder} bean. By default it is built from the
 * {@code langchain4j.infinispan.host}, {@code port}, {@code username} and {@code password} properties. To configure
 * anything else (TLS, several servers, another SASL mechanism, timeouts), define your own {@link ConfigurationBuilder}
 * bean: the properties above are then ignored. The embedding store adds its own cache configuration and Protobuf
 * marshaller to that builder, so do not share it with other Infinispan clients.
 * <p>
 * The store needs the Infinispan client 16 or later. Spring Boot 3.5 and 4.0 manage Infinispan 15.2; with them, set
 * the {@code infinispan.version} build property to a 16.x version.
 */
@AutoConfiguration
@EnableConfigurationProperties(InfinispanEmbeddingStoreProperties.class)
@ConditionalOnProperty(prefix = EMBEDDING_STORE_PREFIX, name = "enabled", havingValue = "true", matchIfMissing = true)
public class InfinispanEmbeddingStoreAutoConfiguration {

    static final String DEFAULT_HOST = "localhost";
    static final int DEFAULT_PORT = 11222;
    static final String DEFAULT_CACHE_NAME = "langchain4j-cache";
    static final int MIN_INFINISPAN_MAJOR_VERSION = 16;

    @Bean
    @ConditionalOnMissingBean
    public ConfigurationBuilder infinispanConfigurationBuilder(InfinispanEmbeddingStoreProperties properties) {
        boolean hasUsername = !isNullOrBlank(properties.getUsername());
        boolean hasPassword = !isNullOrBlank(properties.getPassword());
        if (hasUsername != hasPassword) {
            throw new IllegalArgumentException(
                    "Set both '" + PREFIX + ".username' and '" + PREFIX + ".password', or neither of them");
        }

        ConfigurationBuilder builder = new ConfigurationBuilder();
        builder.addServer()
                .host(Optional.ofNullable(properties.getHost()).orElse(DEFAULT_HOST))
                .port(Optional.ofNullable(properties.getPort()).orElse(DEFAULT_PORT));
        if (hasUsername) {
            builder.security()
                    .authentication()
                    .username(properties.getUsername())
                    .password(properties.getPassword());
        }
        return builder;
    }

    @Bean
    @ConditionalOnMissingBean
    public InfinispanEmbeddingStore infinispanEmbeddingStore(
            InfinispanEmbeddingStoreProperties properties,
            ConfigurationBuilder infinispanConfigurationBuilder,
            ObjectProvider<EmbeddingModel> embeddingModelProvider) {
        ensureSupportedInfinispanVersion(Version.getVersion(), Version.getMajor());

        InfinispanEmbeddingStoreProperties.EmbeddingStore store = properties.getEmbeddingStore();
        InfinispanEmbeddingStore.Builder builder = InfinispanEmbeddingStore.builder()
                .infinispanConfigBuilder(infinispanConfigurationBuilder)
                .cacheName(Optional.ofNullable(store.getCacheName()).orElse(DEFAULT_CACHE_NAME))
                .dimension(resolveDimension(store.getDimension(), embeddingModelProvider))
                .distance(store.getDistance())
                .similarity(store.getSimilarity())
                .cacheConfig(store.getCacheConfig())
                .textFieldAnnotation(store.getTextFieldAnnotation())
                .packageName(store.getPackageName())
                .fileName(store.getFileName())
                .langchainItemName(store.getLangchainItemName())
                .metadataItemName(store.getMetadataItemName());
        if (store.getCreateCache() != null) {
            builder.createCache(store.getCreateCache());
        }
        if (store.getRegisterSchema() != null) {
            builder.registerSchema(store.getRegisterSchema());
        }
        return builder.build();
    }

    private static int resolveDimension(Integer dimension, ObjectProvider<EmbeddingModel> embeddingModelProvider) {
        if (dimension != null) {
            return dimension;
        }
        EmbeddingModel embeddingModel = embeddingModelProvider.getIfAvailable();
        if (embeddingModel == null) {
            throw new IllegalArgumentException("Set '" + EMBEDDING_STORE_PREFIX
                    + ".dimension' or define an EmbeddingModel bean, so that the dimension of the embeddings is known");
        }
        return embeddingModel.dimension();
    }

    static void ensureSupportedInfinispanVersion(String version, String majorVersion) {
        int major;
        try {
            major = Integer.parseInt(majorVersion);
        } catch (NumberFormatException e) {
            return; // an unknown version format is not a reason to refuse starting
        }
        if (major < MIN_INFINISPAN_MAJOR_VERSION) {
            throw new IllegalStateException("The LangChain4j Infinispan embedding store needs the Infinispan client "
                    + MIN_INFINISPAN_MAJOR_VERSION + " or later, but found " + version + ". "
                    + "Spring Boot 3.5 and 4.0 manage Infinispan 15.2: set the 'infinispan.version' build property "
                    + "(Maven property or Gradle 'ext' property) to a 16.x version, "
                    + "or import org.infinispan:infinispan-bom 16.x before Spring Boot's dependency management");
        }
    }
}
