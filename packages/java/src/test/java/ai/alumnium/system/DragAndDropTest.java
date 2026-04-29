package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code dragAndDrop.test.ts}. Exercises {@code DragAndDropTool} (already in the
 * driver's default tool set) plus the {@code vision: true} flag on {@code get()}.
 */
@Tag("system")
class DragAndDropTest extends SystemTestBase {

    @Test
    void worksWithVisionAssistedRetrieval() {
        var al = setupAlumni();
        navigate("https://the-internet.herokuapp.com/drag_and_drop");

        Object initialOrder = al.get("titles of squares ordered from left to right", true);
        assertEquals(List.of("A", "B"), initialOrder);

        al.doAction("move square A to square B");

        Object finalOrder = al.get("titles of squares ordered from left to right", true);
        assertEquals(List.of("B", "A"), finalOrder);

        pass();
    }
}
