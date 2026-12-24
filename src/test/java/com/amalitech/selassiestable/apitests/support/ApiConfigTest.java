package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.time.ZoneId;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class ApiConfigTest {

    private static final String FILE_URL = "http://file-host:8080";
    private static final String ENV_URL = "http://env-host:8080";
    private static final String SYSTEM_URL = "http://system-host:8080";
    private static final String FILE_ZONE = "Africa/Accra";
    private static final String ENV_ZONE = "Europe/Berlin";

    @Test
    void baseUrl_comesFromFile_whenNothingOverridesIt() {
        ApiConfig result = ApiConfig.resolve(file(FILE_URL), Map.of(), new Properties());

        assertEquals(URI.create(FILE_URL), result.baseUrl());
    }

    @Test
    void environmentVariable_overridesFile() {
        Map<String, String> env = Map.of(ApiConfig.BASE_URL_ENV, ENV_URL);

        ApiConfig result = ApiConfig.resolve(file(FILE_URL), env, new Properties());

        assertEquals(URI.create(ENV_URL), result.baseUrl());
    }

    @Test
    void systemProperty_overridesEnvironmentVariableAndFile() {
        Map<String, String> env = Map.of(ApiConfig.BASE_URL_ENV, ENV_URL);
        Properties system = new Properties();
        system.setProperty(ApiConfig.BASE_URL_KEY, SYSTEM_URL);

        ApiConfig result = ApiConfig.resolve(file(FILE_URL), env, system);

        assertEquals(URI.create(SYSTEM_URL), result.baseUrl());
    }

    @Test
    void blankOverride_isIgnored() {
        Map<String, String> env = Map.of(ApiConfig.BASE_URL_ENV, "  ");

        ApiConfig result = ApiConfig.resolve(file(FILE_URL), env, new Properties());

        assertEquals(URI.create(FILE_URL), result.baseUrl());
    }

    @Test
    void resolve_fails_whenNoSourceGivesBaseUrl() {
        Properties file = new Properties();
        file.setProperty(ApiConfig.TIME_ZONE_KEY, FILE_ZONE);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> ApiConfig.resolve(file, Map.of(), new Properties()));

        assertTrue(failure.getMessage().contains(ApiConfig.BASE_URL_KEY));
    }

    @Test
    void resolve_fails_whenBaseUrlIsNotAbsolute() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> ApiConfig.resolve(file("/api"), Map.of(), new Properties()));

        assertTrue(failure.getMessage().contains("/api"));
    }

    @Test
    void resolve_fails_whenBaseUrlIsNotAValidUri() {
        String malformed = "http://bad host:8080";

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> ApiConfig.resolve(file(malformed), Map.of(), new Properties()));

        assertTrue(failure.getMessage().contains(malformed));
    }

    @Test
    void restaurantZone_comesFromFile_andEnvironmentVariableOverridesIt() {
        Map<String, String> env = Map.of(ApiConfig.TIME_ZONE_ENV, ENV_ZONE);

        ApiConfig fromFile = ApiConfig.resolve(file(FILE_URL), Map.of(), new Properties());
        ApiConfig fromEnv = ApiConfig.resolve(file(FILE_URL), env, new Properties());

        assertEquals(ZoneId.of(FILE_ZONE), fromFile.restaurantZone());
        assertEquals(ZoneId.of(ENV_ZONE), fromEnv.restaurantZone());
    }

    @Test
    void resolve_fails_whenRestaurantZoneIsUnknown() {
        Properties file = file(FILE_URL);
        file.setProperty(ApiConfig.TIME_ZONE_KEY, "Mars/Olympus");

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> ApiConfig.resolve(file, Map.of(), new Properties()));

        assertTrue(failure.getMessage().contains("Mars/Olympus"));
    }

    private static Properties file(String baseUrl) {
        Properties file = new Properties();
        file.setProperty(ApiConfig.BASE_URL_KEY, baseUrl);
        file.setProperty(ApiConfig.TIME_ZONE_KEY, FILE_ZONE);
        return file;
    }
}
