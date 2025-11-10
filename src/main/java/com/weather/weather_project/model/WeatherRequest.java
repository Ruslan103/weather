package com.weather.weather_project.model;

public record WeatherRequest(String apiKey, String city) {
    public WeatherRequest {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalArgumentException("API key must not be null or empty");
        }
        if (city == null || city.trim().isEmpty()) {
            throw new IllegalArgumentException("City must not be null or empty");
        }
    }
}
