# Weather SDK for OpenWeather API

A Java SDK for easy access to current weather data with built-in caching and two operational modes.

## ✅ Features

- Supports **ON_DEMAND** and **POLLING** modes
- Built-in cache (max 10 cities, data valid for 10 minutes)
- Ensures only one instance per `API key + mode` combination
- Error handling via `WeatherException`
- Returns data in a clean, JSON-like structure

## 🚀 How to Use the SDK

1. Get your [OpenWeather API key](https://home.openweathermap.org/)


1. Create a provider (unique per API key + mode combination)
   WeatherProvider provider = WeatherSDK.createOrGet("your_api_key", Mode.POLLING);

2. Fetch weather for a city
   WeatherResponse weather = provider.getWeather("Moscow");
   System.out.println("Temperature: " + weather.getTemperature().getTemp());

3. Clean up resources (required in POLLING mode!)
   provider.destroy();

### 💡 Supported modes:

Mode.ON_DEMAND — makes an API call on every request
Mode.POLLING — runs background updates for zero-latency responses

## 🕒 Polling Mode Details

- When `Mode.POLLING` is used, the SDK starts a background thread.
- It **automatically refreshes** weather data for all cached cities **every 9 minutes** (to stay under 10-minute
  validity).
- Only **cached cities** are refreshed — new cities are fetched on first request, then added to polling.
- **You must call `destroy()`** to stop the background thread and avoid memory leaks.

## ⚖️ Guarantees & Limits

- **One instance per `(apiKey, mode)` pair** — calling `createOrGet` with same params returns the same instance.
- **Max 10 cities in cache** — oldest entry is evicted when limit is exceeded.
- **Cache TTL = 10 minutes** — after that, a fresh API call is made.
- **Polling uses 1 API call per city every 9 minutes** — be mindful
  of [OpenWeather free tier limits](https://openweathermap.org/api) (1,000 calls/day).