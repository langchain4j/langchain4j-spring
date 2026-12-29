package dev.langchain4j.service.spring;

import dev.langchain4j.classinstance.ClassInstanceLoader;
import dev.langchain4j.spi.classloading.ClassInstanceFactory;
import org.springframework.beans.factory.BeanFactory;

/**
 * Creates the guardrails that are declared by class: takes the bean of this class from the {@link BeanFactory}
 * the AI Service belongs to, or falls back to the default of LangChain4j if there is no such bean.
 * If there are several candidate beans and none is primary, it fails instead of choosing one.
 */
class BeanFactoryClassInstanceFactory implements ClassInstanceFactory {

    private final BeanFactory beanFactory;

    BeanFactoryClassInstanceFactory(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Override
    public <T> T getInstanceOfClass(Class<T> clazz) {
        T bean = beanFactory.getBeanProvider(clazz).getIfAvailable();
        return bean != null ? bean : ClassInstanceLoader.getClassInstance(clazz);
    }
}
