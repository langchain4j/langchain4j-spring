package dev.langchain4j.service.spring.mode.explicit.withAopProxiedToolRequiringApproval;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.service.spring.mode.automatic.withAopProxiedTools.Observed;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class AopProxiedTransferTools {

    private final List<String> calledTools = new CopyOnWriteArrayList<>();

    @Observed
    @Tool(name = "transferMoney", description = "Transfers money to the given person", requiresApproval = true)
    public String transferMoney(@P(name = "to") String to) {
        calledTools.add("transferMoney " + to);
        return "transferred 100 EUR to " + to;
    }

    public List<String> calledTools() {
        return calledTools;
    }
}
