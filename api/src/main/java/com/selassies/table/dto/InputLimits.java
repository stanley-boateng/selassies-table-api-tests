package com.selassies.table.dto;

/** Upper limits shared by the request bodies, so no client can store unbounded input. */
public final class InputLimits {

    /**
     * The shortest free text, stated on every {@code @Size} beside {@code @NotBlank}: left at its
     * default of 0, it would make the OpenAPI description show a minimum length of 0.
     */
    public static final int MIN_TEXT_LENGTH = 1;

    /** The longest free text kept for a name, phone, label or area. */
    public static final int MAX_TEXT_LENGTH = 100;

    private InputLimits() {
    }
}
