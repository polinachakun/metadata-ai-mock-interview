package com.metalite;

/** A query condition on one field, e.g. amount GT "1000". */
public record Filter(String field, Op op, String value) {
    public enum Op { EQ, GT, LT }
}
