package tech.dcluttr.main.workflow.impl;

import io.temporal.spring.boot.WorkflowImpl;
import tech.dcluttr.main.model.Category;
import tech.dcluttr.main.model.Darkstore;
import tech.dcluttr.main.model.Pair;
import tech.dcluttr.main.workflow.AbstractScraperWorkflow;
import tech.dcluttr.main.workflow.config.ScraperConfiguration;
import tech.dcluttr.main.strategy.impl.BlinkitCategoryStrategy;
import tech.dcluttr.main.workflow.spec.BlinkitCategoryChunkWorkflow;

import java.util.List;
import java.util.Map;

/**
 * Blinkit Category Scraper Workflow Implementation.
 *
 * This implementation is now trivial - it simply delegates to the BaseScraperWorkflow
 * with the Blinkit Category strategy. All the complex logic has been moved to the
 * base class and strategy, eliminating code duplication.
 *
 * Before refactoring: 152 lines of complex workflow logic
 * After refactoring: 15 lines of delegation code
 */
@WorkflowImpl(taskQueues = "blinkit-scraper-queue")
public class BlinkitCategoryChunkWorkflowImpl extends AbstractScraperWorkflow<Category>
        implements BlinkitCategoryChunkWorkflow<Category> {

    //    @Autowired
    public BlinkitCategoryChunkWorkflowImpl(BlinkitCategoryStrategy strategy,
                                       ScraperConfiguration config) {
        super(strategy, config);
    }

    @Override
    public Map<String, Object> runChunkWorkflow(List<Pair<Darkstore, Category>> chunkPairs) {
        return super.runChunk(chunkPairs);
    }
}
