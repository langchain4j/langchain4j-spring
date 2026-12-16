package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes {@link ObservingAspect} proxy the {@code @Tool} method it annotates, as an application's own aspect would.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Observed {
}
