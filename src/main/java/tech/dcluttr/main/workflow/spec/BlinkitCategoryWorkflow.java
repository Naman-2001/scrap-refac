package tech.dcluttr.main.workflow.spec;


import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

import java.util.Map;

@WorkflowInterface
public interface BlinkitCategoryWorkflow {

    @WorkflowMethod
    Map<String, Object> runBlinkitScraper(String batchIndex);
}
