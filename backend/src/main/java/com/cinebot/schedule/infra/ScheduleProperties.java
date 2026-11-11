package com.cinebot.schedule.infra;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Schedule defaults from BR-25 and BR-26. Override with {@code cinebot.schedule.*} without a code change.
 */
@ConfigurationProperties(prefix = "cinebot.schedule")
public class ScheduleProperties {

    public static final int DEFAULT_WINDOW_DAYS = 7;
    public static final int DEFAULT_OCCUPANCY_MIN_PERCENT = 15;
    public static final int DEFAULT_OCCUPANCY_MAX_PERCENT = 35;
    public static final String DEFAULT_CRON = "0 5 0 * * *";

    private int windowDays = DEFAULT_WINDOW_DAYS;
    private int occupancyMinPercent = DEFAULT_OCCUPANCY_MIN_PERCENT;
    private int occupancyMaxPercent = DEFAULT_OCCUPANCY_MAX_PERCENT;

    public int getWindowDays() {
        return windowDays;
    }

    public void setWindowDays(int windowDays) {
        this.windowDays = windowDays;
    }

    public int getOccupancyMinPercent() {
        return occupancyMinPercent;
    }

    public void setOccupancyMinPercent(int occupancyMinPercent) {
        this.occupancyMinPercent = occupancyMinPercent;
    }

    public int getOccupancyMaxPercent() {
        return occupancyMaxPercent;
    }

    public void setOccupancyMaxPercent(int occupancyMaxPercent) {
        this.occupancyMaxPercent = occupancyMaxPercent;
    }
}
