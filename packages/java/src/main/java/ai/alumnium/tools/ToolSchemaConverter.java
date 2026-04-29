package ai.alumnium.tools;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mirror of {@code tool_to_schema_converter.py}. Produces LangChain-style tool schemas to
 * send in the session-create payload to the server.
 *
 * <p>Phase 1 hardcodes schemas for the 4 supported tools; later phases can replace this
 * with a reflection/annotation-based converter once the tool surface stabilises.
 */
public final class ToolSchemaConverter {

    private ToolSchemaConverter() {}

    public static List<Map<String, Object>> convertToolsToSchemas(
        Map<String, Class<? extends BaseTool>> tools
    ) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<String, Class<? extends BaseTool>> e : tools.entrySet()) {
            out.add(convertToolToSchema(e.getKey(), e.getValue()));
        }
        return out;
    }

    private static Map<String, Object> convertToolToSchema(
        String name, Class<? extends BaseTool> toolClass
    ) {
        Map<String, Object> function = new LinkedHashMap<>();
        function.put("name", name);
        function.put("description", descriptionOf(toolClass, name));
        function.put("parameters", parametersOf(toolClass, name));

        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put("type", "function");
        wrapper.put("function", function);
        return wrapper;
    }

    private static String descriptionOf(Class<? extends BaseTool> toolClass, String name) {
        try {
            return (String) toolClass.getField("DESCRIPTION").get(null);
        } catch (ReflectiveOperationException e) {
            return "Execute " + name;
        }
    }

    private static Map<String, Object> parametersOf(Class<? extends BaseTool> toolClass, String name) {
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        if (toolClass == ClickTool.class
            || toolClass == HoverTool.class
            || toolClass == ScrollTool.class) {
            properties.put("id", typeWithDescription("integer", "Element identifier (ID)"));
            required.add("id");
        } else if (toolClass == TypeTool.class) {
            properties.put("id", typeWithDescription("integer", "Element identifier (ID)"));
            properties.put("text", typeWithDescription("string", "Text to type into an element"));
            required.addAll(Arrays.asList("id", "text"));
        } else if (toolClass == PressKeyTool.class) {
            Map<String, Object> keySchema = new LinkedHashMap<>();
            keySchema.put("type", "string");
            keySchema.put(
                "enum",
                Arrays.stream(ai.alumnium.drivers.Key.values())
                    .map(ai.alumnium.drivers.Key::value)
                    .toList());
            keySchema.put("description", "Key to press.");
            properties.put("key", keySchema);
            required.add("key");
        } else if (toolClass == NavigateToUrlTool.class) {
            properties.put("url", typeWithDescription("string", "URL to navigate to"));
            required.add("url");
        } else if (toolClass == DragAndDropTool.class) {
            properties.put("from_id", typeWithDescription("integer", "Identifier (ID) of element to drag"));
            properties.put("to_id", typeWithDescription("integer", "Identifier (ID) of element to drop onto"));
            required.addAll(Arrays.asList("from_id", "to_id"));
        } else if (toolClass == DragSliderTool.class) {
            properties.put("id", typeWithDescription("integer", "Identifier (ID) of the slider element"));
            properties.put("value", typeWithDescription("number", "Desired value to set the slider to"));
            required.addAll(Arrays.asList("id", "value"));
        } else if (toolClass == ExecuteJavascriptTool.class) {
            properties.put("script", typeWithDescription("string", "JavaScript code to execute"));
            required.add("script");
        } else if (toolClass == PrintToPdfTool.class) {
            properties.put("filepath", typeWithDescription("string", "Path to save the PDF file to"));
            required.add("filepath");
        } else if (toolClass == UploadTool.class) {
            properties.put("id", typeWithDescription("integer", "Element identifier (ID)"));
            Map<String, Object> pathsSchema = new LinkedHashMap<>();
            pathsSchema.put("type", "array");
            pathsSchema.put("items", Map.of("type", "string"));
            pathsSchema.put(
                "description",
                "Absolute file path(s) to upload. Can be a single path or multiple paths for multi-file upload.");
            properties.put("paths", pathsSchema);
            required.addAll(Arrays.asList("id", "paths"));
        } else if (toolClass == NavigateBackTool.class
            || toolClass == SwitchToNextTabTool.class
            || toolClass == SwitchToPreviousTabTool.class) {
            // No parameters
        } else {
            throw new IllegalArgumentException("Unknown tool class: " + toolClass.getName());
        }

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        params.put("properties", properties);
        params.put("required", required);
        return params;
    }

    private static Map<String, Object> typeWithDescription(String type, String description) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("description", description);
        return m;
    }
}
