package com.holos.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agent.clickhouse-relay")
public class ClickHouseRelayProperties {

    private boolean enabled = false;
    private String url = "http://localhost:8123";
    private String database = "holos_analytics";
    private String username = "holos";
    private String password = "holos";
    private int batchSize = 100;
    private Duration fixedDelay = Duration.ofSeconds(10);
    private Duration insertTimeout = Duration.ofSeconds(10);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public Duration getFixedDelay() {
        return fixedDelay;
    }

    public void setFixedDelay(Duration fixedDelay) {
        this.fixedDelay = fixedDelay;
    }

    public Duration getInsertTimeout() {
        return insertTimeout;
    }

    public void setInsertTimeout(Duration insertTimeout) {
        this.insertTimeout = insertTimeout;
    }
}
