package com.metalite;

import static com.metalite.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import com.metalite.Errors.ConflictException;
import com.metalite.Errors.ValidationException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UpdateMetadataTest {
    MetadataService svc;
    long file;

    @BeforeEach
    void setUp() {
        svc = new MetadataService();
        long root = svc.createUser("ann");
        svc.createTemplate(contract());
        file = svc.createFile("ann", root, "acme.pdf");
        svc.applyMetadata("ann", file, "contract", validContract("Acme", "100"));
    }

    @Test
    void updateChangesValues() {
        MetadataInstance m = svc.updateMetadata("ann", file, "contract", Map.of("status", "Signed"), 1);
        assertEquals("Signed", m.values().get("status"));
        assertEquals("Acme", m.values().get("vendor"));
    }

    @Test
    void updateBumpsVersion() {
        MetadataInstance m = svc.updateMetadata("ann", file, "contract", Map.of("amount", "150"), 1);
        assertEquals(2, m.version());
    }

    @Test
    void staleVersionRejected() {
        svc.updateMetadata("ann", file, "contract", Map.of("amount", "150"), 1);
        // a second client still holds version 1
        assertThrows(ConflictException.class,
                () -> svc.updateMetadata("ann", file, "contract", Map.of("amount", "999"), 1));
    }

    @Test
    void cannotClearRequiredField() {
        Map<String, String> clear = new HashMap<>();
        clear.put("vendor", null);
        assertThrows(ValidationException.class,
                () -> svc.updateMetadata("ann", file, "contract", clear, 1));
    }
}
