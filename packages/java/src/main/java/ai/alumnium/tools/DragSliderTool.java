package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class DragSliderTool extends BaseTool {

    public static final String DESCRIPTION =
        "Set slider to a desired value by clicking at the calculated position based on the slider's width and step.";

    private int id;
    private double value;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.id = ((Number) args.get("id")).intValue();
        this.value = ((Number) args.get("value")).doubleValue();
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.dragSlider(id, value);
    }
}
