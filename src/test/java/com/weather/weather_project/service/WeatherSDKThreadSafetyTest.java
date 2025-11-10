package com.weather.weather_project.service;

import com.weather.weather_project.WeatherSDK;
import com.weather.weather_project.enums.Mode;
import com.weather.weather_project.service.interfaces.WeatherProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class WeatherSDKThreadSafetyTest {

    private static final String TEST_API_KEY = "test-api-key-123";
    private static final int THREAD_COUNT = 20;
    private static final int TIMEOUT_SECONDS = 10;

    @BeforeEach
    void setUp() {
        WeatherProviderCache cache = WeatherProviderCache.getInstance();
        cache.remove(TEST_API_KEY);
    }

    @Test
    @Timeout(TIMEOUT_SECONDS)
    void shouldBeThreadSafeWhenCreatingProviders() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        List<Future<WeatherProvider>> futures = new ArrayList<>();
        for (int i = 0; i < THREAD_COUNT; i++) {
            futures.add(executor.submit(() ->
                    WeatherSDK.createOrGet(TEST_API_KEY, Mode.ON_DEMAND)
            ));
        }

        Set<WeatherProvider> providers = new HashSet<>();
        for (Future<WeatherProvider> future : futures) {
            providers.add(future.get());
        }

        assertEquals(1, providers.size(), "Все потоки должны получить один и тот же экземпляр");
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(TIMEOUT_SECONDS)
    void shouldBeThreadSafeWithDifferentApiKeys() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        String[] apiKeys = {"key1", "key2", "key3", "key1", "key2", "key3"};
        List<Future<WeatherProvider>> futures = new ArrayList<>();
        for (String apiKey : apiKeys) {
            futures.add(executor.submit(() ->
                    WeatherSDK.createOrGet(apiKey, Mode.POLLING)
            ));
        }

        Map<String, WeatherProvider> providerByKey = new HashMap<>();
        for (int i = 0; i < apiKeys.length; i++) {
            WeatherProvider provider = futures.get(i).get();
            String apiKey = apiKeys[i];

            if (providerByKey.containsKey(apiKey)) {
                assertSame(providerByKey.get(apiKey), provider,
                        "Для одинаковых API ключей должны возвращаться одинаковые экземпляры");
            } else {
                providerByKey.put(apiKey, provider);
            }
        }

        assertEquals(3, providerByKey.size());
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(TIMEOUT_SECONDS)
    void shouldHandleConcurrentAccessWithDifferentModes() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        List<Future<WeatherProvider>> futuresOnDemand = new ArrayList<>();
        List<Future<WeatherProvider>> futuresPolling = new ArrayList<>();

        for (int i = 0; i < THREAD_COUNT / 2; i++) {
            futuresOnDemand.add(executor.submit(() ->
                    WeatherSDK.createOrGet(TEST_API_KEY, Mode.ON_DEMAND)
            ));
            futuresPolling.add(executor.submit(() ->
                    WeatherSDK.createOrGet(TEST_API_KEY, Mode.POLLING)
            ));
        }

        Set<Class<? extends WeatherProvider>> providerTypes = new HashSet<>();
        for (Future<WeatherProvider> future : futuresOnDemand) {
            providerTypes.add(future.get().getClass());
        }
        for (Future<WeatherProvider> future : futuresPolling) {
            providerTypes.add(future.get().getClass());
        }
        assertTrue(providerTypes.size() <= 2, "Не должно быть больше 2 типов провайдеров");
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(TIMEOUT_SECONDS)
    void shouldBeThreadSafeUnderHighLoad() throws InterruptedException {
        int highLoadThreadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(highLoadThreadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(highLoadThreadCount);
        List<WeatherProvider> results = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < highLoadThreadCount; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    WeatherProvider provider = WeatherSDK.createOrGet(TEST_API_KEY, Mode.ON_DEMAND);
                    results.add(provider);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        assertTrue(endLatch.await(5, TimeUnit.SECONDS), "Все потоки должны завершиться");
        Set<WeatherProvider> uniqueProviders = new HashSet<>(results);
        assertEquals(1, uniqueProviders.size(), "При высокой нагрузке должен быть создан только один экземпляр");
        assertEquals(highLoadThreadCount, results.size(), "Все потоки должны вернуть результат");
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(TIMEOUT_SECONDS)
    void shouldHandleNullAndEmptyApiKeysSafely() throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        List<Future<?>> futures = new ArrayList<>();
        List<Exception> exceptions = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < THREAD_COUNT; i++) {
            futures.add(executor.submit(() -> {
                try {
                    WeatherSDK.createOrGet(null, Mode.ON_DEMAND);
                } catch (Exception e) {
                    exceptions.add(e);
                }
            }));
        }

        for (int i = 0; i < THREAD_COUNT; i++) {
            futures.add(executor.submit(() -> {
                try {
                    WeatherSDK.createOrGet("", Mode.ON_DEMAND);
                } catch (Exception e) {
                    exceptions.add(e);
                }
            }));
        }

        for (Future<?> future : futures) {
            try {
                future.get(2, TimeUnit.SECONDS);
            } catch (Exception ignored) {
            }
        }

        assertEquals(THREAD_COUNT * 2, exceptions.size(), "Все невалидные вызовы должны бросить исключения");
        assertTrue(exceptions.stream().allMatch(e -> e instanceof IllegalArgumentException),
                "Все исключения должны быть IllegalArgumentException");
        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }
}
