package tech.dcluttr.main.workflow.config;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuration class for all scraper workflows.
 * Centralizes timing, retry, and batch configurations for all platforms and scraper types.
 * 
 * Supports different configurations per platform-type combination.
 */
@Component
@Configuration
public class ScraperConfiguration {
    
    // ==================== Timeout Configuration ====================
    private int startToCloseTimeoutMinutes = 10;
    private int heartbeatTimeoutMinutes = 3;
    
    // ==================== Retry Configuration ====================
    private int maxRetryAttempts = 3;
    private int initialRetryIntervalSeconds = 5;
    private int maxRetryIntervalMinutes = 1;
    
    /**
     * Create ActivityOptions with current configuration
     */
    public ActivityOptions getActivityOptions() {
        return ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofMinutes(startToCloseTimeoutMinutes))
            .setHeartbeatTimeout(Duration.ofMinutes(heartbeatTimeoutMinutes))
            .setRetryOptions(getRetryOptions())
            .build();
    }

    public ActivityOptions getChunkworkflowActivityOptions() {
        return ActivityOptions.newBuilder()
                .setStartToCloseTimeout(Duration.ofMinutes(startToCloseTimeoutMinutes))
                .setHeartbeatTimeout(Duration.ofMinutes(heartbeatTimeoutMinutes))
                .setRetryOptions(getRetryOptions())
                .build();
    }
    
    /**
     * Create RetryOptions with current configuration
     */
    public RetryOptions getRetryOptions() {
        return RetryOptions.newBuilder()
            .setMaximumAttempts(maxRetryAttempts)
            .setInitialInterval(Duration.ofSeconds(initialRetryIntervalSeconds))
            .setMaximumInterval(Duration.ofMinutes(maxRetryIntervalMinutes))
            .build();
    }
    
    // ==================== Getters and Setters ====================
    
    public int getStartToCloseTimeoutMinutes() {
        return startToCloseTimeoutMinutes;
    }
    
    public void setStartToCloseTimeoutMinutes(int startToCloseTimeoutMinutes) {
        this.startToCloseTimeoutMinutes = startToCloseTimeoutMinutes;
    }
    
    public int getHeartbeatTimeoutMinutes() {
        return heartbeatTimeoutMinutes;
    }
    
    public void setHeartbeatTimeoutMinutes(int heartbeatTimeoutMinutes) {
        this.heartbeatTimeoutMinutes = heartbeatTimeoutMinutes;
    }
    
    public int getMaxRetryAttempts() {
        return maxRetryAttempts;
    }
    
    public void setMaxRetryAttempts(int maxRetryAttempts) {
        this.maxRetryAttempts = maxRetryAttempts;
    }
    
    public int getInitialRetryIntervalSeconds() {
        return initialRetryIntervalSeconds;
    }
    
    public void setInitialRetryIntervalSeconds(int initialRetryIntervalSeconds) {
        this.initialRetryIntervalSeconds = initialRetryIntervalSeconds;
    }
    
    public int getMaxRetryIntervalMinutes() {
        return maxRetryIntervalMinutes;
    }
    
    public void setMaxRetryIntervalMinutes(int maxRetryIntervalMinutes) {
        this.maxRetryIntervalMinutes = maxRetryIntervalMinutes;
    }

}
