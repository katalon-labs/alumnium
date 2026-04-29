package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class SwitchToNextTabTool extends BaseTool {

    public static final String DESCRIPTION = "Switch to the next browser tab/window.";

    @Override
    public void hydrate(Map<String, Object> args) {
        // no-op
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.switchToNextTab();
    }
}
