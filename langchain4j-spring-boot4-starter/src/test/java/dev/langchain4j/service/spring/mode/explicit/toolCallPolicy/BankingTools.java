package dev.langchain4j.service.spring.mode.explicit.toolCallPolicy;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
class BankingTools {

    static final String TRANSFERRED = "transferred 100 EUR to Bob";

    private final List<String> calledTools = new CopyOnWriteArrayList<>();

    @Tool("Transfers money to the given person")
    String transferMoney(@P(name = "to") String to) {
        calledTools.add("transferMoney " + to);
        return TRANSFERRED;
    }

    @Tool("Returns the balance of the account")
    String balance() {
        calledTools.add("balance");
        return "100 EUR";
    }

    List<String> calledTools() {
        return calledTools;
    }
}
