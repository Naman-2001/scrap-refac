package tech.dcluttr.main.workflow.impl;

import io.temporal.spring.boot.WorkflowImpl;
import tech.dcluttr.main.model.Category;
import tech.dcluttr.main.workflow.AbstractScraperWorkflow;
import tech.dcluttr.main.workflow.config.ScraperConfiguration;
import tech.dcluttr.main.strategy.impl.BlinkitCategoryStrategy;
import tech.dcluttr.main.workflow.spec.BlinkitCategoryWorkflow;

import java.util.Map;

/**
 * Blinkit Category Scraper Workflow Implementation.
 * <p>
 * This implementation is now trivial - it simply delegates to the BaseScraperWorkflow
 * with the Blinkit Category strategy. All the complex logic has been moved to the
 * base class and strategy, eliminating code duplication.
 * <p>
 * Before refactoring: 152 lines of complex workflow logic
 * After refactoring: 15 lines of delegation code
 */
@WorkflowImpl(taskQueues = "blinkit-scraper-queue")
public class BlinkitCategoryWorkflowImpl extends AbstractScraperWorkflow<Category>
        implements BlinkitCategoryWorkflow {

    //    @Autowired
    public BlinkitCategoryWorkflowImpl(BlinkitCategoryStrategy strategy,
                                       ScraperConfiguration config) {
        super(strategy, config);
    }

    @Override
    public Map<String, Object> runBlinkitScraper(String batchIndex) {
        return super.run(Integer.parseInt(batchIndex));
    }
}
