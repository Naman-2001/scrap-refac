package tech.dcluttr.main.workflow.impl;

import io.temporal.workflow.Async;
import io.temporal.workflow.Promise;
import io.temporal.workflow.Workflow;
import tech.dcluttr.cubejsservice.services.utils.constants.RefreshAtTypes;
import tech.dcluttr.main.model.RefreshWorkflowInput;
import tech.dcluttr.main.workflow.config.ScraperConfiguration;
import tech.dcluttr.main.workflow.spec.CategoryRefreshWorkflow;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class CategoryRefreshWorkflowImpl implements CategoryRefreshWorkflow {
    private final RefreshActivity refreshActivity;


    public void RefreshWorkflow(ScraperConfiguration config){
        this.refreshActivity = Workflow.newActivityStub(RefreshActivity.class, config.getActivityOptions());
    }

    @Override
    public void run(RefreshWorkflowInput input) {

        String source = input.getSource();
        List<Long> brandIds = input.getBrandIds();
        int BATCH_SIZE = 3;
        int SLEEP_BETWEEN_BATCHES_SEC = 30; // 30 sec

        // Sleep after scraping ends
        Workflow.sleep(Duration.ofMinutes(1));

        refreshActivity.triggerLocalityViews(source);
        Workflow.sleep(Duration.ofMinutes(3)); // 5 min wait
        String anyException = refreshActivity.waitForLocalityViewsRefresh(source);
        if (anyException != null) {
            logger.warn(
                    "Stopping Category Scraper Refresh Workflow due to exception in view refresh: {}",
                    anyException);
            return;
        }

        refreshActivity.optimizeLocalityViews(source);
        Workflow.sleep(Duration.ofSeconds(10));

        refreshActivity.triggerLocalityTable(source);
        Workflow.sleep(Duration.ofMinutes(2));
        anyException = refreshActivity.waitForLocalityTableRefresh(source);
        if (anyException != null) {
            logger.warn(
                    "Stopping Category Scraper Refresh Workflow due to exception in view refresh: {}",
                    anyException);
            return;
        }

        refreshActivity.optimizeLocalityTable(source);
        Workflow.sleep(Duration.ofSeconds(10));

        // Batch processing
        for (int i = 0; i < brandIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, brandIds.size());
            List<Long> batch = brandIds.subList(i, end);

            // Process each batch in parallel
            List<Promise<Void>> promises = new ArrayList<>();
            for (Long brandId : batch) {
                promises.add(
                        Async.procedure(
                                () -> {
                                    try {
                                        Workflow.sleep(Duration.ofSeconds(15));

                                        refreshActivity.triggerBrandSilverLocalityView(source, brandId);
                                        refreshActivity.waitForBrandSilverLocalityViewRefresh(source, brandId);
                                        refreshActivity.optimizeBrandSilverLocalityTables(source, brandId);

                                        Workflow.sleep(Duration.ofSeconds(15));

                                        refreshActivity.triggerBrandSilverCityMetricsView(source, brandId);
                                        refreshActivity.waitForBrandSilverCityMetricsViewRefresh(source, brandId);
                                        refreshActivity.optimizeBrandSilverCityMetricsTables(source, brandId);

                                        refreshActivity.optimizeBrandSilverLastSeenTables(source, brandId);
                                        Workflow.sleep(Duration.ofSeconds(15));

                                        refreshActivity.triggerBrandDerivedViews(source, brandId);
                                        Workflow.sleep(Duration.ofSeconds(25));
                                        refreshActivity.optimizeBrandDerivedTables(source, brandId);
                                    } catch (Exception err) {
//                                        logger.error("Error in brand refresh flow", err);
                                    }
                                }));
            }
            // Wait for all in this batch to finish
            Promise.allOf(promises).get();
            // Sleep between batches
            Workflow.sleep(Duration.ofSeconds(SLEEP_BETWEEN_BATCHES_SEC));
        }

        refreshActivity.refreshCubejsPreAggregations(source, brandIds, RefreshAtTypes.CATEGORY);
    }

}
