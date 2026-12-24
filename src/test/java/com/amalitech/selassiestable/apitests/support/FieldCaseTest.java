package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class FieldCaseTest {

    private static final String NAME = "anonymous case";
    private static final Map<String, Object> BODY = Map.of("guestName", "Ama", "partySize", 4);

    @Test
    void missingCase_removesTheField_andLeavesTheRest() {
        FieldCase sut = new FieldCase(NAME, "guestName", null, null, true);

        Map<String, Object> result = sut.applyTo(BODY);

        assertAll(
                () -> assertFalse(result.containsKey("guestName")),
                () -> assertEquals(4, result.get("partySize")));
    }

    @Test
    void valueCase_replacesTheField() {
        FieldCase sut = new FieldCase(NAME, "partySize", 21, null, false);

        Map<String, Object> result = sut.applyTo(BODY);

        assertEquals(21, result.get("partySize"));
    }

    @Test
    void textLengthCase_setsTextOfExactlyThatLength() {
        FieldCase sut = new FieldCase(NAME, "guestName", null, 101, false);

        Map<String, Object> result = sut.applyTo(BODY);

        assertEquals(101, ((String) result.get("guestName")).length());
    }

    @Test
    void applyTo_leavesTheOriginalBodyUnchanged() {
        FieldCase sut = new FieldCase(NAME, "partySize", 21, null, false);

        sut.applyTo(BODY);

        assertEquals(4, BODY.get("partySize"));
    }

    @Test
    void case_fails_whenItSaysNothingAboutTheField() {
        assertThrows(IllegalArgumentException.class,
                () -> new FieldCase(NAME, "partySize", null, null, false));
    }

    @Test
    void case_fails_whenItSaysMoreThanOneThing() {
        assertThrows(IllegalArgumentException.class,
                () -> new FieldCase(NAME, "partySize", 21, 5, false));
    }

    @Test
    void toString_isTheCaseName_soReportsShowIt() {
        FieldCase sut = new FieldCase(NAME, "partySize", 21, null, false);

        assertEquals(NAME, sut.toString());
    }
}
