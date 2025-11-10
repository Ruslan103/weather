package com.weather.weather_project.service.interfaces;

import java.util.function.Function;

public interface WeatherProviderStorage {
    WeatherProvider computeIfAbsent(String apiKey, Function<String, WeatherProvider> mappingFunction);
}
