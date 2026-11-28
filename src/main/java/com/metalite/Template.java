package com.metalite;

import java.util.List;
import java.util.Optional;

/** A metadata template, e.g. "contract" with fields vendor, amount, signedOn, status. */
public record Template(String key, List<Field> fields) {
    public Optional<Field> field(String fieldKey) {
        return fields.stream().filter(f -> f.key().equals(fieldKey)).findFirst();
    }
}
