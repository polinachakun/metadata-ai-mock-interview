package com.metalite;

import java.util.List;

/** One field of a metadata template. {@code options} is only used for ENUM fields. */
public record Field(String key, FieldType type, boolean required, List<String> options) {
    public static Field of(String key, FieldType type, boolean required) {
        return new Field(key, type, required, List.of());
    }

    public static Field enumOf(String key, boolean required, String... options) {
        return new Field(key, FieldType.ENUM, required, List.of(options));
    }
}
