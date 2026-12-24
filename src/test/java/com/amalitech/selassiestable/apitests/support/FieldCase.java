package com.amalitech.selassiestable.apitests.support;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One row of a data-driven test: how to change one field of an otherwise valid request body.
 * Exactly one of these applies: the field is left out ({@code missing}), set to text of a given
 * length ({@code textLength}, for length limits), or set to {@code value}.
 *
 * @param name what the case tests, shown as the test name in the report
 * @param field the request body field to change
 * @param value the value to set, as written in the data file
 * @param textLength the length of text to set, instead of writing long text in the data file
 * @param missing whether to leave the field out of the body
 */
public record FieldCase(String name, String field, Object value, Integer textLength,
                        boolean missing) {

    private static final String TEXT_FILL = "x";

    /** Checks that the case changes its field in exactly one way. */
    public FieldCase {
        int changes = (missing ? 1 : 0) + (textLength != null ? 1 : 0) + (value != null ? 1 : 0);
        if (changes != 1) {
            throw new IllegalArgumentException("Case '" + name + "' must set exactly one of "
                    + "missing, textLength or value for field " + field);
        }
    }

    /** Returns a copy of the body with this case's change made to it. */
    public Map<String, Object> applyTo(Map<String, Object> body) {
        Map<String, Object> changed = new LinkedHashMap<>(body);
        if (missing) {
            changed.remove(field);
        } else if (textLength != null) {
            changed.put(field, TEXT_FILL.repeat(textLength));
        } else {
            changed.put(field, value);
        }
        return changed;
    }

    @Override
    public String toString() {
        return name;
    }
}
