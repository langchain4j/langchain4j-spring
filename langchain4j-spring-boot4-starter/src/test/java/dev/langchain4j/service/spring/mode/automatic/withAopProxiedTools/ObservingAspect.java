package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Proxies every bean method annotated with {@link Observed}, the way an application's aspect (a transaction, a metric,
 * a log) proxies a bean that happens to have {@code @Tool} methods.
 */
@Aspect
@Component
public class ObservingAspect {

    private final List<String> observedMethods = new CopyOnWriteArrayList<>();

    @Around("@annotation(observed)")
    public Object around(ProceedingJoinPoint joinPoint, Observed observed) throws Throwable {
        observedMethods.add(((MethodSignature) joinPoint.getSignature()).toShortString());
        return joinPoint.proceed();
    }

    public List<String> observedMethods() {
        return observedMethods;
    }
}
