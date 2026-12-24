package com.amalitech.selassiestable.apitests.support;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import io.restassured.filter.Filter;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Checks every response against the API's OpenAPI document, saved in
 * {@code src/test/resources/openapi}. The saved copy pins the contract: if the API's answers
 * drift from it, the test that saw the drift fails.
 */
final class OpenApiContract {

    private static final String SPEC = "/openapi/selassies-table-api.json";

    /**
     * Request checks are off on purpose: the negative tests send invalid requests to prove the
     * API rejects them. Responses are always checked.
     */
    private static final String REQUEST_CHECKS = "validation.request";

    private OpenApiContract() {
    }

    /** A filter that fails the request's test when the response breaks the contract. */
    static Filter responseValidation() {
        return new OpenApiValidationFilter(validator());
    }

    /** The validator behind the filter: the saved document, with request checks off. */
    static OpenApiInteractionValidator validator() {
        return OpenApiInteractionValidator
                .createForInlineApiSpecification(readSpec())
                .withLevelResolver(LevelResolver.create()
                        .withLevel(REQUEST_CHECKS, ValidationReport.Level.IGNORE)
                        .build())
                .build();
    }

    private static String readSpec() {
        try (InputStream in = OpenApiContract.class.getResourceAsStream(SPEC)) {
            if (in == null) {
                throw new IllegalStateException("OpenAPI document not found: " + SPEC);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read OpenAPI document " + SPEC, e);
        }
    }
}
