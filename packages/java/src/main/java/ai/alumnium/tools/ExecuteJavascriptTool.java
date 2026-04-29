package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class ExecuteJavascriptTool extends BaseTool {

    public static final String DESCRIPTION = "Execute a JavaScript snippet in the browser context.";

    private String script;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.script = String.valueOf(args.get("script"));
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.executeScript(script);
    }
}
