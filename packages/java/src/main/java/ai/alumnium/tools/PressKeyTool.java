package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;
import ai.alumnium.drivers.Key;

import java.util.Map;

public final class PressKeyTool extends BaseTool {

    public static final String DESCRIPTION =
        "Press a keyboard key. Does not require element to be focused.";

    private Key key;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.key = Key.fromValue(String.valueOf(args.get("key")));
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.pressKey(key);
    }
}
