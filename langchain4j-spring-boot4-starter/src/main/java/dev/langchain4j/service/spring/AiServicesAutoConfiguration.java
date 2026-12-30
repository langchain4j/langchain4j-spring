package dev.langchain4j.service.spring;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.moderation.ModerationModel;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.IllegalConfigurationException;
import dev.langchain4j.service.spring.event.AiServiceRegisteredEvent;
import dev.langchain4j.service.tool.HallucinatedToolNameHandler;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.service.tool.ToolProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.beans.PropertyValue;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.config.RuntimeBeanReference;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.GenericBeanDefinition;
import org.springframework.beans.factory.support.ManagedList;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.context.annotation.Bean;

import java.lang.reflect.Method;
import java.util.*;

import static dev.langchain4j.internal.Exceptions.illegalArgument;
import static dev.langchain4j.internal.Utils.isNotNullOrBlank;
import static dev.langchain4j.internal.Utils.isNullOrBlank;
import static dev.langchain4j.service.IllegalConfigurationException.illegalConfiguration;
import static dev.langchain4j.service.spring.AiServiceWiringMode.AUTOMATIC;
import static dev.langchain4j.service.spring.AiServiceWiringMode.EXPLICIT;

public class AiServicesAutoConfiguration implements ApplicationEventPublisherAware {

    private static final Logger log = LoggerFactory.getLogger(AiServicesAutoConfiguration.class);

    private ApplicationEventPublisher eventPublisher;

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Bean
    BeanFactoryPostProcessor aiServicesRegisteringBeanFactoryPostProcessor() {
        return beanFactory -> {

            // all components available in the application context
            String[] chatModels = beanFactory.getBeanNamesForType(ChatModel.class);
            String[] streamingChatModels = beanFactory.getBeanNamesForType(StreamingChatModel.class);
            String[] chatMemories = beanFactory.getBeanNamesForType(ChatMemory.class);
            String[] chatMemoryProviders = beanFactory.getBeanNamesForType(ChatMemoryProvider.class);
            String[] contentRetrievers = beanFactory.getBeanNamesForType(ContentRetriever.class);
            String[] retrievalAugmentors = beanFactory.getBeanNamesForType(RetrievalAugmentor.class);
            String[] moderationModels = beanFactory.getBeanNamesForType(ModerationModel.class);
            String[] toolProviders = beanFactory.getBeanNamesForType(ToolProvider.class);
            String[] toolExecutionErrorHandlers = beanFactory.getBeanNamesForType(ToolExecutionErrorHandler.class);
            String[] toolArgumentsErrorHandlers = beanFactory.getBeanNamesForType(ToolArgumentsErrorHandler.class);
            String[] hallucinatedToolNameHandlers = beanFactory.getBeanNamesForType(HallucinatedToolNameHandler.class);

            Set<String> toolBeanNames = new HashSet<>();
            List<ToolSpecification> toolSpecifications = new ArrayList<>();
            for (String beanName : beanFactory.getBeanDefinitionNames()) {
                try {
                    String beanClassName = beanFactory.getBeanDefinition(beanName).getBeanClassName();
                    if (beanClassName == null) {
                        continue;
                    }
                    Class<?> beanClass = Class.forName(beanClassName);
                    for (Method beanMethod : beanClass.getDeclaredMethods()) {
                        if (beanMethod.isAnnotationPresent(Tool.class)) {
                            toolBeanNames.add(beanName);
                            try {
                                toolSpecifications.add(ToolSpecifications.toolSpecificationFrom(beanMethod));
                            } catch (Exception e) {
                                log.warn("Cannot convert %s.%s method annotated with @Tool into ToolSpecification"
                                        .formatted(beanClass.getName(), beanMethod.getName()), e);
                            }
                        }
                    }
                } catch (Exception e) {
                    // TODO
                }
            }

            String[] aiServices = beanFactory.getBeanNamesForAnnotation(AiService.class);
            for (String aiService : aiServices) {
                Class<?> aiServiceClass = beanFactory.getType(aiService);

                GenericBeanDefinition aiServiceBeanDefinition = new GenericBeanDefinition();
                aiServiceBeanDefinition.setBeanClass(AiServiceFactory.class);
                aiServiceBeanDefinition.getConstructorArgumentValues().addGenericArgumentValue(aiServiceClass);
                MutablePropertyValues propertyValues = aiServiceBeanDefinition.getPropertyValues();

                AiService aiServiceAnnotation = aiServiceClass.getAnnotation(AiService.class);

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ChatModel.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.chatModel(),
                        chatModels,
                        "chatModel",
                        "chatModel",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        StreamingChatModel.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.streamingChatModel(),
                        streamingChatModels,
                        "streamingChatModel",
                        "streamingChatModel",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ChatMemory.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.chatMemory(),
                        chatMemories,
                        "chatMemory",
                        "chatMemory",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ChatMemoryProvider.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.chatMemoryProvider(),
                        chatMemoryProviders,
                        "chatMemoryProvider",
                        "chatMemoryProvider",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ContentRetriever.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.contentRetriever(),
                        contentRetrievers,
                        "contentRetriever",
                        "contentRetriever",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        RetrievalAugmentor.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.retrievalAugmentor(),
                        retrievalAugmentors,
                        "retrievalAugmentor",
                        "retrievalAugmentor",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ModerationModel.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.moderationModel(),
                        moderationModels,
                        "moderationModel",
                        "moderationModel",
                        propertyValues
                );

                if (aiServiceAnnotation.wiringMode() == EXPLICIT) {
                    List<String> resolvedTools = new ArrayList<>();
                    for (String toolBeanName : aiServiceAnnotation.tools()) {
                        String resolved = resolve(beanFactory, toolBeanName, aiServiceClass, "tools");
                        if (isNotNullOrBlank(resolved)) {
                            for (String singleBeanName : resolved.split(",")) {
                                String trimmed = singleBeanName.trim();
                                if (isNotNullOrBlank(trimmed)) {
                                    resolvedTools.add(trimmed);
                                }
                            }
                        }
                    }
                    propertyValues.add("tools", toManagedList(resolvedTools));
                } else if (aiServiceAnnotation.wiringMode() == AUTOMATIC) {
                    propertyValues.add("tools", toManagedList(toolBeanNames));
                } else {
                    throw illegalArgument("Unknown wiring mode: " + aiServiceAnnotation.wiringMode());
                }

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ToolProvider.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.toolProvider(),
                        toolProviders,
                        "toolProvider",
                        "toolProvider",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ToolExecutionErrorHandler.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.toolExecutionErrorHandler(),
                        toolExecutionErrorHandlers,
                        "toolExecutionErrorHandler",
                        "toolExecutionErrorHandler",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        ToolArgumentsErrorHandler.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.toolArgumentsErrorHandler(),
                        toolArgumentsErrorHandlers,
                        "toolArgumentsErrorHandler",
                        "toolArgumentsErrorHandler",
                        propertyValues
                );

                addBeanReference(
                        beanFactory,
                        aiServiceClass,
                        HallucinatedToolNameHandler.class,
                        aiServiceAnnotation,
                        aiServiceAnnotation.hallucinatedToolNameStrategy(),
                        hallucinatedToolNameHandlers,
                        "hallucinatedToolNameStrategy",
                        "hallucinatedToolNameStrategy",
                        propertyValues
                );

                addExplicitOnlyBeanReference(
                        beanFactory,
                        aiServiceClass,
                        aiServiceAnnotation,
                        aiServiceAnnotation.toolCallPolicy(),
                        "toolCallPolicy",
                        propertyValues
                );

                addExplicitOnlyBeanReference(
                        beanFactory,
                        aiServiceClass,
                        aiServiceAnnotation,
                        aiServiceAnnotation.toolCallApprover(),
                        "toolCallApprover",
                        propertyValues
                );

                BeanDefinitionRegistry registry = (BeanDefinitionRegistry) beanFactory;
                registry.removeBeanDefinition(aiService);
                registry.registerBeanDefinition(lowercaseFirstLetter(aiService), aiServiceBeanDefinition);

                if (log.isDebugEnabled()) {
                    log.debug("Registered @AiService bean '{}' for {} using {} wiring mode, configured bean references: {}",
                            lowercaseFirstLetter(aiService), aiServiceClass.getName(), aiServiceAnnotation.wiringMode(),
                            configuredBeanReferences(propertyValues));
                }

                if (eventPublisher != null) {
                    eventPublisher.publishEvent(new AiServiceRegisteredEvent(this, aiServiceClass, toolSpecifications));
                }
            }
        };
    }

    private static void addBeanReference(ConfigurableListableBeanFactory beanFactory,
                                         Class<?> aiServiceClass,
                                         Class<?> beanType,
                                         AiService aiServiceAnnotation,
                                         String customBeanName,
                                         String[] beanNames,
                                         String annotationAttributeName,
                                         String factoryPropertyName,
                                         MutablePropertyValues propertyValues) {
        if (aiServiceAnnotation.wiringMode() == EXPLICIT) {
            String resolvedBeanName = resolve(beanFactory, customBeanName, aiServiceClass, annotationAttributeName);
            if (isNotNullOrBlank(resolvedBeanName)) {
                propertyValues.add(factoryPropertyName, new RuntimeBeanReference(resolvedBeanName));
            }
        } else if (aiServiceAnnotation.wiringMode() == AUTOMATIC) {
            if (beanNames.length == 1) {
                propertyValues.add(factoryPropertyName, new RuntimeBeanReference(beanNames[0]));
            } else if (beanNames.length > 1) {
                throw conflict(beanType, beanNames, annotationAttributeName);
            }
        } else {
            throw illegalArgument("Unknown wiring mode: " + aiServiceAnnotation.wiringMode());
        }
    }

    /**
     * Adds a bean reference for a component that only the {@link AiServiceWiringMode#EXPLICIT} wiring mode wires:
     * a tool call policy or a tool call approver. Such a component can make an invocation suspend, which changes what
     * every method of the AI Service must be able to return, so wiring it into every AI Service (as the
     * {@link AiServiceWiringMode#AUTOMATIC} wiring mode does) would break the AI Services that cannot suspend: asking
     * for it in the automatic wiring mode is a configuration error instead of a silent surprise.
     */
    private static void addExplicitOnlyBeanReference(ConfigurableListableBeanFactory beanFactory,
                                                     Class<?> aiServiceClass,
                                                     AiService aiServiceAnnotation,
                                                     String customBeanName,
                                                     String attributeName,
                                                     MutablePropertyValues propertyValues) {
        if (aiServiceAnnotation.wiringMode() == EXPLICIT) {
            String resolvedBeanName = resolve(beanFactory, customBeanName, aiServiceClass, attributeName);
            if (isNotNullOrBlank(resolvedBeanName)) {
                propertyValues.add(attributeName, new RuntimeBeanReference(resolvedBeanName));
            }
        } else if (isNotNullOrBlank(customBeanName)) {
            throw illegalConfiguration(
                    "The '%s' attribute of the @AiService annotation on %s requires the %s wiring mode:"
                            + " with the %s wiring mode it would be wired into every AI Service of the application,"
                            + " and an AI Service that cannot suspend an invocation would fail to be built."
                            + " Use @AiService(wiringMode = %s, %s = \"<beanName>\") to wire it into this AI Service only.",
                    attributeName, aiServiceClass.getName(), EXPLICIT, AUTOMATIC, EXPLICIT, attributeName);
        }
    }

    private static Map<String, Object> configuredBeanReferences(MutablePropertyValues propertyValues) {
        Map<String, Object> references = new LinkedHashMap<>();
        for (PropertyValue propertyValue : propertyValues.getPropertyValueList()) {
            if (propertyValue.getValue() instanceof RuntimeBeanReference reference) {
                references.put(propertyValue.getName(), reference.getBeanName());
            } else if (propertyValue.getValue() instanceof List<?> list) {
                references.put(propertyValue.getName(), list.stream()
                        .map(element -> ((RuntimeBeanReference) element).getBeanName())
                        .toList());
            }
        }
        return references;
    }

    private static String resolve(ConfigurableListableBeanFactory beanFactory,
                                  String value,
                                  Class<?> aiServiceClass,
                                  String attributeName) {
        if (isNullOrBlank(value)) {
            return value;
        }
        try {
            return beanFactory.resolveEmbeddedValue(value);
        } catch (IllegalArgumentException e) {
            IllegalConfigurationException exception = illegalConfiguration(
                    "Cannot resolve the '%s' attribute of @AiService on %s: %s",
                    attributeName, aiServiceClass.getName(), e.getMessage());
            exception.initCause(e);
            throw exception;
        }
    }

    private static IllegalConfigurationException conflict(Class<?> beanType, Object[] beanNames, String attributeName) {
        return illegalConfiguration("Conflict: multiple beans of type %s are found: %s. " +
                        "Please specify which one you wish to wire in the @AiService annotation like this: " +
                        "@AiService(wiringMode = EXPLICIT, %s = \"<beanName>\").",
                beanType.getName(), Arrays.toString(beanNames), attributeName);
    }

    private static String lowercaseFirstLetter(String text) {
        if (isNullOrBlank(text)) {
            return text;
        }
        return text.substring(0, 1).toLowerCase() + text.substring(1);
    }

    private static ManagedList<RuntimeBeanReference> toManagedList(Collection<String> beanNames) {
        ManagedList<RuntimeBeanReference> managedList = new ManagedList<>();
        for (String beanName : beanNames) {
            managedList.add(new RuntimeBeanReference(beanName));
        }
        return managedList;
    }
}
