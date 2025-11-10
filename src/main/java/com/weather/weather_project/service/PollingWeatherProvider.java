package com.weather.weather_project.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.weather_project.model.WeatherCache;
import com.weather.weather_project.model.WeatherRequest;
import com.weather.weather_project.model.WeatherResponse;
import com.weather.weather_project.service.interfaces.WeatherApi;
import com.weather.weather_project.service.interfaces.WeatherProvider;
import com.weather.weather_project.service.interfaces.WeatherProviderRemovable;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static com.weather.weather_project.enums.Mode.POLLING;

public class PollingWeatherProvider implements WeatherProvider {
    private static final Logger LOGGER = Logger.getLogger(PollingWeatherProvider.class.getName());
    private final WeatherApi apiClient;
    private final WeatherCache cache;
    private final WeatherProviderRemovable weatherSDKRemovable;
    private final String apiKey;
    private final long initialDelayMinutes;
    private final long intervalMinutes;
    private final int apiKeyThreadNameLength;
    private volatile boolean isDestroy = false;
    private ScheduledExecutorService pollingExecutor;

    private PollingWeatherProvider(Builder builder) {
        this.apiClient = builder.apiClient;
        this.cache = builder.cache;
        this.weatherSDKRemovable = builder.weatherProviderRemovable;
        this.initialDelayMinutes = builder.initialDelayMinutes;
        this.intervalMinutes = builder.intervalMinutes;
        this.apiKeyThreadNameLength = builder.apiKeyThreadNameLength;
        this.apiKey = builder.apiKey;
        startPolling();
    }

    @Override
    public WeatherResponse getWeather(String city) {
        if (city == null || city.trim().isEmpty()) {
            throw new IllegalArgumentException("City must not be null or empty");
        }
        synchronized (cache) {
            WeatherResponse cached = cache.get(city);
            if (cached != null) {
                return cached;
            }

            WeatherResponse fresh = fetchWeatherFromApi(city);
            cache.put(city, fresh);
            return fresh;
        }
    }

    @Override
    public void destroy() {
        isDestroy = true;
        String key = WeatherProviderKey.of(apiKey, POLLING).asString();
        weatherSDKRemovable.remove(key);
        stopPolling();
    }

    private void refreshAllCachedCities() {
        if (isDestroy) {
            return;
        }
        String[] citiesToRefresh;
        synchronized (cache) {
            citiesToRefresh = cache.keySet().toArray(new String[0]);
        }
        for (String city : citiesToRefresh) {
            try {
                WeatherResponse fresh = fetchWeatherFromApi(city);
                synchronized (cache) {
                    cache.put(city, fresh);
                }
            } catch (Exception e) {
                LOGGER.severe(e.getMessage());
            }
        }
    }

    private WeatherResponse fetchWeatherFromApi(String city) {
        WeatherRequest weatherRequest = new WeatherRequest(apiKey, city);
        JsonNode rawResponse = apiClient.getCurrentWeather(weatherRequest);
        return WeatherResponseParser.parse(rawResponse);
    }

    private void startPolling() {
        String threadName = "WeatherSDK-Polling-" +
                apiKey.substring(0,
                        Math.min(apiKeyThreadNameLength, apiKey.length())
                );
        pollingExecutor = Executors.newSingleThreadScheduledExecutor(
                r -> new Thread(r, threadName)
        );
        pollingExecutor.scheduleAtFixedRate(
                this::refreshAllCachedCities,
                initialDelayMinutes,
                intervalMinutes,
                TimeUnit.MINUTES
        );
    }

    private void stopPolling() {
        if (pollingExecutor != null) {
            pollingExecutor.shutdownNow();
            try {
                if (!pollingExecutor.awaitTermination(2, TimeUnit.SECONDS)) {
                    LOGGER.severe("Warning: Polling thread did not terminate cleanly.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private WeatherApi apiClient;
        private WeatherCache cache;
        private WeatherProviderRemovable weatherProviderRemovable;
        private String apiKey;
        private long initialDelayMinutes;
        private long intervalMinutes;
        private int apiKeyThreadNameLength;

        public Builder apiClient(WeatherApi apiClient) {
            this.apiClient = apiClient;
            return this;
        }

        public Builder cache(WeatherCache cache) {
            this.cache = cache;
            return this;
        }

        public Builder weatherProviderRemovable(WeatherProviderRemovable weatherProviderRemovable) {
            this.weatherProviderRemovable = weatherProviderRemovable;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder initialDelayMinutes(long initialDelayMinutes) {
            this.initialDelayMinutes = initialDelayMinutes;
            return this;
        }

        public Builder intervalMinutes(long intervalMinutes) {
            this.intervalMinutes = intervalMinutes;
            return this;
        }

        public Builder apiKeyThreadNameLength(int apiKeyThreadNameLength) {
            this.apiKeyThreadNameLength = apiKeyThreadNameLength;
            return this;
        }

        public WeatherProvider build() {
            if (apiKey == null) throw new IllegalStateException("apiKey is required");
            if (apiClient == null) throw new IllegalStateException("WeatherApi is required");
            if (weatherProviderRemovable == null)
                throw new IllegalStateException("WeatherProviderRemovable is required");
            if (cache == null) throw new IllegalStateException("WeatherCache is required");
            if (intervalMinutes <= 0) throw new IllegalArgumentException("Interval must be positive");
            if (initialDelayMinutes < 0)
                throw new IllegalArgumentException("Initial delay cannot be negative");
            if (apiKeyThreadNameLength <= 0)
                throw new IllegalArgumentException("API key thread name length must be positive");
            return new PollingWeatherProvider(this);
        }
    }
}
