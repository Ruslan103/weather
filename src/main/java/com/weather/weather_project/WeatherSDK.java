package com.weather.weather_project;

import com.weather.weather_project.enums.Mode;
import com.weather.weather_project.model.WeatherCache;
import com.weather.weather_project.service.*;
import com.weather.weather_project.service.interfaces.WeatherApi;
import com.weather.weather_project.service.interfaces.WeatherProvider;

public class WeatherSDK {
    private static final int MAX_SIZE = 10;
    private static final long TTL_MINUTES = 10;
    private static final long POLLING_INITIAL_DELAY_MINUTES = 0;
    private static final long POLLING_INTERVAL_MINUTES = 9;
    private static final int API_KEY_THREAD_NAME_LENGTH = 8;

    public static WeatherProvider createOrGet(String apiKey, Mode mode) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API key must not be null or empty");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Mode must not be null");
        }
        WeatherProviderCache weatherProviderCache = WeatherProviderCache.getInstance();
        String compositeKey = WeatherProviderKey.of(apiKey, mode).asString();
        return weatherProviderCache.computeIfAbsent(compositeKey, key -> {
            WeatherCache weatherCache = WeatherCache.builder()
                    .maxSize(MAX_SIZE)
                    .ttlMinutes(TTL_MINUTES)
                    .build();
            WeatherApi apiClient = new WeatherApiClient();

            return switch (mode) {
                case ON_DEMAND -> OnDemandWeatherProvider.builder()
                        .weatherSDKRemovable(weatherProviderCache)
                        .apiClient(apiClient)
                        .cache(weatherCache)
                        .apiKey(apiKey)
                        .build();
                case POLLING -> PollingWeatherProvider.builder()
                        .weatherProviderRemovable(weatherProviderCache)
                        .cache(weatherCache)
                        .apiClient(apiClient)
                        .intervalMinutes(POLLING_INTERVAL_MINUTES)
                        .apiKeyThreadNameLength(API_KEY_THREAD_NAME_LENGTH)
                        .initialDelayMinutes(POLLING_INITIAL_DELAY_MINUTES)
                        .apiKey(apiKey)
                        .build();
            };
        });
    }
}
