package com.amalitech.selassiestable.apitests.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/** Reads test data files from {@code src/test/resources/testdata} and writes request bodies. */
public final class TestData {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String ROOT = "/testdata/";

    private TestData() {
    }

    /** Reads {@code testdata/<path>} into the given type, failing loudly if it is missing. */
    public static <T> T read(String path, TypeReference<T> type) {
        String resource = ROOT + path;
        try (InputStream in = TestData.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Test data file not found: " + resource);
            }
            return MAPPER.readValue(in, type);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read test data " + resource, e);
        }
    }

    /** Writes a request body as JSON text. */
    public static String toJson(Object body) {
        try {
            return MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Could not write request body as JSON", e);
        }
    }
}
