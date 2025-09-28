package tech.dcluttr.main.strategy;

import tech.dcluttr.main.model.Darkstore;
import tech.dcluttr.main.model.Pair;
import tech.dcluttr.main.strategy.config.BlinkitCategoryScraperConfig;
import tech.dcluttr.main.workflow.model.ScrapingDataSources;

import java.util.List;
import java.util.Map;

/**
 * Strategy interface that encapsulates all platform-specific differences.
 * 
 * This interface allows the BaseScraperWorkflow to work with any platform
 * (Blinkit, Instamart, Zepto) and any scraping type (Category, Keyword)
 * by delegating platform-specific operations to concrete implementations.
 * 
 * Follows the Strategy Pattern to achieve Open/Closed Principle compliance.
 */
public interface PlatformScrapingStrategy<T> {
    
    // ==================== Data Fetching Operations ====================
    
    /**
     * Fetches the data sources needed for scraping.
     * Platform-specific because each platform has different activity interfaces.
     * 
     * @return ScrapingDataSources containing dark stores and data items (categories/keywords)
     */
    ScrapingDataSources<T> fetchDataSources();
    
    // ==================== Child Workflow Management ====================

    /**
     * Executes the child workflow with the given chunk pairs.
     * Platform-specific because different platforms have different child workflow interfaces.
     *
     * @param chunkPairs The store-data pairs to process
     * @return Result map from the child workflow execution
     */
    void executeChildWorkflow(List<Pair<Darkstore, T>> chunkPairs);
    
    /**
     * Creates a unique child workflow ID for this platform and scraping type.
     * 
     * @param chunkIndex Index of the chunk being processed
     * @param parentWorkflowId ID of the parent workflow
     * @return Unique child workflow ID
     */
    String createChildWorkflowId(int chunkIndex, String parentWorkflowId);
    
    // ==================== Refresh Workflow Management ====================

    /**
     * Creates a unique refresh workflow ID for this platform and scraping type.
     * 
     * @param parentWorkflowId ID of the parent workflow
     * @return Unique refresh workflow ID
     */
    String createRefreshWorkflowId(String parentWorkflowId);
    
    // ==================== Platform Identification ====================
    
    /**
     * @return Platform name (e.g., "Blinkit", "Instamart", "Zepto")
     */
    String getPlatformName();
    
    /**
     * @return Data type name for logging (e.g., "categories", "keywords")
     */
    String getDataTypeName();
    
    /**
     * @return Scraping type name for logging (e.g., "Category", "Keyword")
     */
    String getScrapingTypeName();
    
    /**
     * @return Source type constant for refresh workflows (e.g., Constants.SourceTypes.BLINKIT)
     */
    String getSourceType();
    
    /**
     * @return Task queue name for this platform (e.g., "blinkit-scraper-queue")
     */
    String getTaskQueue();

    BlinkitCategoryScraperConfig getConfig();
    // ==================== Configuration ====================
    
    /**
     * @return Platform-specific configuration key for batch settings
     */
    default String getConfigKey() {
        return getPlatformName().toLowerCase() + "-" + getScrapingTypeName().toLowerCase();
    }
}
