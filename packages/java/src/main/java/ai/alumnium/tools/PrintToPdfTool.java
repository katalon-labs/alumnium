package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.Map;

public final class PrintToPdfTool extends BaseTool {

    public static final String DESCRIPTION = "Print the current page to a PDF file.";

    private String filepath;

    @Override
    public void hydrate(Map<String, Object> args) {
        this.filepath = String.valueOf(args.get("filepath"));
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.printToPdf(filepath);
    }
}
