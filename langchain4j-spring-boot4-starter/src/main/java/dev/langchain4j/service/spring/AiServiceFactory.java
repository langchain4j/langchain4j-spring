package dev.langchain4j.service.spring;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.moderation.ModerationModel;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.AiServiceTool;
import dev.langchain4j.service.tool.DefaultToolExecutor;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.policy.ToolCallApprover;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import org.springframework.beans.factory.FactoryBean;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static dev.langchain4j.agent.tool.ToolSpecifications.toolSpecificationFrom;
import static dev.langchain4j.internal.Utils.isNullOrEmpty;
import static org.springframework.aop.framework.AopProxyUtils.ultimateTargetClass;
import static org.springframework.aop.support.AopUtils.isAopProxy;

class AiServiceFactory implements FactoryBean<Object> {

    private final Class<Object> aiServiceClass;
    private ChatModel chatModel;
    private StreamingChatModel streamingChatModel;
    private ChatMemory chatMemory;
    private ChatMemoryProvider chatMemoryProvider;
    private ContentRetriever contentRetriever;
    private RetrievalAugmentor retrievalAugmentor;
    private ModerationModel moderationModel;
    private ToolProvider toolProvider;
    private ToolExecutionErrorHandler toolExecutionErrorHandler;
    private ToolArgumentsErrorHandler toolArgumentsErrorHandler;
    private ToolCallPolicy toolCallPolicy;
    private ToolCallApprover toolCallApprover;
    private List<Object> tools;

    public AiServiceFactory(Class<Object> aiServiceClass) {
        this.aiServiceClass = aiServiceClass;
    }

    public void setChatModel(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public void setStreamingChatModel(StreamingChatModel streamingChatModel) {
        this.streamingChatModel = streamingChatModel;
    }

    public void setChatMemory(ChatMemory chatMemory) {
        this.chatMemory = chatMemory;
    }

    public void setChatMemoryProvider(ChatMemoryProvider chatMemoryProvider) {
        this.chatMemoryProvider = chatMemoryProvider;
    }

    public void setContentRetriever(ContentRetriever contentRetriever) {
        this.contentRetriever = contentRetriever;
    }

    public void setRetrievalAugmentor(RetrievalAugmentor retrievalAugmentor) {
        this.retrievalAugmentor = retrievalAugmentor;
    }

    public void setModerationModel(ModerationModel moderationModel) {
        this.moderationModel = moderationModel;
    }

    public void setToolProvider(ToolProvider toolProvider) {
        this.toolProvider = toolProvider;
    }

    public void setToolExecutionErrorHandler(ToolExecutionErrorHandler toolExecutionErrorHandler) {
        this.toolExecutionErrorHandler = toolExecutionErrorHandler;
    }

    public void setToolArgumentsErrorHandler(ToolArgumentsErrorHandler toolArgumentsErrorHandler) {
        this.toolArgumentsErrorHandler = toolArgumentsErrorHandler;
    }

    public void setToolCallPolicy(ToolCallPolicy toolCallPolicy) {
        this.toolCallPolicy = toolCallPolicy;
    }

    public void setToolCallApprover(ToolCallApprover toolCallApprover) {
        this.toolCallApprover = toolCallApprover;
    }

    public void setTools(List<Object> tools) {
        this.tools = tools;
    }

    @Override
    public Object getObject() {

        AiServices<Object> builder = AiServices.builder(aiServiceClass);

        if (chatModel != null) {
            builder = builder.chatModel(chatModel);
        }

        if (streamingChatModel != null) {
            builder = builder.streamingChatModel(streamingChatModel);
        }

        if (chatMemory != null) {
            builder.chatMemory(chatMemory);
        }

        if (chatMemoryProvider != null) {
            builder.chatMemoryProvider(chatMemoryProvider);
        }

        if (retrievalAugmentor != null) {
            builder = builder.retrievalAugmentor(retrievalAugmentor);
        } else if (contentRetriever != null) {
            builder = builder.contentRetriever(contentRetriever);
        }

        if (moderationModel != null) {
            builder = builder.moderationModel(moderationModel);
        }

        if (toolProvider != null) {
            builder = builder.toolProvider(toolProvider);
        }

        if (toolExecutionErrorHandler != null) {
            builder = builder.toolExecutionErrorHandler(toolExecutionErrorHandler);
        }

        if (toolArgumentsErrorHandler != null) {
            builder = builder.toolArgumentsErrorHandler(toolArgumentsErrorHandler);
        }

        if (toolCallPolicy != null) {
            builder = builder.toolCallPolicy(toolCallPolicy);
        }

        if (toolCallApprover != null) {
            builder = builder.toolCallApprover(toolCallApprover);
        }

        if (!isNullOrEmpty(tools)) {
            for (Object tool : tools) {
                if (isAopProxy(tool)) {
                    builder = builder.tools(aopEnhancedTools(tool));
                } else {
                    builder = builder.tools(tool);
                }
            }
        }

        return builder.build();
    }

    @Override
    public Class<?> getObjectType() {
        return aiServiceClass;
    }

    @Override
    public boolean isSingleton() {
        return true; // TODO
    }

    /**
     * TODO
     *  getObjectType() getObject() invocations may arrive early in the bootstrap process, even ahead of any post-processor setup.
     * <p>
     * TODO
     * The container is only responsible for managing the lifecycle of the FactoryBean instance, not the lifecycle
     * of the objects created by the FactoryBean. Therefore, a destroy method on an exposed bean object
     * (such as java.io.Closeable.close()) will not be called automatically.
     * Instead, a FactoryBean should implement DisposableBean and delegate any such close call to the underlying object.
     */

    private List<AiServiceTool> aopEnhancedTools(Object enhancedTool) {
        List<AiServiceTool> tools = new ArrayList<>();
        Class<?> originalToolClass = ultimateTargetClass(enhancedTool);
        for (Method originalToolMethod : originalToolClass.getDeclaredMethods()) {
            Tool toolAnnotation = originalToolMethod.getAnnotation(Tool.class);
            if (toolAnnotation == null) {
                continue;
            }
            Method enhancedToolMethod = invocableMethod(originalToolMethod, enhancedTool.getClass());
            if (enhancedToolMethod == null) {
                continue;
            }
            tools.add(AiServiceTool.builder()
                    .toolSpecification(toolSpecificationFrom(originalToolMethod))
                    .toolExecutor(new DefaultToolExecutor(enhancedTool, originalToolMethod, enhancedToolMethod))
                    .returnBehavior(toolAnnotation.returnBehavior())
                    .build());
        }
        return tools;
    }

    /**
     * Finds the method of the proxy that overrides the given method of the original class: the one with the same name
     * and the same parameter types, because the proxy can have several methods with the same name (overloads), and
     * each of them can be a tool of its own.
     */
    private static Method invocableMethod(Method originalMethod, Class<?> proxyClass) {
        return Stream.concat(Arrays.stream(proxyClass.getMethods()), Arrays.stream(proxyClass.getDeclaredMethods()))
                .filter(proxyMethod -> proxyMethod.getName().equals(originalMethod.getName()))
                .filter(proxyMethod -> Arrays.equals(proxyMethod.getParameterTypes(), originalMethod.getParameterTypes()))
                .findFirst()
                .orElse(null);
    }
}
