package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class NavigateToUrlTool extends BaseTool {

    public static final String DESCRIPTION = "Navigate to or open the URL.";

    private String url;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.url = String.valueOf(args.get("url"));
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.visit(url);
    }
}
