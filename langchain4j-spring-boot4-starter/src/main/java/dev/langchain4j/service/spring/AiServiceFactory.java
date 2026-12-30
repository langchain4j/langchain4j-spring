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
import dev.langchain4j.service.tool.HallucinatedToolNameHandler;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.policy.ToolCallApprover;
import dev.langchain4j.service.tool.policy.ToolCallPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.FactoryBean;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static dev.langchain4j.agent.tool.ToolSpecifications.toolSpecificationFrom;
import static dev.langchain4j.internal.Utils.isNullOrEmpty;
import static org.springframework.aop.framework.AopProxyUtils.ultimateTargetClass;
import static org.springframework.aop.support.AopUtils.isAopProxy;

class AiServiceFactory implements FactoryBean<Object> {

    private static final Logger log = LoggerFactory.getLogger(AiServiceFactory.class);

    private final Class<Object> aiServiceClass;
    private ChatModel chatModel;
    private StreamingChatModel streamingChatModel;
    private ChatMemory chatMemory;
    private ChatMemoryProvider chatMemoryProvider;
    private ContentRetriever contentRetriever;
    private RetrievalAugmentor retrievalAugmentor;
    private ModerationModel moderationModel;
    private List<Object> tools;
    private ToolProvider toolProvider;
    private ToolExecutionErrorHandler toolExecutionErrorHandler;
    private ToolArgumentsErrorHandler toolArgumentsErrorHandler;
    private HallucinatedToolNameHandler hallucinatedToolNameStrategy;
    private ToolCallPolicy toolCallPolicy;
    private ToolCallApprover toolCallApprover;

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

    public void setTools(List<Object> tools) {
        this.tools = tools;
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

    public void setHallucinatedToolNameStrategy(HallucinatedToolNameHandler hallucinatedToolNameStrategy) {
        this.hallucinatedToolNameStrategy = hallucinatedToolNameStrategy;
    }

    public void setToolCallPolicy(ToolCallPolicy toolCallPolicy) {
        this.toolCallPolicy = toolCallPolicy;
    }

    public void setToolCallApprover(ToolCallApprover toolCallApprover) {
        this.toolCallApprover = toolCallApprover;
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

        if (!isNullOrEmpty(tools)) {
            for (Object tool : tools) {
                if (isAopProxy(tool)) {
                    builder = builder.tools(aopEnhancedTools(tool));
                } else {
                    builder = builder.tools(tool);
                }
            }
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

        if (hallucinatedToolNameStrategy != null) {
            builder = builder.hallucinatedToolNameStrategy(hallucinatedToolNameStrategy);
        }

        if (toolCallPolicy != null) {
            builder = builder.toolCallPolicy(toolCallPolicy);
        }

        if (toolCallApprover != null) {
            builder = builder.toolCallApprover(toolCallApprover);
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
            if (toolAnnotation == null || originalToolMethod.isBridge()) {
                continue; // the compiler copies the annotation to the bridge method of a generic method
            }
            Method enhancedToolMethod = invocableMethod(originalToolMethod, enhancedTool.getClass());
            if (enhancedToolMethod == null) {
                log.warn("@Tool method {}.{} is skipped: the Spring proxy of the bean does not override it (for example, "
                                + "because it is final), so it would run without the advice of the proxy. To use it as a tool, "
                                + "make it non-final (and, for a JDK dynamic proxy, declare it in an interface of the bean).",
                        originalToolClass.getName(), originalToolMethod.getName());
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
     * Finds the method of the proxy that the given method of the original class is called through: the one with the
     * same name and the same parameter types, because the proxy can have several methods with the same name
     * (overloads), and each of them can be a tool of its own. A proxy that implements a generic interface declares the
     * method with the erased parameter types instead (for example {@code Object}), which accept the original ones.
     * Only the methods that the proxy declares itself are called through the proxy: a method that it cannot override,
     * such as a final one, would run without the advice of the proxy.
     */
    private static Method invocableMethod(Method originalMethod, Class<?> proxyClass) {
        Method compatibleMethod = null;
        for (Method proxyMethod : proxyClass.getDeclaredMethods()) {
            if (proxyMethod.isBridge() || !proxyMethod.getName().equals(originalMethod.getName())) {
                continue;
            }
            if (Arrays.equals(proxyMethod.getParameterTypes(), originalMethod.getParameterTypes())) {
                return proxyMethod;
            }
            if (compatibleMethod == null && acceptsArgumentsOf(proxyMethod, originalMethod)) {
                compatibleMethod = proxyMethod;
            }
        }
        return compatibleMethod;
    }

    private static boolean acceptsArgumentsOf(Method proxyMethod, Method originalMethod) {
        Class<?>[] proxyParameterTypes = proxyMethod.getParameterTypes();
        Class<?>[] originalParameterTypes = originalMethod.getParameterTypes();
        if (proxyParameterTypes.length != originalParameterTypes.length) {
            return false;
        }
        for (int i = 0; i < proxyParameterTypes.length; i++) {
            if (!proxyParameterTypes[i].isAssignableFrom(originalParameterTypes[i])) {
                return false;
            }
        }
        return true;
    }
}
