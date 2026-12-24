package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class ApiConfigTest {

    private static final String FILE_URL = "http://file-host:8080";
    private static final String ENV_URL = "http://env-host:8080";
    private static final String SYSTEM_URL = "http://system-host:8080";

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
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> ApiConfig.resolve(new Properties(), Map.of(), new Properties()));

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

    private static Properties file(String baseUrl) {
        Properties file = new Properties();
        file.setProperty(ApiConfig.BASE_URL_KEY, baseUrl);
        return file;
    }
}
