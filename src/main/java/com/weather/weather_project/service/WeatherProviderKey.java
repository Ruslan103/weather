package com.weather.weather_project.service;

import com.weather.weather_project.enums.Mode;

import java.util.Objects;

public class WeatherProviderKey {
    private final String apiKey;
    private final Mode mode;

    private WeatherProviderKey(String apiKey, Mode mode) {
        this.apiKey = apiKey;
        this.mode = mode;
    }

    public static WeatherProviderKey of(String apiKey, Mode mode) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API key must not be null or empty");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Mode must not be null");
        }
        return new WeatherProviderKey(apiKey.trim(), mode);
    }

    public String asString() {
        return apiKey + ":" + mode.name();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WeatherProviderKey that = (WeatherProviderKey) o;
        return Objects.equals(apiKey, that.apiKey) && mode == that.mode;
    }

    @Override
    public int hashCode() {
        return Objects.hash(apiKey, mode);
    }

    @Override
    public String toString() {
        return "WeatherProviderKey{" +
                "apiKey='" + apiKey + '\'' +
                ", mode=" + mode +
                '}';
    }
}
