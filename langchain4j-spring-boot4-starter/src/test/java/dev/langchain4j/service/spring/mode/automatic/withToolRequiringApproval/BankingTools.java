package dev.langchain4j.service.spring.mode.automatic.withToolRequiringApproval;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
class BankingTools {

    @Tool(value = "Transfers money to the given person", requiresApproval = true)
    String transferMoney(@P(name = "to") String to) {
        return "transferred 100 EUR to " + to;
    }
}
