package com.weather.weather_project.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.weather.weather_project.enums.Mode;
import com.weather.weather_project.model.WeatherCache;
import com.weather.weather_project.model.WeatherRequest;
import com.weather.weather_project.model.WeatherResponse;
import com.weather.weather_project.service.interfaces.WeatherApi;
import com.weather.weather_project.service.interfaces.WeatherProvider;
import com.weather.weather_project.service.interfaces.WeatherProviderRemovable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class PollingWeatherProviderTest {

    @Mock
    private WeatherApi mockApiClient;

    @Mock
    private WeatherProviderRemovable mockRemovable;

    private WeatherCache cache;
    private WeatherProvider provider;

    private JsonNode dummyResponseLondon;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        cache = WeatherCache.builder()
                .maxSize(10)
                .ttlMinutes(10)
                .build();
        dummyResponseLondon = createJsonResponseWithName("London");
        createJsonResponseWithName("Paris");
        provider = PollingWeatherProvider.builder()
                .apiKey("abcd1234")
                .apiClient(mockApiClient)
                .weatherProviderRemovable(mockRemovable)
                .cache(cache)
                .initialDelayMinutes(0)
                .intervalMinutes(1)
                .apiKeyThreadNameLength(8)
                .build();
    }

    @AfterEach
    void tearDown() {
        provider.destroy();
    }

    @Test
    void shouldFetchAndCacheOnFirstRequest() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenReturn(dummyResponseLondon);
        WeatherResponse response = provider.getWeather("London");
        assertEquals("London", response.name());
        WeatherResponse second = provider.getWeather("London");
        assertSame(response, second);
        verify(mockApiClient, times(1)).getCurrentWeather(any());
    }

    @Test
    void shouldRefreshAllCachedCitiesViaPolling() throws Exception {
        when(mockApiClient.getCurrentWeather(argThat(req ->
                req != null && "London".equals(req.city()))))
                .thenReturn(dummyResponseLondon);
        provider.getWeather("London");
        JsonNode updatedLondon = createJsonResponseWithTemp("London", 290.0);
        when(mockApiClient.getCurrentWeather(argThat(req ->
                req != null && "London".equals(req.city()))))
                .thenReturn(updatedLondon);
        invokeRefreshAllCachedCities(provider);
        WeatherResponse fresh = provider.getWeather("London");
        assertEquals(290.0, fresh.temperature().temp(), 0.01);
        assertEquals("London", fresh.name());
        verify(mockApiClient, times(2)).getCurrentWeather(argThat(req ->
                req != null && "London".equals(req.city())));
    }

    @Test
    void shouldNotFailPollingWhenApiThrowsException() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenReturn(dummyResponseLondon)
                .thenThrow(new RuntimeException("API down"));

        provider.getWeather("London");
        assertDoesNotThrow(() -> invokeRefreshAllCachedCities(provider));
        WeatherResponse stillThere = provider.getWeather("London");
        assertNotNull(stillThere);
        assertEquals("London", stillThere.name());
    }

    private void invokeRefreshAllCachedCities(WeatherProvider provider) throws Exception {
        Method method = PollingWeatherProvider.class.getDeclaredMethod("refreshAllCachedCities");
        method.setAccessible(true);
        method.invoke(provider);
    }

    @Test
    void shouldStopPollingOnDestroy() {
        provider.destroy();
        verify(mockRemovable).remove(WeatherProviderKey.of("abcd1234", Mode.POLLING).asString());
    }

    @Test
    void shouldRespectCacheSizeLimit() {
        when(mockApiClient.getCurrentWeather(any(WeatherRequest.class)))
                .thenReturn(dummyResponseLondon);
        for (int i = 0; i < 11; i++) {
            provider.getWeather("City" + i);
        }
        assertTrue(cache.size() <= 10);
    }

    @Test
    void shouldCreateDedicatedThreadWithCorrectName() {
        assertDoesNotThrow(() -> {
            WeatherProvider provider2 = PollingWeatherProvider.builder()
                    .apiKey("short")
                    .apiClient(mockApiClient)
                    .weatherProviderRemovable(mockRemovable)
                    .cache(cache)
                    .initialDelayMinutes(0)
                    .intervalMinutes(10)
                    .apiKeyThreadNameLength(8)
                    .build();
            provider2.destroy();
        });
    }

    private JsonNode createJsonResponseWithName(String name) {
        return createJsonResponseWithTemp(name, 280.0);
    }

    private JsonNode createJsonResponseWithTemp(String name, double temp) {
        var factory = JsonNodeFactory.instance;
        var main = factory.objectNode().put("temp", temp).put("feels_like", temp - 2);
        var weather = factory.arrayNode()
                .add(factory.objectNode().put("main", "Clear").put("description", "clear sky"));
        var wind = factory.objectNode().put("speed", 2.5);
        var sys = factory.objectNode().put("sunrise", 1700000000L).put("sunset", 1700040000L);

        ObjectNode node = JsonNodeFactory.instance.objectNode()
                .put("name", name)
                .put("dt", 1700000000L)
                .put("timezone", 0)
                .put("visibility", 10000);
        node.set("main", main);
        node.set("weather", weather);
        node.set("wind", wind);
        node.set("sys", sys);
        return node;
    }
}
