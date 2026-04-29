package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;
import ai.alumnium.exceptions.AlumniumException;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.lang.reflect.Constructor;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Base class for all tools. Mirrors {@code base_tool.py}.
 *
 * <p>Subclasses are constructed from a {@code Map} of arguments (the tool-call args returned
 * by the server) and execute by calling {@link #invoke(BaseDriver)}.
 */
public abstract class BaseTool {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Subclasses populate fields from a tool-call args map. */
    public abstract void hydrate(Map<String, Object> args);

    /** Execute the tool against a driver. */
    public abstract void invoke(BaseDriver driver);

    /**
     * Default repr — subclasses can override. Used in {@link #executeToolCall} to produce
     * the {@code "ClickTool(id=42)"} string equivalent.
     */
    public String repr(Map<String, Object> args) {
        String argsStr = args.entrySet().stream()
            .map(e -> e.getKey() + "='" + e.getValue() + "'")
            .collect(Collectors.joining(", "));
        return getClass().getSimpleName() + "(" + argsStr + ")";
    }

    /**
     * Mirrors {@code BaseTool.execute_tool_call} from {@code base_tool.py}. Constructs a tool
     * instance from a tool-call dict, invokes it on the driver, and returns the formatted
     * repr.
     */
    public static String executeToolCall(
        Map<String, Object> toolCall,
        Map<String, Class<? extends BaseTool>> tools,
        BaseDriver driver
    ) {
        String name = String.valueOf(toolCall.getOrDefault("name", ""));
        @SuppressWarnings("unchecked")
        Map<String, Object> args =
            (Map<String, Object>) toolCall.getOrDefault("args", new LinkedHashMap<>());

        Class<? extends BaseTool> toolClass = tools.get(name);
        if (toolClass == null) {
            throw new AlumniumException("Unknown tool: " + name);
        }

        BaseTool tool;
        try {
            Constructor<? extends BaseTool> ctor = toolClass.getDeclaredConstructor();
            tool = ctor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new AlumniumException(
                "Failed to instantiate tool " + name + " (needs no-arg constructor)", e);
        }
        tool.hydrate(args);
        tool.invoke(driver);
        return tool.repr(args);
    }
}
