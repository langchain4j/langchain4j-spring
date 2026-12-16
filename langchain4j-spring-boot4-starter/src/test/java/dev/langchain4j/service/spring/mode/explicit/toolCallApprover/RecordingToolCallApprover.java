package dev.langchain4j.service.spring.mode.explicit.toolCallApprover;

import dev.langchain4j.service.tool.policy.ToolCallApprover;
import dev.langchain4j.service.tool.policy.ToolCallApproverDecision;
import dev.langchain4j.service.tool.policy.ToolCallApproverRequest;
import dev.langchain4j.service.tool.policy.ToolCallApproverResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * An approver that records the calls it decided about, like an approver that asks a model or a rule engine.
 */
@Component
class RecordingToolCallApprover implements ToolCallApprover {

    private final List<String> decidedTools = new CopyOnWriteArrayList<>();

    @Override
    public ToolCallApproverResult decide(ToolCallApproverRequest request) {
        request.pendingToolCalls().forEach(call -> decidedTools.add(call.toolExecutionRequest().name()));
        return ToolCallApproverResult.from(ToolCallApproverDecision.approve());
    }

    List<String> decidedTools() {
        return decidedTools;
    }
}
