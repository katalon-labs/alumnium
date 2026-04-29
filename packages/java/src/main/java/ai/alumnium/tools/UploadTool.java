package ai.alumnium.tools;

import ai.alumnium.drivers.BaseDriver;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class UploadTool extends BaseTool {

    public static final String DESCRIPTION =
        "Upload one or more files using a button that opens a file chooser. "
            + "This tool automatically clicks the button, DO NOT use ClickTool for that.";

    private static final Pattern ESCAPED_SLASH = Pattern.compile("\\\\+/");

    private int id;
    private List<String> paths;

    @Override
    @SuppressWarnings("unchecked")
    public void hydrate(Map<String, Object> args) {
        this.id = ((Number) args.get("id")).intValue();
        Object rawPaths = args.get("paths");
        if (rawPaths instanceof List<?> list) {
            this.paths = new ArrayList<>(list.size());
            for (Object p : list) {
                this.paths.add(String.valueOf(p));
            }
        } else {
            this.paths = List.of(String.valueOf(rawPaths));
        }
    }

    @Override
    public void invoke(BaseDriver driver) {
        driver.upload(id, normalize(paths));
    }

    private static List<String> normalize(List<String> paths) {
        // Mirrors Python's UploadTool._normalize_paths: planner often "escapes" paths
        // with backslashes and surrounds them with quotes.
        List<String> out = new ArrayList<>(paths.size());
        for (String path : paths) {
            String stripped = ESCAPED_SLASH.matcher(path).replaceAll("/");
            stripped = stripQuotes(stripped).strip();
            out.add(stripped);
        }
        return out;
    }

    private static String stripQuotes(String s) {
        int start = 0;
        int end = s.length();
        if (start < end && (s.charAt(start) == '"' || s.charAt(start) == '\'')) start++;
        if (end > start && (s.charAt(end - 1) == '"' || s.charAt(end - 1) == '\'')) end--;
        return s.substring(start, end);
    }
}
