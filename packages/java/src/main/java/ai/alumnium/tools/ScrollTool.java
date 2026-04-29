package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class ScrollTool extends BaseTool {

    public static final String DESCRIPTION = "Scroll to an element.";

    private int id;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.id = ((Number) args.get("id")).intValue();
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.scrollTo(id);
    }
}
