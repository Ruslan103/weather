package com.weather.weather_project.service;

import com.weather.weather_project.service.interfaces.WeatherProvider;
import com.weather.weather_project.service.interfaces.WeatherProviderRemovable;
import com.weather.weather_project.service.interfaces.WeatherProviderStorage;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;


public class WeatherProviderCache implements WeatherProviderStorage, WeatherProviderRemovable {

    private static final Map<String, WeatherProvider> INSTANCE_REGISTRY = new ConcurrentHashMap<>();

    private WeatherProviderCache() {
    }

    public static WeatherProviderCache getInstance() {
        return Holder.INSTANCE;
    }

    private static class Holder {
        static final WeatherProviderCache INSTANCE = new WeatherProviderCache();
    }

    @Override
    public WeatherProvider computeIfAbsent(String apiKey, Function<String, WeatherProvider> mappingFunction) {
        return INSTANCE_REGISTRY.computeIfAbsent(apiKey, mappingFunction);
    }

    @Override
    public void remove(String apiKey) {
        INSTANCE_REGISTRY.remove(apiKey);
    }
}
