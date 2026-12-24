package com.amalitech.selassiestable.apitests.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * Where the API under test runs. Read from {@code config.properties} on the test classpath,
 * overridden by the {@value #BASE_URL_ENV} environment variable, which is overridden in turn by
 * the {@value #BASE_URL_KEY} system property.
 */
public record ApiConfig(URI baseUrl) {

    /** Key of the base URL in {@code config.properties} and as a system property. */
    public static final String BASE_URL_KEY = "api.baseUrl";

    /** Environment variable that overrides the base URL, as set in Docker and CI. */
    public static final String BASE_URL_ENV = "API_BASE_URL";

    private static final String CONFIG_FILE = "/config.properties";

    /** Reads the configuration from the classpath file, the environment and system properties. */
    public static ApiConfig load() {
        return resolve(readConfigFile(), System.getenv(), System.getProperties());
    }

    /**
     * Picks the strongest non-blank base URL from the three sources.
     *
     * @throws IllegalStateException when no source gives a base URL, or it is not absolute
     */
    static ApiConfig resolve(Properties file, Map<String, String> env, Properties system) {
        String baseUrl = nonBlank(system.getProperty(BASE_URL_KEY))
                .or(() -> nonBlank(env.get(BASE_URL_ENV)))
                .or(() -> nonBlank(file.getProperty(BASE_URL_KEY)))
                .orElseThrow(() -> new IllegalStateException("No base URL: set " + BASE_URL_KEY
                        + " in config.properties, or " + BASE_URL_ENV + ", or -D" + BASE_URL_KEY));
        return new ApiConfig(absoluteUri(baseUrl));
    }

    private static Optional<String> nonBlank(String value) {
        return Optional.ofNullable(value).map(String::strip).filter(text -> !text.isEmpty());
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
}
