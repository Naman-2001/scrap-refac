package tech.dcluttr.main.workflow.impl;

import io.temporal.serviceclient.WorkflowServiceStubs;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tech.dcluttr.main.strategy.config.BlinkitCategoryScraperConfig;
import tech.dcluttr.main.workflow.AbstractWorkflowScheduler;
import tech.dcluttr.main.workflow.spec.BlinkitCategoryWorkflow;

@Component
public class BlinkitCategoryScheduler extends AbstractWorkflowScheduler {

    private final BlinkitCategoryScraperConfig config =  new BlinkitCategoryScraperConfig();

    @Autowired
    public BlinkitCategoryScheduler(WorkflowServiceStubs serviceStubs) {
        super(serviceStubs);
    }

    @Override
    protected String getScheduleId() {
        return config.getScheduleId();
    }

    @Override
    protected String getWorkflowId() {
        return config.getWorkflowId();
    }

    @Override
    protected String getTaskQueue() {
        return config.getTaskQueue();
    }

    @Override
    protected Class<?> getWorkflowType() {
        return BlinkitCategoryWorkflow.class;
    }

    @Override
    protected String getCronSchedule() {
        return config.getCronSchedule();
    }

    @Override
    protected Object getInitialArguments() {
        return 0; // batchIndex = 0
    }
}
