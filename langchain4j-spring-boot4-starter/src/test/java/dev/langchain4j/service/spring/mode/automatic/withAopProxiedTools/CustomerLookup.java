package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

/**
 * A generic interface: a class that implements it gets a bridge method from the compiler, and a JDK proxy of the class
 * declares the method with the erased parameter type ({@code Object}).
 */
public interface CustomerLookup<K> {

    String findCustomer(K customerId);
}
