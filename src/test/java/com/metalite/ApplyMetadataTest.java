package com.metalite;

import static com.metalite.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import com.metalite.Errors.ConflictException;
import com.metalite.Errors.PermissionDeniedException;
import com.metalite.Errors.ValidationException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApplyMetadataTest {
    MetadataService svc;
    long annRoot;
    long file;

    @BeforeEach
    void setUp() {
        svc = new MetadataService();
        annRoot = svc.createUser("ann");
        svc.createUser("bob");
        svc.createTemplate(contract());
        file = svc.createFile("ann", annRoot, "acme.pdf");
    }

    @Test
    void applyAndRead() {
        svc.applyMetadata("ann", file, "contract", validContract("Acme", "1200.50"));
        MetadataInstance m = svc.getMetadata("ann", file, "contract");
        assertEquals("Acme", m.values().get("vendor"));
        assertEquals(1, m.version());
    }

    @Test
    void wrongTypeRejected() {
        Map<String, String> v = Map.of("vendor", "Acme", "amount", "lots", "status", "Draft");
        assertThrows(ValidationException.class, () -> svc.applyMetadata("ann", file, "contract", v));
    }

    @Test
    void enumValueMustBeAnOption() {
        Map<String, String> v = Map.of("vendor", "Acme", "amount", "10", "status", "Lost");
        assertThrows(ValidationException.class, () -> svc.applyMetadata("ann", file, "contract", v));
    }

    @Test
    void missingRequiredFieldRejected() {
        Map<String, String> v = Map.of("vendor", "Acme", "status", "Draft");   // no amount
        assertThrows(ValidationException.class, () -> svc.applyMetadata("ann", file, "contract", v));
    }

    @Test
    void cannotApplyTwice() {
        svc.applyMetadata("ann", file, "contract", validContract("Acme", "10"));
        assertThrows(ConflictException.class,
                () -> svc.applyMetadata("ann", file, "contract", validContract("Acme", "20")));
    }

    @Test
    void viewerCannotApply() {
        svc.share("ann", file, "bob", Role.VIEWER);
        assertThrows(PermissionDeniedException.class,
                () -> svc.applyMetadata("bob", file, "contract", validContract("Acme", "10")));
    }
}
