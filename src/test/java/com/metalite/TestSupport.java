package com.metalite;

import java.util.Map;

final class TestSupport {
    private TestSupport() {}

    /**
     * Template "contract":
     *   vendor   STRING required
     *   amount   FLOAT  required
     *   signedOn DATE   optional
     *   status   ENUM   required  (Draft, Signed, Expired)
     */
    static Template contract() {
        return new Template("contract", java.util.List.of(
                Field.of("vendor", FieldType.STRING, true),
                Field.of("amount", FieldType.FLOAT, true),
                Field.of("signedOn", FieldType.DATE, false),
                Field.enumOf("status", true, "Draft", "Signed", "Expired")));
    }

    static Map<String, String> validContract(String vendor, String amount) {
        return Map.of("vendor", vendor, "amount", amount, "status", "Draft");
    }
}
