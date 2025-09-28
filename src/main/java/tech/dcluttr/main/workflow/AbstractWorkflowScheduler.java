package tech.dcluttr.main.workflow;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.schedules.*;
import io.temporal.serviceclient.WorkflowServiceStubs;
import org.springframework.beans.factory.annotation.Value;

import javax.annotation.PostConstruct;
import java.util.Collections;

/**
 * Abstract base class for all Temporal workflow schedulers. To create a scheduler, extend this
 * class and implement the required methods.
 */
public abstract class AbstractWorkflowScheduler {

    @Value("${spring.temporal.namespace}")
    private String temporalNamespace;

    private ScheduleClient scheduleClient;

    protected AbstractWorkflowScheduler(WorkflowServiceStubs serviceStubs) {
        WorkflowClient client = WorkflowClient.newInstance(serviceStubs);
        this.scheduleClient =
                ScheduleClient.newInstance(
                        serviceStubs,
                        ScheduleClientOptions.newBuilder().setNamespace(getTemporalNamespace()).build());
    }

    protected String getTemporalNamespace() {
        return temporalNamespace;
    }

    protected ScheduleClient getScheduleClient() {
        return scheduleClient;
    }

    /** Returns a unique schedule ID. */
    protected abstract String getScheduleId();

    /** Returns a unique workflow ID. */
    protected abstract String getWorkflowId();

    /** Returns the Temporal task queue name. */
    protected abstract String getTaskQueue();

    /** Returns the workflow Java interface class (the @WorkflowInterface). */
    protected abstract Class<?> getWorkflowType();

    /** Returns the cron schedule. */
    protected abstract String getCronSchedule();

    /** Returns the arguments for the workflow (can be a single value or an array). */
    protected abstract Object getInitialArguments();

    private Schedule buildSchedule(Schedule.Builder builder) {
        return builder
                .setAction(
                        ScheduleActionStartWorkflow.newBuilder()
                                .setWorkflowType(getWorkflowType())
                                .setArguments(getInitialArguments())
                                .setOptions(
                                        WorkflowOptions.newBuilder()
                                                .setWorkflowId(getWorkflowId())
                                                .setTaskQueue(getTaskQueue())
                                                .build())
                                .build())
                .setSpec(
                        ScheduleSpec.newBuilder()
                                .setCronExpressions(Collections.singletonList(getCronSchedule()))
                                .build())
                .build();
    }

    /** Creates or updates the workflow schedule. */
    @PostConstruct
    public void createOrUpdateSchedule() {
        try {
            ScheduleHandle existingSchedule = scheduleClient.getHandle(getScheduleId());
            if (existingSchedule != null) {
                existingSchedule.update(
                        (ScheduleUpdateInput input) -> {
                            Schedule.Builder builder = Schedule.newBuilder(input.getDescription().getSchedule());
                            Schedule schedule = buildSchedule(builder);

                            return new ScheduleUpdate(schedule);
                        });
            }
            return;
        } catch (Exception ignored) {
        }

        Schedule.Builder builder = Schedule.newBuilder();
        Schedule schedule = buildSchedule(builder);

        scheduleClient.createSchedule(getScheduleId(), schedule, ScheduleOptions.newBuilder().build());
    }
}
