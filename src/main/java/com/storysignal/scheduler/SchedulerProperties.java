package com.storysignal.scheduler;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "scheduler.refresh")
public record SchedulerProperties(boolean enabled, long intervalMinutes) {
}
