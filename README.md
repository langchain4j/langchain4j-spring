# LangChain4j for Spring Boot

Spring Boot starters for [LangChain4j](https://github.com/langchain4j/langchain4j), the Java library for building
applications and agents with large language models (LLMs).

The starters configure LangChain4j models and stores from your `application.properties`, and let you declare
AI Services as Spring beans with `@AiService`.

**[Documentation](https://docs.langchain4j.dev/tutorials/spring-boot-integration)**

## Spring Boot versions

Every starter comes in two variants. Add one of these suffixes to the prefix in the table below:

- `-spring-boot4-starter` for **Spring Boot 4**
- `-spring-boot-starter` for **Spring Boot 3**

## Starters

| Prefix | What it provides |
|---|---|
| `langchain4j` | Declarative AI Services (`@AiService`) |
| `langchain4j-anthropic` | Anthropic chat models |
| `langchain4j-azure-open-ai` | Azure OpenAI models |
| `langchain4j-google-ai-gemini` | Google AI Gemini models |
| `langchain4j-mistral-ai` | Mistral AI models |
| `langchain4j-ollama` | Ollama models |
| `langchain4j-open-ai` | OpenAI models |
| `langchain4j-open-ai-official` | OpenAI models, using the official OpenAI Java SDK |
| `langchain4j-vertex-ai-gemini` | Google Vertex AI Gemini models |
| `langchain4j-voyage-ai` | Voyage AI embedding and scoring models |
| `langchain4j-azure-ai-search` | Azure AI Search embedding store |
| `langchain4j-azure-cosmos-mongo-vcore` | Azure Cosmos DB for MongoDB vCore embedding store |
| `langchain4j-azure-cosmos-nosql` | Azure Cosmos DB for NoSQL embedding store |
| `langchain4j-azure-documentdb` | Azure DocumentDB embedding store |
| `langchain4j-elasticsearch` | Elasticsearch embedding store |
| `langchain4j-milvus` | Milvus embedding store |

For example, the starter for OpenAI on Spring Boot 4 is `langchain4j-open-ai-spring-boot4-starter`.
The [documentation](https://docs.langchain4j.dev/tutorials/spring-boot-integration) shows the current versions.

This repository also contains:

- `langchain4j-http-client-spring-restclient` (Spring Boot 3) and `langchain4j-http-client-spring-boot4-restclient`
  (Spring Boot 4): an HTTP client for LangChain4j based on Spring's `RestClient`.
- `langchain4j-reactor`: lets AI Service methods return Project Reactor types (`Flux`, `Mono`).

Starters for community integrations are in the
[langchain4j-community](https://github.com/langchain4j/langchain4j-community) repository.

## Get help and report issues

Ask on [Discord](https://discord.gg/JzTFvyjG6R) or in
[GitHub Discussions](https://github.com/langchain4j/langchain4j/discussions).
Please submit issues and feature requests [here](https://github.com/langchain4j/langchain4j/issues/new/choose).
