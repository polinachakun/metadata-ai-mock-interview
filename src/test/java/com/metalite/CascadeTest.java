package com.metalite;

import static com.metalite.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import com.metalite.Errors.NotFoundException;
import com.metalite.Errors.PermissionDeniedException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CascadeTest {
    MetadataService svc;
    long root;
    long folder;
    long sub;
    long file;

    @BeforeEach
    void setUp() {
        svc = new MetadataService();
        root = svc.createUser("ann");
        svc.createUser("bob");
        svc.createTemplate(contract());
        folder = svc.createFolder("ann", root, "acme");
        sub = svc.createFolder("ann", folder, "2026");
        file = svc.createFile("ann", sub, "a.pdf");
    }

    private void tag(long item, String vendor) {
        svc.applyMetadata("ann", item, "contract", validContract(vendor, "100"));
    }

    private String vendorOf(String user, long item) {
        return svc.getMetadata(user, item, "contract").values().get("vendor");
    }

    // ---------------------------------------------------------- reading

    @Test
    void itemsBelowInheritFromCascadingFolder() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        assertEquals("Acme", vendorOf("ann", sub));
        assertEquals("Acme", vendorOf("ann", file));
        long later = svc.createFile("ann", sub, "later.pdf");
        assertEquals("Acme", vendorOf("ann", later));
    }

    @Test
    void ownInstanceWins() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        tag(file, "Globex");
        assertEquals("Globex", vendorOf("ann", file));
    }

    @Test
    void nearestCascadingAncestorWins() {
        tag(folder, "Acme");
        tag(sub, "Globex");
        svc.enableCascade("ann", folder, "contract");
        svc.enableCascade("ann", sub, "contract");
        assertEquals("Globex", vendorOf("ann", file));
    }

    @Test
    void ancestorWithoutCascadeIsSkipped() {
        tag(folder, "Acme");
        tag(sub, "Globex"); // has an instance, but cascade is not enabled
        svc.enableCascade("ann", folder, "contract");
        assertEquals("Acme", vendorOf("ann", file));
    }

    @Test
    void nothingInheritedWithoutCascade() {
        tag(folder, "Acme");
        assertThrows(NotFoundException.class, () -> vendorOf("ann", file));
    }

    @Test
    void itemsOutsideFolderNotAffected() {
        long outside = svc.createFile("ann", root, "other.pdf");
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        assertThrows(NotFoundException.class, () -> vendorOf("ann", outside));
    }

    @Test
    void folderUpdatesAreSeenBelow() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        svc.updateMetadata("ann", folder, "contract", Map.of("vendor", "Initech"), 1);
        assertEquals("Initech", vendorOf("ann", file));
    }

    @Test
    void queryIgnoresCascadedValues() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        assertEquals(List.of(folder), svc.query("ann", "contract",
                List.of(new Filter("vendor", Filter.Op.EQ, "Acme"))));
    }

    // ------------------------------------------------------ permissions

    @Test
    void onlyOwnerCanEnable() {
        tag(folder, "Acme");
        svc.share("ann", folder, "bob", Role.EDITOR);
        assertThrows(PermissionDeniedException.class,
                () -> svc.enableCascade("bob", folder, "contract"));
    }

    @Test
    void viewerOfFileOnlyCanReadInheritedValue() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        svc.share("ann", file, "bob", Role.VIEWER);
        assertEquals("Acme", vendorOf("bob", file));
    }

    @Test
    void noAccessMeansNoInheritedValue() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        assertThrows(PermissionDeniedException.class, () -> vendorOf("bob", file));
    }

    // ----------------------------------------------------------- errors

    @Test
    void folderWithoutInstanceRejected() {
        assertThrows(NotFoundException.class,
                () -> svc.enableCascade("ann", folder, "contract"));
    }

    @Test
    void unknownFolderOrTemplateRejected() {
        assertThrows(NotFoundException.class,
                () -> svc.enableCascade("ann", 9999L, "contract"));
        assertThrows(NotFoundException.class,
                () -> svc.enableCascade("ann", folder, "nope"));
    }

    @Test
    void fileTargetRejected() {
        tag(file, "Acme");
        assertThrows(IllegalArgumentException.class,
                () -> svc.enableCascade("ann", file, "contract"));
    }

    @Test
    void enablingTwiceIsAllowed() {
        tag(folder, "Acme");
        svc.enableCascade("ann", folder, "contract");
        assertDoesNotThrow(() -> svc.enableCascade("ann", folder, "contract"));
        assertEquals("Acme", vendorOf("ann", file));
    }
}
