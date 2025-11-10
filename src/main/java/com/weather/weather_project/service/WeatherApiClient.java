package com.weather.weather_project.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.weather.weather_project.exception.WeatherException;
import com.weather.weather_project.model.WeatherRequest;
import com.weather.weather_project.service.interfaces.WeatherApi;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class WeatherApiClient implements WeatherApi {
    private static final Logger LOGGER = Logger.getLogger(WeatherApiClient.class.getName());

    private static final String CURRENT_WEATHER_URL = "https://api.openweathermap.org/data/2.5/weather";
    private static final int TIMEOUT_SECONDS = 10;

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public WeatherApiClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public JsonNode getCurrentWeather(WeatherRequest weatherRequest) {
        String city = weatherRequest.city();
        String apiKey = weatherRequest.apiKey();
        LOGGER.info("Fetching weather for city: " + city + " with API key: " + apiKey);
        if (city == null || city.trim().isEmpty()) {
            throw new IllegalArgumentException("City name must not be null or empty");
        }
        city = city.trim();

        String url = CURRENT_WEATHER_URL + "?q=" + city + "&appid=" + apiKey;

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";

            if (!response.isSuccessful()) {
                String errorMsg = "HTTP " + response.code();
                try {
                    JsonNode errorJson = objectMapper.readTree(responseBody);
                    if (errorJson.has("message")) {
                        errorMsg += ": " + errorJson.get("message").asText();
                    }
                } catch (Exception ignored) {
                }
                throw new WeatherException("Failed to fetch weather: " + errorMsg);
            }

            return objectMapper.readTree(responseBody);

        } catch (IOException e) {
            throw new WeatherException("Network error while calling OpenWeather API", e);
        } catch (Exception e) {
            throw new WeatherException("Unexpected error during API call", e);
        }
    }
}
