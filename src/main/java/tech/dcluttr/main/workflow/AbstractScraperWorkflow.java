package tech.dcluttr.main.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Async;
import io.temporal.workflow.ChildWorkflowOptions;
import io.temporal.workflow.Promise;
import io.temporal.workflow.Workflow;
import org.slf4j.Logger;
import tech.dcluttr.main.model.Darkstore;
import tech.dcluttr.main.model.Pair;
import tech.dcluttr.main.model.RefreshWorkflowInput;
import tech.dcluttr.main.strategy.PlatformScrapingStrategy;
import tech.dcluttr.main.workflow.config.ScraperConfiguration;
import tech.dcluttr.main.workflow.model.ScrapingDataSources;
import tech.dcluttr.main.workflow.spec.BlinkitCategoryChunkWorkflow;
import tech.dcluttr.main.workflow.spec.CategoryRefreshWorkflow;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Base workflow that eliminates ALL duplication across platforms and scraper types.
 * Supports Blinkit, Instamart, Zepto for both Category and Keyword scraping.
 * 
 * Uses Template Method pattern to define the common workflow algorithm
 * while delegating platform-specific operations to strategy implementations.
 */
public abstract class AbstractScraperWorkflow<T> {
    
    protected final Logger logger = Workflow.getLogger(this.getClass());
//    protected final RefreshActivity refreshActivity;
    protected final PlatformScrapingStrategy<T> strategy;
    protected final ScraperConfiguration config;
    
    protected AbstractScraperWorkflow(PlatformScrapingStrategy<T> strategy, ScraperConfiguration config) {
        this.strategy = strategy;
        this.config = config;
        
        // Initialize activity stubs with configuration
        ActivityOptions activityOptions = ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofMinutes(config.getStartToCloseTimeoutMinutes()))
            .setHeartbeatTimeout(Duration.ofMinutes(config.getHeartbeatTimeoutMinutes()))
            .setRetryOptions(RetryOptions.newBuilder()
                .setMaximumAttempts(strategy.getConfig().getMaxRetryAttempts())
                .setInitialInterval(Duration.ofSeconds(config.getInitialRetryIntervalSeconds()))
                .setMaximumInterval(Duration.ofMinutes(config.getMaxRetryIntervalMinutes()))
                .build())
            .build();
            
//        this.refreshActivity = Workflow.newActivityStub(RefreshActivity.class, activityOptions);
    }
    
    /**
     * Template method that works for ALL platforms and scraper types.
     * This method defines the common algorithm while delegating platform-specific
     * operations to the strategy implementation.
     */
    public final Map<String, Object> run(int batchIndex) {
        Map<String, Object> results = new HashMap<>();
        
        logger.info("Starting {} {} Scraper Workflow for batch {}", 
                   strategy.getPlatformName(), strategy.getScrapingTypeName(), batchIndex);
        
        // Step 1: Fetch data sources (platform-specific via strategy)
        ScrapingDataSources<T> dataSources = strategy.fetchDataSources();
        
        logger.info("Fetched {} dark stores and {} {} items for {}", 
                   dataSources.getDarkstores().size(), 
                   dataSources.getDataItems().size(),
                   strategy.getDataTypeName(),
                   strategy.getPlatformName());
        
        results.put("DarkstoresCount", dataSources.getDarkstores().size());
        results.put(strategy.getDataTypeName() + "Count", dataSources.getDataItems().size());
        
        // Step 2: Create all combinations (common algorithm)
        List<Pair<Darkstore, T>> allCombinations = createCombinations(
            dataSources.getDarkstores(), 
            dataSources.getDataItems()
        );
        
        logger.info("Created {} total store-{} combinations for {}", 
                   allCombinations.size(), strategy.getDataTypeName(), strategy.getPlatformName());
        
        // Step 3: Process current batch with common algorithm
        return processBatch(batchIndex, allCombinations, results);
    }

    public final Map<String, Object> runChunk(List<Pair<Darkstore, T>> chunkPairs) {
        Map<String, Object> results = new HashMap<>();
        List<Promise<Map<String, Object>>> scrapingPromises = new ArrayList<>();

        strategy.executeChildWorkflow(chunkPairs);

        results.put("status", "completed");
        results.put("pairCount", chunkPairs.size());

        return results;
    }

    /**
     * Common batch processing logic - eliminates duplication across all platforms
     */
    private Map<String, Object> processBatch(int batchIndex, List<Pair<Darkstore, T>> allCombinations, 
                                           Map<String, Object> results) {
        int totalCombinations = allCombinations.size();
        
        // Get platform-specific batch configuration
        String platformKey = strategy.getPlatformName().toLowerCase() + "-" + 
                           strategy.getScrapingTypeName().toLowerCase();
        int batchSize = strategy.getConfig().getBatchSize();
        
        // Calculate batch boundaries
        int currentBatchStart = batchIndex * batchSize;
        int currentBatchEnd = Math.min(currentBatchStart + batchSize, totalCombinations);
        
        if (currentBatchStart >= totalCombinations) {
            logger.info("All batches processed for {} {}", 
                       strategy.getPlatformName(), strategy.getScrapingTypeName());
            return results;
        }
        
        // Calculate child workflows needed for current batch
        int combinationsInCurrentBatch = currentBatchEnd - currentBatchStart;
        int activitiesPerChild = strategy.getConfig().getActivitiesPerChild();
        int childWorkflowsInBatch = (int) Math.ceil(
            (double) combinationsInCurrentBatch / activitiesPerChild);
        
        logger.info("Processing {} {} batch {}: combinations {} to {} ({} combinations) using {} child workflows",
                   strategy.getPlatformName(), strategy.getScrapingTypeName(),
                   batchIndex, currentBatchStart, currentBatchEnd, 
                   combinationsInCurrentBatch, childWorkflowsInBatch);
        
        // Launch child workflows for current batch
        launchChildWorkflows(allCombinations, currentBatchStart, currentBatchEnd, platformKey);
        
        // Handle continuation or completion
        if (currentBatchEnd < totalCombinations) {
            logger.info("Batch {} complete for {} {}. Continuing with next batch: {}", 
                       batchIndex, strategy.getPlatformName(), strategy.getScrapingTypeName(), batchIndex + 1);
            Workflow.continueAsNew(batchIndex + 1);
        } else {
            // All batches complete - trigger refresh workflow
            triggerRefreshWorkflow();
            results.put("refresh_workflow", "started");
        }
        
        return results;
    }


    private BlinkitCategoryChunkWorkflow<T> createChildWorkflow(String workflowId) {
        ChildWorkflowOptions childOptions = ChildWorkflowOptions.newBuilder()
                .setWorkflowId(workflowId)
                .setTaskQueue(strategy.getTaskQueue())
                .build();

        return Workflow.newChildWorkflowStub(BlinkitCategoryChunkWorkflow.class, childOptions);
    }
    
    /**
     * Common child workflow launching logic with error handling and monitoring
     */
    private void launchChildWorkflows(List<Pair<Darkstore, T>> allCombinations, 
                                    int currentBatchStart, int currentBatchEnd, String platformKey) {
        List<Promise<Map<String, Object>>> childWorkflowPromises = new ArrayList<>();
        int activitiesPerChild = strategy.getConfig().getActivitiesPerChild();
        
        // Launch child workflows in parallel
        int chunkIndex = 0;
        for (int i = currentBatchStart; i < currentBatchEnd; i += activitiesPerChild) {
            int chunkStart = i;
            int chunkEnd = Math.min(i + activitiesPerChild, currentBatchEnd);
            List<Pair<Darkstore, T>> chunkPairs = allCombinations.subList(chunkStart, chunkEnd);
            
            String workflowId = strategy.createChildWorkflowId(
                chunkIndex, 
                Workflow.getInfo().getWorkflowId()
            );
            
            logger.debug("Launching child workflow {} for chunk {} with {} combinations",
                        workflowId, chunkIndex, chunkPairs.size());
            
            Promise<Map<String, Object>> childPromise = Async.function(() -> {
                try {
                    // Create child workflow using strategy
                    BlinkitCategoryChunkWorkflow<T> childWorkflow = this.createChildWorkflow(workflowId);
                    return childWorkflow.runChunkWorkflow(chunkPairs);
                } catch (Exception err) {
                    logger.error("Error in {} {} child workflow {}: {}", 
                               strategy.getPlatformName(), strategy.getScrapingTypeName(),
                               workflowId, err.getMessage(), err);
                    return createErrorResult(workflowId, err);
                }
            });
            
            childWorkflowPromises.add(childPromise);
            chunkIndex++;
        }
        
        // Wait for all child workflows to complete
        logger.debug("Waiting for {} child workflows to complete", childWorkflowPromises.size());
        Promise.allOf(childWorkflowPromises).get();
        logger.info("All {} child workflows completed for {} {}", 
                   childWorkflowPromises.size(), strategy.getPlatformName(), strategy.getScrapingTypeName());
    }
    
    /**
     * Common combination creation logic - works for any data type
     */
    private List<Pair<Darkstore, T>> createCombinations(List<Darkstore> Darkstores, List<T> dataItems) {
        List<Pair<Darkstore, T>> combinations = new ArrayList<>();
        for (Darkstore store : Darkstores) {
            for (T dataItem : dataItems) {
                combinations.add(new Pair<>(store, dataItem));
            }
        }
        return combinations;
    }

    private CategoryRefreshWorkflow createRefreshChildWorkflow(String workflowId){
        ChildWorkflowOptions childOptions = ChildWorkflowOptions.newBuilder()
                .setWorkflowId(workflowId)
                .setTaskQueue(strategy.getTaskQueue())
                .build();

        return Workflow.newChildWorkflowStub(CategoryRefreshWorkflow.class, childOptions);
    }


    /**
     * Common refresh workflow triggering logic
     */
    private void triggerRefreshWorkflow() {
        logger.info("Starting {} {} refresh workflow",
                   strategy.getPlatformName(), strategy.getScrapingTypeName());

        String refreshWorkflowId = strategy.createRefreshWorkflowId(
            Workflow.getInfo().getWorkflowId()
        );

        try {
            // Create refresh child workflow using strategy
            CategoryRefreshWorkflow refreshWorkflow = this.createRefreshChildWorkflow(refreshWorkflowId);

            // Fetch brand IDs for refresh
            List<Long> brandIds = refreshActivity.fetchBrandIds();
            logger.info("Fetched {} brand IDs for {} {} refresh",
                       brandIds.size(), strategy.getPlatformName(), strategy.getScrapingTypeName());

            // Execute refresh workflow using strategy
            refreshWorkflow.run(new RefreshWorkflowInput(strategy.getPlatformName(),brandIds));

            logger.info("Successfully triggered {} {} refresh workflow",
                       strategy.getPlatformName(), strategy.getScrapingTypeName());
        } catch (Exception e) {
            logger.error("Error in {} {} refresh workflow: {}",
                        strategy.getPlatformName(), strategy.getScrapingTypeName(), e.getMessage(), e);
        }
    }
    
    /**
     * Creates a standardized error result for failed child workflows
     */
    private Map<String, Object> createErrorResult(String workflowId, Exception error) {
        Map<String, Object> errorResult = new HashMap<>();
        errorResult.put("status", "error");
        errorResult.put("workflowId", workflowId);
        errorResult.put("error", error.getMessage());
        errorResult.put("platform", strategy.getPlatformName());
        errorResult.put("scrapingType", strategy.getScrapingTypeName());
        return errorResult;
    }
}
