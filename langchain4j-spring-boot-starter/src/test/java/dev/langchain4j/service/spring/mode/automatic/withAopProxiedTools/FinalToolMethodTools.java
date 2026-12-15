package dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * Not a {@code @Component}: only {@link FinalToolMethodTest} registers it, so the other tests of this package do not
 * get its tools.
 */
public class FinalToolMethodTools {

    @Observed
    @Tool(name = "getCustomerName", description = "Returns the name of a customer")
    public String getCustomerName(@P(name = "customerId") String customerId) {
        return "Alice";
    }

    /**
     * The proxy cannot override a final method, so calling it through the proxy would skip {@link ObservingAspect}.
     */
    @Observed
    @Tool(name = "deleteCustomer", description = "Deletes a customer")
    public final String deleteCustomer(@P(name = "customerId") String customerId) {
        return "deleted";
    }
}
