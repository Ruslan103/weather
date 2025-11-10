package com.weather.weather_project.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.weather.weather_project.enums.Mode;
import com.weather.weather_project.model.WeatherCache;
import com.weather.weather_project.model.WeatherRequest;
import com.weather.weather_project.model.WeatherResponse;
import com.weather.weather_project.service.interfaces.WeatherApi;
import com.weather.weather_project.service.interfaces.WeatherProvider;
import com.weather.weather_project.service.interfaces.WeatherProviderRemovable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class OnDemandWeatherProviderTest {
    @Mock
    private WeatherApi mockApiClient;

    @Mock
    private WeatherProviderRemovable mockRemovable;

    private WeatherCache cache;
    private WeatherProvider provider;

    private static final String DUMMY_WEATHER_JSON = """
            {
              "name": "London",
              "dt": 1700000000,
              "timezone": 0,
              "visibility": 10000,
              "main": {
                "temp": 280.15,
                "feels_like": 277.0
              },
              "weather": [
                {
                  "main": "Clouds",
                  "description": "scattered clouds"
                }
              ],
              "wind": {
                "speed": 3.5
              },
              "sys": {
                "sunrise": 1700001000,
                "sunset": 1700040000
              }
            }
            """;

    private ObjectMapper mapper = new ObjectMapper();
    private JsonNode dummyResponse;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        cache = WeatherCache.builder()
                .maxSize(10)
                .ttlMinutes(1)
                .build();

        provider = OnDemandWeatherProvider.builder()
                .apiKey("cf9d")
                .apiClient(mockApiClient)
                .weatherSDKRemovable(mockRemovable)
                .cache(cache)
                .build();

        try {
            dummyResponse = mapper.readTree(DUMMY_WEATHER_JSON);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void shouldFetchFromApiWhenNotCached() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenReturn(dummyResponse);
        WeatherResponse result = provider.getWeather("London");
        assertEquals("London", result.name());
        verify(mockApiClient).getCurrentWeather(argThat(req -> "London".equals(req.city())));
    }

    @Test
    void shouldReturnCachedValueIfNotStale() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenReturn(dummyResponse);
        WeatherResponse first = provider.getWeather("London");
        WeatherResponse second = provider.getWeather("London");
        assertSame(first, second);
        verify(mockApiClient, times(1)).getCurrentWeather(any());
    }

    @Test
    void shouldRefetchIfCachedValueIsStale() throws InterruptedException {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenAnswer(invocation -> {
                    WeatherRequest req = invocation.getArgument(0);
                    return createJsonResponseWithName(req.city());
                });

        WeatherResponse first = provider.getWeather("Paris");
        assertEquals("Paris", first.name());
        Thread.sleep(70000); // больше TTL (100 мс)
        WeatherResponse second = provider.getWeather("Paris");
        assertEquals("Paris", second.name());
        verify(mockApiClient, times(2)).getCurrentWeather(any());
    }

    private JsonNode createJsonResponseWithName(String cityName) {
        ObjectNode mainNode = JsonNodeFactory.instance.objectNode()
                .put("temp", 280.0)
                .put("feels_like", 277.0);

        ArrayNode weatherArray = JsonNodeFactory.instance.arrayNode();
        ObjectNode weatherItem = JsonNodeFactory.instance.objectNode()
                .put("main", "Clouds")
                .put("description", "scattered clouds");
        weatherArray.add(weatherItem);

        ObjectNode windNode = JsonNodeFactory.instance.objectNode()
                .put("speed", 3.5);

        ObjectNode sysNode = JsonNodeFactory.instance.objectNode()
                .put("sunrise", 1700001000L)
                .put("sunset", 1700040000L);
        ObjectNode node = JsonNodeFactory.instance.objectNode()
                .put("name", cityName)
                .put("dt", 1700000000L)
                .put("timezone", 0)
                .put("visibility", 10000);
        node.set("main", mainNode);
        node.set("weather", weatherArray);
        node.set("wind", windNode);
        node.set("sys", sysNode);
        return node;
    }

    @Test
    void shouldRespectCacheSizeLimitOf10Cities() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenReturn(dummyResponse);
        for (int i = 0; i < 11; i++) {
            provider.getWeather("City" + i);
        }
        assertDoesNotThrow(() -> provider.getWeather("City10"));
    }

    @Test
    void shouldThrowExceptionWhenApiClientFails() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenThrow(new RuntimeException("API unreachable"));
        RuntimeException ex = assertThrows(RuntimeException.class, () -> {
            provider.getWeather("Unknown");
        });
        assertEquals("API unreachable", ex.getMessage());
        assertNull(cache.get("Unknown"));
    }

    @Test
    void shouldRemoveItselfFromGlobalCacheOnDestroy() {
        provider.destroy();
        verify(mockRemovable).remove(WeatherProviderKey.of("cf9d", Mode.ON_DEMAND).asString());
    }
}
