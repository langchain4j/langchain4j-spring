package dev.langchain4j.infinispan.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the Infinispan embedding store.
 * <p>
 * The connection to the Infinispan server is configured under {@code langchain4j.infinispan}, the embedding store
 * under {@code langchain4j.infinispan.embedding-store}.
 *
 * @see InfinispanEmbeddingStoreAutoConfiguration
 */
@ConfigurationProperties(prefix = InfinispanEmbeddingStoreProperties.PREFIX)
public class InfinispanEmbeddingStoreProperties {

    static final String PREFIX = "langchain4j.infinispan";
    static final String EMBEDDING_STORE_PREFIX = PREFIX + ".embedding-store";

    /**
     * Host of the Infinispan server. Defaults to localhost.
     */
    private String host;

    /**
     * Hot Rod port of the Infinispan server. Defaults to 11222.
     */
    private Integer port;

    /**
     * User name for authentication. Set it together with the password, or leave both unset to connect without
     * authentication.
     */
    private String username;

    /**
     * Password for authentication. Set it together with the user name.
     */
    private String password;

    /**
     * Settings of the embedding store.
     */
    private EmbeddingStore embeddingStore = new EmbeddingStore();

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public EmbeddingStore getEmbeddingStore() {
        return embeddingStore;
    }

    public void setEmbeddingStore(EmbeddingStore embeddingStore) {
        this.embeddingStore = embeddingStore;
    }

    public static class EmbeddingStore {

        /**
         * Name of the Infinispan cache that holds the embeddings. Defaults to langchain4j-cache.
         */
        private String cacheName;

        /**
         * Dimension of the embeddings. When not set, it is taken from the EmbeddingModel bean.
         */
        private Integer dimension;

        /**
         * Number of nearest neighbours (k) the vector query searches for. Defaults to 3.
         */
        private Integer distance;

        /**
         * Vector similarity of the index: L2, INNER_PRODUCT, MAX_INNER_PRODUCT or COSINE. Defaults to COSINE.
         */
        private String similarity;

        /**
         * Full Infinispan cache configuration used when the cache is created. When not set, a distributed cache that
         * indexes the embeddings is created.
         */
        private String cacheConfig;

        /**
         * Whether to create the cache on the server when it does not exist. Defaults to true. Set it to false when
         * the application user is not allowed to create caches.
         */
        private Boolean createCache;

        /**
         * Whether to register the Protobuf schema of the embeddings on the server. Defaults to true. Set it to false
         * when the application user is not allowed to register schemas.
         */
        private Boolean registerSchema;

        /**
         * Protobuf annotation of the text field. Defaults to @Basic(projectable=true). Set it to
         * {@code @Text(projectable=true, analyzer="standard")} to use the same cache for full-text search with an
         * InfinispanContentRetriever.
         */
        private String textFieldAnnotation;

        /**
         * Package of the Protobuf schema. Defaults to dev.langchain4j. The default schema names depend only on the
         * dimension, so set a different package when several applications with the same dimension but other
         * settings share one Infinispan server.
         */
        private String packageName;

        /**
         * File name of the Protobuf schema. Defaults to {@code <package>.dimension.<dimension>.proto}.
         */
        private String fileName;

        /**
         * Name of the Protobuf message of an embedding entry. Defaults to LangChainItem followed by the dimension.
         */
        private String langchainItemName;

        /**
         * Name of the Protobuf message of the metadata. Defaults to LangChainMetadata followed by the dimension.
         */
        private String metadataItemName;

        public String getCacheName() {
            return cacheName;
        }

        public void setCacheName(String cacheName) {
            this.cacheName = cacheName;
        }

        public Integer getDimension() {
            return dimension;
        }

        public void setDimension(Integer dimension) {
            this.dimension = dimension;
        }

        public Integer getDistance() {
            return distance;
        }

        public void setDistance(Integer distance) {
            this.distance = distance;
        }

        public String getSimilarity() {
            return similarity;
        }

        public void setSimilarity(String similarity) {
            this.similarity = similarity;
        }

        public String getCacheConfig() {
            return cacheConfig;
        }

        public void setCacheConfig(String cacheConfig) {
            this.cacheConfig = cacheConfig;
        }

        public Boolean getCreateCache() {
            return createCache;
        }

        public void setCreateCache(Boolean createCache) {
            this.createCache = createCache;
        }

        public Boolean getRegisterSchema() {
            return registerSchema;
        }

        public void setRegisterSchema(Boolean registerSchema) {
            this.registerSchema = registerSchema;
        }

        public String getTextFieldAnnotation() {
            return textFieldAnnotation;
        }

        public void setTextFieldAnnotation(String textFieldAnnotation) {
            this.textFieldAnnotation = textFieldAnnotation;
        }

        public String getPackageName() {
            return packageName;
        }

        public void setPackageName(String packageName) {
            this.packageName = packageName;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getLangchainItemName() {
            return langchainItemName;
        }

        public void setLangchainItemName(String langchainItemName) {
            this.langchainItemName = langchainItemName;
        }

        public String getMetadataItemName() {
            return metadataItemName;
        }

        public void setMetadataItemName(String metadataItemName) {
            this.metadataItemName = metadataItemName;
        }
    }
}
