package com.weather.weather_project.service.interfaces;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.weather_project.model.WeatherRequest;

public interface WeatherApi {
    JsonNode getCurrentWeather(WeatherRequest weatherRequest);
}
