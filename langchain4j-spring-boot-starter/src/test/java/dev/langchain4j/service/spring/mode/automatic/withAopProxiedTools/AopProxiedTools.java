package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.ReturnBehavior;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class AopProxiedTools {

    public static final String ORDER_STATUS = "order 42: shipped, arrives tomorrow";

    public static final String FOUND_BY_NUMBER_AS_STRING = "found by the number as a string: 42";
    public static final String FOUND_BY_NUMBER_AS_INT = "found by the number as an int: 42";

    private final List<String> invokedMethods = new CopyOnWriteArrayList<>();

    /**
     * The AI Service returns this result to the caller, without asking the model again.
     */
    @Observed
    @Tool(name = "getOrderStatus", description = "Returns the delivery status of an order", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String getOrderStatus(@P(name = "orderId") String orderId) {
        invokedMethods.add("getOrderStatus(String)");
        return ORDER_STATUS;
    }

    /**
     * Two overloads, exposed as two tools: each call must run its own overload.
     */
    @Observed
    @Tool(name = "findOrderByNumberAsString", description = "Finds an order by its number, given as a string")
    public String findOrder(@P(name = "number") String number) {
        invokedMethods.add("findOrder(String)");
        return FOUND_BY_NUMBER_AS_STRING;
    }

    @Observed
    @Tool(name = "findOrderByNumberAsInt", description = "Finds an order by its number, given as an int")
    public String findOrder(@P(name = "number") int number) {
        invokedMethods.add("findOrder(int)");
        return FOUND_BY_NUMBER_AS_INT;
    }

    public List<String> invokedMethods() {
        return invokedMethods;
    }
}
