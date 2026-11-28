package com.metalite;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

import com.metalite.Errors.ValidationException;

/** Checks metadata values against a template. */
final class Validator {
    private Validator() {}

    /**
     * Validate a full set of values for a new instance: every key must be a
     * field of the template, every value must match its field type, and every
     * required field must be present.
     */
    static void validateNew(Template t, Map<String, String> values) {
        for (Map.Entry<String, String> e : values.entrySet()) {
            Field f = t.field(e.getKey())
                    .orElseThrow(() -> new ValidationException("unknown field " + e.getKey()));
            if (e.getValue() == null) throw new ValidationException("null value for " + f.key());
            checkType(f, e.getValue());
        }
        for (Field f : t.fields()) {
            if (f.required() && values.get(f.key()) == null) {
                throw new ValidationException("missing required field " + f.key());
            }
        }
    }

    /** Validate a partial update: same type checks, required fields can't be cleared. */
    static void validateChanges(Template t, Map<String, String> changes) {
        for (Map.Entry<String, String> e : changes.entrySet()) {
            Field f = t.field(e.getKey())
                    .orElseThrow(() -> new ValidationException("unknown field " + e.getKey()));
            if (e.getValue() == null) {
                if (f.required()) throw new ValidationException("cannot clear required " + f.key());
                continue;
            }
            checkType(f, e.getValue());
        }
    }

    static void checkType(Field f, String value) {
        try {
            switch (f.type()) {
                case STRING -> { }
                case FLOAT -> Double.parseDouble(value);
                case DATE -> LocalDate.parse(value);          // ISO yyyy-MM-dd
                case ENUM -> {
                    if (!f.options().contains(value)) {
                        throw new ValidationException(f.key() + ": " + value + " not in " + f.options());
                    }
                }
            }
        } catch (NumberFormatException | DateTimeParseException ex) {
            throw new ValidationException(f.key() + ": not a valid " + f.type() + ": " + value);
        }
    }
}
