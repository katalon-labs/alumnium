package ai.alumnium.drivers;

import ai.alumnium.accessibility.BaseAccessibilityTree;
import ai.alumnium.tools.BaseTool;

import java.util.List;
import java.util.Set;

public interface BaseDriver {

    String platform();

    BaseAccessibilityTree accessibilityTree();

    Set<Class<? extends BaseTool>> supportedTools();

    void click(int id);

    void dragSlider(int id, double value);

    void dragAndDrop(int fromId, int toId);

    void hover(int id);

    void pressKey(Key key);

    void quit();

    void back();

    void visit(String url);

    String screenshot();

    void scrollTo(int id);

    String title();

    void type(int id, String text);

    void upload(int id, List<String> paths);

    String url();

    String app();

    /** Resolve an accessibility-tree raw_id to a native driver element. */
    Object findElement(int id);

    void executeScript(String script);

    void switchToNextTab();

    void switchToPreviousTab();

    void printToPdf(String filepath);
}
