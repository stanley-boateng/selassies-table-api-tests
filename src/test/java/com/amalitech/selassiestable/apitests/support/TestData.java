package com.amalitech.selassiestable.apitests.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;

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

    /** Reads {@code testdata/<path>} as a JSON object. */
    public static Map<String, Object> readMap(String path) {
        return read(path, new TypeReference<>() { });
    }

    /** Writes a request body as compact JSON text. */
    public static String toJson(Object body) {
        return write(MAPPER.writer(), body);
    }

    /** Writes a request body as indented JSON text: the same data with different spacing. */
    public static String toIndentedJson(Object body) {
        return write(MAPPER.writerWithDefaultPrettyPrinter(), body);
    }

    private static String write(ObjectWriter writer, Object body) {
        try {
            return writer.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Could not write request body as JSON", e);
        }
    }
}
