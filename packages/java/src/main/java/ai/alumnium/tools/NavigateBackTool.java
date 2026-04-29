package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class NavigateBackTool extends BaseTool {

    public static final String DESCRIPTION =
        "Navigate back to the previous page/screen using the browser/app history.";

    @Override
    public void hydrate(Map<String, Object> args) {
        // no-op
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.back();
    }
}
