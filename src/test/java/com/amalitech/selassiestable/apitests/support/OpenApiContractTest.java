package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request;
import com.atlassian.oai.validator.model.SimpleRequest;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.ValidationReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TC-GEN-03 OpenAPI contract check")
class OpenApiContractTest {

    private static final String ONE_TABLE = "/api/tables/1";
    private static final String JSON = "application/json";
    private static final int UNDOCUMENTED_STATUS = 418;

    @Test
    void validator_acceptsResponseThatMatchesTheContract() {
        OpenApiInteractionValidator sut = OpenApiContract.validator();

        ValidationReport result = sut.validateResponse(ONE_TABLE, Request.Method.GET,
                SimpleResponse.Builder.ok().withContentType(JSON)
                        .withBody("{\"id\":1,\"label\":\"T1\",\"seats\":2,\"area\":\"Main\"}")
                        .build());

        assertFalse(result.hasErrors(), result.getMessages().toString());
    }

    @Test
    void validator_rejectsResponseWithFieldOfWrongType() {
        OpenApiInteractionValidator sut = OpenApiContract.validator();

        ValidationReport result = sut.validateResponse(ONE_TABLE, Request.Method.GET,
                SimpleResponse.Builder.ok().withContentType(JSON)
                        .withBody("{\"id\":1,\"label\":\"T1\",\"seats\":\"two\",\"area\":\"Main\"}")
                        .build());

        assertTrue(result.hasErrors(), "seats as a string breaks the contract");
    }

    @Test
    void validator_rejectsStatusTheContractDoesNotDocument() {
        OpenApiInteractionValidator sut = OpenApiContract.validator();

        ValidationReport result = sut.validateResponse(ONE_TABLE, Request.Method.GET,
                SimpleResponse.Builder.status(UNDOCUMENTED_STATUS).build());

        assertTrue(result.hasErrors(), "an undocumented status breaks the contract");
    }

    @Test
    void validator_ignoresInvalidRequests_soNegativeTestsCanSendThem() {
        OpenApiInteractionValidator sut = OpenApiContract.validator();

        ValidationReport result = sut.validateRequest(
                SimpleRequest.Builder.get(ApiContract.BOOKINGS).build());

        assertFalse(result.hasErrors(), result.getMessages().toString());
    }
}
