package com.weather.weather_project.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.weather_project.model.WeatherCache;
import com.weather.weather_project.model.WeatherRequest;
import com.weather.weather_project.model.WeatherResponse;
import com.weather.weather_project.service.interfaces.WeatherApi;
import com.weather.weather_project.service.interfaces.WeatherProvider;
import com.weather.weather_project.service.interfaces.WeatherProviderRemovable;

import static com.weather.weather_project.enums.Mode.ON_DEMAND;

public class OnDemandWeatherProvider implements WeatherProvider {

    private final String apiKey;
    private final WeatherApi apiClient;
    private final WeatherProviderRemovable weatherSDKRemovable;
    private final WeatherCache cache;

    private OnDemandWeatherProvider(Builder builder) {
        this.apiKey = builder.apiKey;
        this.apiClient = builder.apiClient;
        this.weatherSDKRemovable = builder.weatherProviderRemovable;
        this.cache = builder.cache;
    }

    @Override
    public WeatherResponse getWeather(String city) {
        synchronized (cache) {
            WeatherResponse cached = cache.get(city);
            if (cached != null && !cache.isStale(cached)) {
                return cached;
            }
        }

        WeatherRequest weatherRequest = new WeatherRequest(apiKey, city);
        JsonNode rawResponse = apiClient.getCurrentWeather(weatherRequest);
        WeatherResponse parsed = WeatherResponseParser.parse(rawResponse);

        synchronized (cache) {
            cache.put(city, parsed);
        }
        return parsed;
    }

    @Override
    public void destroy() {
        String key = WeatherProviderKey.of(apiKey, ON_DEMAND).asString();
        weatherSDKRemovable.remove(key);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String apiKey;
        private WeatherApi apiClient;
        private WeatherProviderRemovable weatherProviderRemovable;
        private WeatherCache cache;

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder apiClient(WeatherApi apiClient) {
            this.apiClient = apiClient;
            return this;
        }

        public Builder weatherSDKRemovable(WeatherProviderRemovable weatherSDKRemovable) {
            this.weatherProviderRemovable = weatherSDKRemovable;
            return this;
        }

        public Builder cache(WeatherCache cache) {
            this.cache = cache;
            return this;
        }

        public WeatherProvider build() {
            if (apiKey == null) throw new IllegalStateException("apiKey is required");
            if (apiClient == null) throw new IllegalStateException("WeatherApi is required");
            if (weatherProviderRemovable == null)
                throw new IllegalStateException("WeatherProviderRemovable is required");
            if (cache == null) throw new IllegalStateException("WeatherCache is required");
            return new OnDemandWeatherProvider(this);
        }
    }
}
