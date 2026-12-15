package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
public class AopProxiedGenericTools implements CustomerLookup<String> {

    public static final String CUSTOMER = "customer 7: Alice";

    @Observed
    @Override
    @Tool(name = "findCustomer", description = "Finds a customer by its id")
    public String findCustomer(@P(name = "customerId") String customerId) {
        return CUSTOMER;
    }
}
