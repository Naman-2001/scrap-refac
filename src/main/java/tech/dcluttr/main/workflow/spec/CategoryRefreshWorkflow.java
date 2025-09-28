package tech.dcluttr.main.workflow.spec;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import tech.dcluttr.main.model.RefreshWorkflowInput;

@WorkflowInterface
public interface CategoryRefreshWorkflow {
    @WorkflowMethod
    void run(RefreshWorkflowInput input);
}