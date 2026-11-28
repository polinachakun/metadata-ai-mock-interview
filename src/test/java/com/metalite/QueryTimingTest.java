package com.metalite;

import static com.metalite.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Measures query time and prints it. It deliberately has no time limit, which
 * would be flaky across machines; it only fails if the result is wrong.
 */
class QueryTimingTest {
    private static final int MATCHING = 100;
    private static final int OTHER = 100_000; // items that use a different template
    private static final int RUNS = 21;

    @Test
    void measureQueryTime() {
        MetadataService svc = new MetadataService();
        long root = svc.createUser("ann");
        svc.createTemplate(contract());
        svc.createTemplate(new Template("photo",
                List.of(Field.of("camera", FieldType.STRING, true))));
        for (int i = 0; i < MATCHING; i++) {
            long id = svc.createFile("ann", root, "c" + i);
            svc.applyMetadata("ann", id, "contract", validContract("Acme", "100"));
        }
        for (int i = 0; i < OTHER; i++) {
            long id = svc.createFile("ann", root, "p" + i);
            svc.applyMetadata("ann", id, "photo", Map.of("camera", "x"));
        }
        List<Filter> filters = List.of(new Filter("vendor", Filter.Op.EQ, "Acme"));

        for (int i = 0; i < RUNS; i++) svc.query("ann", "contract", filters); // JVM warm-up

        long[] nanos = new long[RUNS];
        for (int i = 0; i < RUNS; i++) {
            long start = System.nanoTime();
            List<Long> result = svc.query("ann", "contract", filters);
            nanos[i] = System.nanoTime() - start;
            assertEquals(MATCHING, result.size());
        }
        Arrays.sort(nanos);
        System.out.printf("query: %d matching, %d other items, median %.3f ms (min %.3f, max %.3f)%n",
                MATCHING, OTHER, nanos[RUNS / 2] / 1e6, nanos[0] / 1e6, nanos[RUNS - 1] / 1e6);
    }
}
