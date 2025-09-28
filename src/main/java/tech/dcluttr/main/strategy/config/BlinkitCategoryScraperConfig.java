package tech.dcluttr.main.strategy.config;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@Getter
public class BlinkitCategoryScraperConfig {

    private final String scheduleId = "BlinkitCategoryScraper";
    private final String workflowId = "blinkit-category-scraper";
    private final String taskQueue = "blinkit-scraper-queue";
    private final String cronSchedule = "30 4,10,16,22 * * *";

    private final String chOutputDb = "dcluttr";
    private final String chOutputTable = "blinkit_category_scraping_stream";

    private final String darkstoresql = """ 
              SELECT distinct store_id,
                      CAST(latitude AS Float64)  as lat,
                      CAST(longitude AS Float64) as lon
              FROM dcluttr.all_blinkit_localities where store_id in ('38268','36428','33974','29859','33680') order by store_id
            """;

    private final String categorySql = "SELECT distinct l1_category_id, l2_category_id FROM dcluttr.all_blinkit_category where l1_category_id in ('163','5159','9','13','287') order by l1_category_id, l2_category_id";

    private final int maxPages = 1;
    private final int batchSize = 4000;
    private final int activitiesPerChild = 1000;

    private final int maxRetryAttempts = 3;
    private final int initialRetryIntervalSeconds = 5;
    private final int maxRetryIntervalMinutes = 1;
    private final int startToCloseTimeoutMinutes = 10;
    private final int heartbeatTimeoutMinutes = 3;

    public RetryOptions getRetryOptions() {
        return RetryOptions.newBuilder()
                .setMaximumAttempts(maxRetryAttempts)
                .setInitialInterval(Duration.ofSeconds(initialRetryIntervalSeconds))
                .setMaximumInterval(Duration.ofMinutes(maxRetryIntervalMinutes))
                .build();
    }

    public ActivityOptions getActivityOptions() {
        return ActivityOptions.newBuilder()
                .setStartToCloseTimeout(Duration.ofMinutes(startToCloseTimeoutMinutes))
                .setHeartbeatTimeout(Duration.ofMinutes(heartbeatTimeoutMinutes))
                .setRetryOptions(getRetryOptions())
                .build();
    }

}
