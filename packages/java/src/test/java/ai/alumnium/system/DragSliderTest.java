package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import ai.alumnium.tools.DragSliderTool;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code dragSlider.test.ts}. Exercises {@code DragSliderTool} (added via
 * {@code extraTools}) and a local HTML fixture.
 */
@Tag("system")
class DragSliderTest extends SystemTestBase {

    @Test
    void setsSliderValue() {
        var al = setupAlumni(List.of(DragSliderTool.class));
        navigate("slider.html");

        al.doAction("drag the slider to 70");
        assertNotNull(al.check("the slider value is 70"));

        al.doAction("drag the slider to 33");
        assertNotNull(al.check("the slider value is 33"));

        pass();
    }
}
