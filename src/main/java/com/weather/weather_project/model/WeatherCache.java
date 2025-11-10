package com.weather.weather_project.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class WeatherCache extends LinkedHashMap<String, WeatherResponse> {

    private final int maxSize;
    private final long ttlMs;

    private WeatherCache(int maxSize, long ttlMs) {
        super(16, 0.75f, true);
        this.maxSize = maxSize;
        this.ttlMs = ttlMs;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<String, WeatherResponse> eldest) {
        return size() > maxSize;
    }

    public boolean isStale(WeatherResponse entry) {
        if (entry == null) return true;
        return (System.currentTimeMillis() - entry.fetchedAt()) > ttlMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int maxSize;
        private long ttlMinutes;

        public Builder maxSize(int maxSize) {
            if (maxSize <= 0) throw new IllegalArgumentException("Max size must be positive");
            this.maxSize = maxSize;
            return this;
        }

        public Builder ttlMinutes(long ttlMinutes) {
            if (ttlMinutes <= 0) throw new IllegalArgumentException("TTL must be positive");
            this.ttlMinutes = ttlMinutes;
            return this;
        }

        public WeatherCache build() {
            return new WeatherCache(maxSize, ttlMinutes * 60 * 1000);
        }
    }
}
