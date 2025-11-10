package com.weather.weather_project.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.weather.weather_project.exception.WeatherException;
import com.weather.weather_project.model.*;

public class WeatherResponseParser {
    public static WeatherResponse parse(JsonNode json) {
        if (json == null) {
            throw new WeatherException("Received null JSON response");
        }

        // === Weather ===
        Weather weather = new Weather("Unknown", "");
        JsonNode weatherArray = json.get("weather");
        if (weatherArray != null && weatherArray.isArray() && !weatherArray.isEmpty()) {
            JsonNode firstWeather = weatherArray.get(0);
            String main = firstWeather.has("main") ? firstWeather.get("main").asText() : "Unknown";
            String description = firstWeather.has("description") ? firstWeather.get("description").asText() : "";
            weather = new Weather(main, description);
        }

        // === Temperature ===
        double temp = 0.0;
        double feelsLike = 0.0;
        JsonNode mainNode = json.get("main");
        if (mainNode != null) {
            temp = mainNode.has("temp") ? mainNode.get("temp").asDouble() : 0.0;
            feelsLike = mainNode.has("feels_like") ? mainNode.get("feels_like").asDouble() : 0.0;
        }
        Temperature temperature = new Temperature(temp, feelsLike);


        // === Visibility ===
        int visibility = json.has("visibility") ? json.get("visibility").asInt() : 10000;

        // === Wind ===
        double windSpeed = 0.0;
        JsonNode windNode = json.get("wind");
        if (windNode != null && windNode.has("speed")) {
            windSpeed = windNode.get("speed").asDouble();
        }
        Wind wind = new Wind(windSpeed);

        // === Datetime ===
        long datetime = json.has("dt") ? json.get("dt").asLong() : System.currentTimeMillis() / 1000;

        // === Sys ===
        long sunrise = 0L, sunset = 0L;
        JsonNode sysNode = json.get("sys");
        if (sysNode != null) {
            sunrise = sysNode.has("sunrise") ? sysNode.get("sunrise").asLong() : 0L;
            sunset = sysNode.has("sunset") ? sysNode.get("sunset").asLong() : 0L;
        }
        Sys sys = new Sys(sunrise, sunset);

        // === Timezone & Name ===
        int timezone = json.has("timezone") ? json.get("timezone").asInt() : 0;
        String name = json.has("name") ? json.get("name").asText() : "Unknown";

        return WeatherResponse.builder()
                .weather(weather)
                .temperature(temperature)
                .visibility(visibility)
                .wind(wind)
                .datetime(datetime)
                .sys(sys)
                .timezone(timezone)
                .name(name)
                .fetchedAt(System.currentTimeMillis())
                .build();
    }
}
