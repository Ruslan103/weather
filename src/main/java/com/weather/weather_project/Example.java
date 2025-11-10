package com.weather.weather_project;

import com.weather.weather_project.enums.Mode;
import com.weather.weather_project.model.WeatherResponse;
import com.weather.weather_project.service.interfaces.WeatherProvider;

/**
 * Пример использования Weather SDK.
 * Замените "YOUR_API_KEY_HERE" на ваш реальный API-ключ с https://home.openweathermap.org/api_keys
 */
public class Example {
    private static final String API_KEY = "API_KEY";

    public static void main(String[] args) {
        try {
            System.out.println("=== Пример 1: ON_DEMAND режим ===");
            WeatherProvider onDemandProvider = WeatherSDK.createOrGet(API_KEY, Mode.ON_DEMAND);
            WeatherResponse moscowWeather = onDemandProvider.getWeather("Moscow");
            System.out.println("Город: " + moscowWeather.name());
            System.out.println("Температура: " + (moscowWeather.temperature().temp()));
            System.out.println("Погода: " + moscowWeather.weather().description());

            // Повторный запрос — должен быть из кэша
            WeatherResponse moscowAgain = onDemandProvider.getWeather("Moscow");
            System.out.println("Повторный запрос из кэша: " + (moscowWeather == moscowAgain ? "да" : "нет"));

            System.out.println("\n=== Пример 2: POLLING режим ===");
            WeatherProvider pollingProvider = WeatherSDK.createOrGet(API_KEY, Mode.POLLING);
            WeatherResponse londonWeather = pollingProvider.getWeather("London");
            System.out.println("Лондон: " + londonWeather.weather().main());
            try {
                Thread.sleep(3000); // 3 секунды
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Пример был прерван");
            }
            // Удаляем провайдеры
            onDemandProvider.destroy();
            pollingProvider.destroy();

            System.out.println("\n✅ Пример завершён успешно!");

        } catch (Exception e) {
            System.err.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

