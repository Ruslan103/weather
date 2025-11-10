package com.weather.weather_project.service;

import com.weather.weather_project.WeatherSDK;
import com.weather.weather_project.enums.Mode;
import com.weather.weather_project.service.interfaces.WeatherProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class WeatherSDKTest {

    @Test
    void shouldThrowOnNullApiKey() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> WeatherSDK.createOrGet(null, Mode.ON_DEMAND)
        );
        assertEquals("API key must not be null or empty", exception.getMessage());
    }

    @Test
    void shouldThrowOnEmptyApiKey() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> WeatherSDK.createOrGet("", Mode.ON_DEMAND)
        );
        assertEquals("API key must not be null or empty", exception.getMessage());
    }

    @Test
    void shouldThrowOnNullMode() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> WeatherSDK.createOrGet("valid-key", null)
        );
        assertEquals("Mode must not be null", exception.getMessage());
    }

    @Test
    void shouldReturnSameInstanceForSameApiKeyAndMode() {
        WeatherProvider provider1 = WeatherSDK.createOrGet("key1", Mode.ON_DEMAND);
        WeatherProvider provider2 = WeatherSDK.createOrGet("key1", Mode.ON_DEMAND);
        assertSame(provider1, provider2);
    }

    @Test
    void shouldReturnDifferentInstancesForDifferentApiKeys() {
        WeatherProvider provider1 = WeatherSDK.createOrGet("key1", Mode.ON_DEMAND);
        WeatherProvider provider2 = WeatherSDK.createOrGet("key2", Mode.ON_DEMAND);
        assertNotSame(provider1, provider2);
    }

    @Test
    void shouldReturnDifferentInstancesForSameApiKeyButDifferentModes() {
        WeatherProvider provider1 = WeatherSDK.createOrGet("key1", Mode.ON_DEMAND);
        WeatherProvider provider2 = WeatherSDK.createOrGet("key1", Mode.POLLING);
        assertNotSame(provider1, provider2);
    }


    @Test
    void shouldSupportRemovalOfInstance() {
        String apiKey = "removable-key";
        WeatherProvider provider = WeatherSDK.createOrGet(apiKey, Mode.ON_DEMAND);
        WeatherProvider retrieved = WeatherProviderCache.getInstance()
                .computeIfAbsent(apiKey + ":" + Mode.ON_DEMAND.name(), k -> null);
        assertNotNull(retrieved);
        assertSame(provider, retrieved);
        provider.destroy();
        WeatherProvider afterRemoval = WeatherProviderCache.getInstance()
                .computeIfAbsent(apiKey, k -> null);
        assertNull(afterRemoval);
    }

    @Test
    void shouldSupportRemovalOfInstancePolling() {
        String apiKey = "removable-key";
        WeatherProvider provider = WeatherSDK.createOrGet(apiKey, Mode.POLLING);
        WeatherProvider retrieved = WeatherProviderCache.getInstance()
                .computeIfAbsent(apiKey + ":" + Mode.POLLING.name(), k -> null);
        assertNotNull(retrieved);
        assertSame(provider, retrieved);
        provider.destroy();
        WeatherProvider afterRemoval = WeatherProviderCache.getInstance()
                .computeIfAbsent(apiKey, k -> null);
        assertNull(afterRemoval);
    }
}