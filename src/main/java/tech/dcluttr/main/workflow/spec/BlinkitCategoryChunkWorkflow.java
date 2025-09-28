package tech.dcluttr.main.workflow.spec;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import tech.dcluttr.main.model.Darkstore;
import tech.dcluttr.main.model.Pair;

import java.util.List;
import java.util.Map;

@WorkflowInterface
public interface BlinkitCategoryChunkWorkflow<T> {
    @WorkflowMethod
    Map<String, Object> runChunkWorkflow(List<Pair<Darkstore, T>> chunkPairs);
}