package com.metalite;

import java.util.Map;

/**
 * Metadata of one template attached to one item. Values are stored as strings
 * and validated against the field type when written. {@code version} starts at 1
 * and goes up by one on every successful update (used for optimistic locking).
 */
public record MetadataInstance(String templateKey, Map<String, String> values, int version) {
    public MetadataInstance {
        values = Map.copyOf(values);
    }
}
