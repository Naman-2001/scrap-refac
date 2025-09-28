package tech.dcluttr.main.strategy.impl;

import io.temporal.workflow.Async;
import io.temporal.workflow.ChildWorkflowOptions;
import io.temporal.workflow.Promise;
import io.temporal.workflow.Workflow;
import org.springframework.stereotype.Component;
import tech.dcluttr.main.lib.Constants;
import tech.dcluttr.main.model.Category;
import tech.dcluttr.main.model.Darkstore;
import tech.dcluttr.main.model.Pair;
import tech.dcluttr.main.strategy.config.BlinkitCategoryScraperConfig;
import tech.dcluttr.main.workflow.model.ScrapingDataSources;
import tech.dcluttr.main.strategy.PlatformScrapingStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Blinkit Category Scraping Strategy Implementation.
 * 
 * Encapsulates all Blinkit-specific logic for category scraping:
 * - Data fetching using BlinkitActivity
 * - Child workflow creation (BlinkitStoreChunkWorkflow)
 * - Refresh workflow integration (CategoryScraperRefreshWorkflow)
 * 
 * This strategy eliminates the need for a separate BlinkitScraperWorkflowImpl.
 */
@Component
public class BlinkitCategoryStrategy implements PlatformScrapingStrategy<Category> {
    
    private final BlinkitActivity blinkitActivity;
    private final BlinkitCategoryScraperConfig config;
    public BlinkitCategoryStrategy(BlinkitCategoryScraperConfig config) {
        this.config = config;
        this.blinkitActivity = Workflow.newActivityStub(BlinkitActivity.class, config.getActivityOptions());
    }
    
    // ==================== Data Fetching Operations ====================
    
    @Override
    public ScrapingDataSources<Category> fetchDataSources() {
        // Fetch dark stores and categories in parallel for better performance
        Promise<List<Darkstore>> DarkstoresPromise = Async.function(blinkitActivity::fetchDarkstores);
        Promise<List<Category>> categoriesPromise = Async.function(blinkitActivity::fetchCategories);
        
        List<Darkstore> Darkstores = DarkstoresPromise.get();
        List<Category> categories = categoriesPromise.get();
        
        return new ScrapingDataSources<>(Darkstores, categories);
    }
    
    @Override
    public void executeChildWorkflow(List<Pair<Darkstore, Category>> chunkPairs) {
        List<Promise<Map<String, Object>>> scrapingPromises = new ArrayList<>();
        for (Pair<Darkstore, Category> pair : chunkPairs) {
            Promise<Map<String, Object>> promise =
                    Async.function(
                            blinkitActivity::fetchCategoryProducts,
                            pair.getValue().getL1CategoryId(),
                            pair.getValue().getL2CategoryId(),
                            pair.getKey(),
                            config.getChOutputTable());
            scrapingPromises.add(promise);
        }
        Promise.allOf(scrapingPromises).get();
    }
    
    @Override
    public String createChildWorkflowId(int chunkIndex, String parentWorkflowId) {
        return String.format("blinkit-category-chunk-%d-%s", chunkIndex, parentWorkflowId);
    }
    
    // ==================== Refresh Workflow Management ====================

    @Override
    public String createRefreshWorkflowId(String parentWorkflowId) {
        return String.format("blinkit-category-refresh-workflow-%s", parentWorkflowId);
    }
    
    // ==================== Platform Identification ====================
    
    @Override
    public String getPlatformName() {
        return "Blinkit";
    }
    
    @Override
    public String getDataTypeName() {
        return "categories";
    }
    
    @Override
    public String getScrapingTypeName() {
        return "Category";
    }
    
    @Override
    public String getSourceType() {
        return Constants.SourceTypes.BLINKIT;
    }
    
    @Override
    public String getTaskQueue() {
        return "blinkit-scraper-queue";
    }

    @Override
    public BlinkitCategoryScraperConfig getConfig() {
        return config;
    }
}
