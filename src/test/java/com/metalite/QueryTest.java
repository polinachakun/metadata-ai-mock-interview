package com.metalite;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.metalite.TestSupport.contract;
import static com.metalite.TestSupport.validContract;

class QueryTest {
    MetadataService svc;
    long annRoot;

    @BeforeEach
    void setUp() {
        svc = new MetadataService();
        annRoot = svc.createUser("ann");
        svc.createUser("bob");
        svc.createTemplate(contract());
    }

    @Test
    void equalityFilter() {
        long a = svc.createFile("ann", annRoot, "a.pdf");
        long b = svc.createFile("ann", annRoot, "b.pdf");
        svc.applyMetadata("ann", a, "contract", validContract("Acme", "100"));
        svc.applyMetadata("ann", b, "contract", validContract("Globex", "100"));
        assertEquals(List.of(a), svc.query("ann", "contract",
                List.of(new Filter("vendor", Filter.Op.EQ, "Acme"))));
    }

    @Test
    void rangeFilterOnAmount() {
        long big = svc.createFile("ann", annRoot, "big.pdf");
        long small = svc.createFile("ann", annRoot, "small.pdf");
        svc.applyMetadata("ann", big, "contract", validContract("Acme", "150.00"));
        svc.applyMetadata("ann", small, "contract", validContract("Acme", "120.00"));
        assertEquals(List.of(big), svc.query("ann", "contract",
                List.of(new Filter("amount", Filter.Op.GT, "130"))));
    }

    @Test
    void queryRespectsPermissions() {
        long a = svc.createFile("ann", annRoot, "a.pdf");
        svc.applyMetadata("ann", a, "contract", validContract("Acme", "100"));
        assertEquals(List.of(), svc.query("bob", "contract", List.of()));
        svc.share("ann", annRoot, "bob", Role.VIEWER);
        assertEquals(List.of(a), svc.query("bob", "contract", List.of()));
    }

    @Test
    void rangeFilterComparesNumbersNotText() {
        long big = svc.createFile("ann", annRoot, "big.pdf");
        long small = svc.createFile("ann", annRoot, "small.pdf");
        svc.applyMetadata("ann", big, "contract", validContract("Acme", "5000"));
        svc.applyMetadata("ann", small, "contract", validContract("Acme", "900"));
        assertEquals(List.of(big), svc.query("ann", "contract",
                List.of(new Filter("amount", Filter.Op.GT, "1000"))));
    }

    @Test
    void returnsOnlyItemsOfRequestedTemplate() {
        svc.createTemplate(new Template("invoice",
                List.of(Field.of("vendor", FieldType.STRING, true))));
        long contractFile = svc.createFile("ann", annRoot, "contract.pdf");
        long invoiceFile = svc.createFile("ann", annRoot, "invoice.pdf");
        svc.applyMetadata("ann", contractFile, "contract", validContract("Acme", "100"));
        svc.applyMetadata("ann", invoiceFile, "invoice", java.util.Map.of("vendor", "Acme"));
        List<Filter> acme = List.of(new Filter("vendor", Filter.Op.EQ, "Acme"));
        assertEquals(List.of(contractFile), svc.query("ann", "contract", acme));
        assertEquals(List.of(invoiceFile), svc.query("ann", "invoice", acme));
    }

    @Test
    void updatedValueIsFoundOnlyUnderNewValue() {
        long a = svc.createFile("ann", annRoot, "a.pdf");
        svc.applyMetadata("ann", a, "contract", validContract("Acme", "100"));
        svc.updateMetadata("ann", a, "contract", java.util.Map.of("vendor", "Globex"), 1);
        assertEquals(List.of(a), svc.query("ann", "contract",
                List.of(new Filter("vendor", Filter.Op.EQ, "Globex"))));
        assertEquals(List.of(), svc.query("ann", "contract",
                List.of(new Filter("vendor", Filter.Op.EQ, "Acme"))));
    }
}
