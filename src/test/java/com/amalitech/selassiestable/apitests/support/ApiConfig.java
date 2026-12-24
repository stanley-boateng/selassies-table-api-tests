package com.amalitech.selassiestable.apitests.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * Where the API under test runs and which time zone its restaurant clock uses. Each setting is
 * read from {@code config.properties} on the test classpath, overridden by an environment
 * variable, which is overridden in turn by a system property of the same key as the file.
 */
public record ApiConfig(URI baseUrl, ZoneId restaurantZone) {

    /** Key of the base URL in {@code config.properties} and as a system property. */
    public static final String BASE_URL_KEY = "api.baseUrl";

    /** Environment variable that overrides the base URL, as set in Docker and CI. */
    public static final String BASE_URL_ENV = "API_BASE_URL";

    /** Key of the restaurant's time zone, which decides what "today" means to the API. */
    public static final String TIME_ZONE_KEY = "restaurant.timeZone";

    /** Environment variable that overrides the restaurant's time zone. */
    public static final String TIME_ZONE_ENV = "RESTAURANT_TIME_ZONE";

    private static final String CONFIG_FILE = "/config.properties";

    /** Reads the configuration from the classpath file, the environment and system properties. */
    public static ApiConfig load() {
        return resolve(readConfigFile(), System.getenv(), System.getProperties());
    }

    /**
     * Picks the strongest non-blank value of each setting from the three sources.
     *
     * @throws IllegalStateException when a setting is missing or not valid
     */
    static ApiConfig resolve(Properties file, Map<String, String> env, Properties system) {
        Sources sources = new Sources(file, env, system);
        URI baseUrl = absoluteUri(sources.required(BASE_URL_KEY, BASE_URL_ENV));
        ZoneId zone = zone(sources.required(TIME_ZONE_KEY, TIME_ZONE_ENV));
        return new ApiConfig(baseUrl, zone);
    }

    private static URI absoluteUri(String baseUrl) {
        URI uri;
        try {
            uri = URI.create(baseUrl);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Base URL is not a valid URI: " + baseUrl, e);
        }
        if (!uri.isAbsolute()) {
            throw new IllegalStateException("Base URL must be absolute, e.g. http://host:port: "
                    + baseUrl);
        }
        return uri;
    }

    private static ZoneId zone(String zoneId) {
        try {
            return ZoneId.of(zoneId);
        } catch (DateTimeException e) {
            throw new IllegalStateException("Unknown restaurant time zone: " + zoneId, e);
        }
    }

    private static Properties readConfigFile() {
        Properties file = new Properties();
        try (InputStream in = ApiConfig.class.getResourceAsStream(CONFIG_FILE)) {
            if (in != null) {
                file.load(in);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + CONFIG_FILE, e);
        }
        return file;
    }

    private record Sources(Properties file, Map<String, String> env, Properties system) {

        String required(String key, String envName) {
            return nonBlank(system.getProperty(key))
                    .or(() -> nonBlank(env.get(envName)))
                    .or(() -> nonBlank(file.getProperty(key)))
                    .orElseThrow(() -> new IllegalStateException("Missing setting: set " + key
                            + " in config.properties, or " + envName + ", or -D" + key));
        }

        private static Optional<String> nonBlank(String value) {
            return Optional.ofNullable(value).map(String::strip).filter(text -> !text.isEmpty());
        }
    }
}
