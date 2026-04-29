package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code table.test.ts}. Exercises {@link ai.alumnium.Area#get(String)},
 * {@link ai.alumnium.Area#doAction(String)}, and lists returned by {@code get}.
 */
@Tag("system")
class TableTest extends SystemTestBase {

    private static final String TABLES_URL = "https://the-internet.herokuapp.com/tables";

    @Test
    void supportsExtraction() {
        var al = setupAlumni();
        navigate(TABLES_URL);

        var area = al.area("first table");
        assertEquals("$100.00", area.get("Jason Doe's due amount"));
        assertEquals("$51.00", area.get("Frank Bach's due amount"));
        assertEquals("$50.00", area.get("Tim Conway's due amount"));
        assertEquals("$50.00", area.get("John Smith's due amount"));

        pass();
    }

    @Test
    void supportsSorting() {
        var al = setupAlumni();
        navigate(TABLES_URL);

        var table1 = al.area("first table");
        assertEquals(List.of("John", "Frank", "Jason", "Tim"), table1.get("first names"));
        assertEquals(List.of("Smith", "Bach", "Doe", "Conway"), table1.get("last names"));

        var table2 = al.area("second table");
        assertEquals(List.of("John", "Frank", "Jason", "Tim"), table2.get("first names"));
        assertEquals(List.of("Smith", "Bach", "Doe", "Conway"), table2.get("last names"));

        table1.doAction("sort by last name");
        table1 = al.area("first table"); // refresh
        assertEquals(List.of("Frank", "Tim", "Jason", "John"), table1.get("first names"));
        assertEquals(List.of("Bach", "Conway", "Doe", "Smith"), table1.get("last names"));

        // Second table is unaffected
        table2 = al.area("second table");
        assertEquals(List.of("John", "Frank", "Jason", "Tim"), table2.get("first names"));
        assertEquals(List.of("Smith", "Bach", "Doe", "Conway"), table2.get("last names"));

        pass();
    }

    @Test
    void retrievalOfUnavailableData() {
        var al = setupAlumni();
        navigate(TABLES_URL);

        // Atomic number isn't on the page — get() should return an explanation string,
        // not the model's outside knowledge.
        Object result = al.get("atomic number of Selenium");
        assertInstanceOf(String.class, result);
        assertFalse(((String) result).toLowerCase().contains("34"),
            "explanation should not contain the actual atomic number (34): " + result);

        pass();
    }
}
