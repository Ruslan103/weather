package com.weather.weather_project.service.interfaces;

import com.weather.weather_project.model.WeatherResponse;

public interface WeatherProvider {
    WeatherResponse getWeather(String city);

    void destroy();
}
