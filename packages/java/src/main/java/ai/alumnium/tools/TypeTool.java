package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class TypeTool extends BaseTool {

    public static final String DESCRIPTION =
        "Type text into an element. Automatically focuses the element and clears it before typing.";

    private int id;
    private String text;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.id = ((Number) args.get("id")).intValue();
        this.text = String.valueOf(args.get("text"));
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.type(id, text);
    }
}
