package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class DragAndDropTool extends BaseTool {

    public static final String DESCRIPTION =
        "Drag one element onto another and drop it. Don't combine with HoverTool.";

    private int fromId;
    private int toId;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.fromId = ((Number) args.get("from_id")).intValue();
        this.toId = ((Number) args.get("to_id")).intValue();
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.dragAndDrop(fromId, toId);
    }
}
