package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class ClickTool extends BaseTool {

    public static final String DESCRIPTION =
        "Click an element. NEVER use ClickTool to upload files - use UploadTool instead.";

    private int id;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.id = ((Number) args.get("id")).intValue();
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.click(id);
    }
}
