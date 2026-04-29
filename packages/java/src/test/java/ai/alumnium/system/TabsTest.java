package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ai.alumnium.tools.SwitchToNextTabTool;
import ai.alumnium.tools.SwitchToPreviousTabTool;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code tabs.test.ts}. Exercises {@code SwitchToNextTabTool} +
 * {@code SwitchToPreviousTabTool} via {@code extraTools}, and Selenium's multi-tab driving.
 */
@Tag("system")
class TabsTest extends SystemTestBase {

    @Test
    void switchingTabs() {
        var al = setupAlumni(List.of(SwitchToNextTabTool.class, SwitchToPreviousTabTool.class));

        navigate("multi_tab_page.html");

        al.doAction("click on 'Open New Tab' button");
        assertEquals("about:blank", al.get("current page URL"));

        al.doAction("switch to previous browser tab");
        assertEquals("Multi-Tab Test Page", al.get("header text"));

        al.doAction("switch to next browser tab");
        assertEquals("about:blank", al.get("current page URL"));

        al.doAction("switch to next browser tab");
        assertEquals("Multi-Tab Test Page", al.get("header text"));

        al.doAction("switch to previous browser tab");
        assertEquals("about:blank", al.get("current page URL"));

        pass();
    }
}
