package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ai.alumnium.tools.NavigateBackTool;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code navigation.test.ts}. Exercises the {@code extraTools} builder option and
 * {@link NavigateBackTool} (which isn't in the driver's default tool set).
 */
@Tag("system")
class NavigationTest extends SystemTestBase {

    @Test
    void navigateBackUsesHistory() {
        var al = setupAlumni(List.of(NavigateBackTool.class));

        navigate("https://the-internet.herokuapp.com");
        assertEquals("https://the-internet.herokuapp.com/", driver.getCurrentUrl());

        al.doAction("open typos");
        assertEquals("https://the-internet.herokuapp.com/typos", driver.getCurrentUrl());

        al.doAction("navigate back to the previous page");
        assertEquals("https://the-internet.herokuapp.com/", driver.getCurrentUrl());

        pass();
    }
}
