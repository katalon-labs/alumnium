package ai.alumnium.accessibility;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Java port of {@code chromium_accessibility_tree.py}.
 *
 * <p>The serialized XML format must match Python's {@code xml.etree.ElementTree.tostring(...)}
 * output byte-for-byte so the server receives identical input. We build the XML manually
 * (no DOM library) to keep full control over attribute ordering, self-closing format, and
 * indentation.
 */
public final class ChromiumAccessibilityTree implements BaseAccessibilityTree {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Map<String, Object> cdpResponse;
    private int nextRawId = 0;
    private String raw;
    private final Map<Integer, List<Integer>> frameChainMap = new HashMap<>();

    @SuppressWarnings("unchecked")
    public ChromiumAccessibilityTree(Map<String, Object> cdpResponse) {
        this.cdpResponse = cdpResponse != null ? cdpResponse : new HashMap<>();
    }

    private ChromiumAccessibilityTree(String preComputedXml) {
        this.cdpResponse = new HashMap<>();
        this.raw = preComputedXml;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String toStr() {
        if (raw != null) {
            return raw;
        }

        List<Map<String, Object>> nodes = (List<Map<String, Object>>) cdpResponse.get("nodes");
        if (nodes == null || nodes.isEmpty()) {
            raw = "";
            return raw;
        }

        Map<Object, Map<String, Object>> nodeLookup = new HashMap<>();
        for (Map<String, Object> node : nodes) {
            nodeLookup.put(node.get("nodeId"), node);
        }

        Map<Object, List<Map<String, Object>>> iframeChildren = new HashMap<>();
        List<Map<String, Object>> trueRoots = new ArrayList<>();

        for (Map<String, Object> node : nodes) {
            if (node.get("parentId") == null) {
                Object parentIframeId = node.get("_parent_iframe_backend_node_id");
                if (parentIframeId != null) {
                    iframeChildren
                        .computeIfAbsent(parentIframeId, k -> new ArrayList<>())
                        .add(node);
                } else {
                    trueRoots.add(node);
                }
            }
        }

        StringBuilder out = new StringBuilder();
        for (Map<String, Object> root : trueRoots) {
            XmlNode xml = nodeToXml(root, nodeLookup, iframeChildren);
            indentInPlace(xml, 0);
            xml.serialize(out);
        }

        raw = out.toString();
        return raw;
    }

    @SuppressWarnings("unchecked")
    private XmlNode nodeToXml(
        Map<String, Object> node,
        Map<Object, Map<String, Object>> nodeLookup,
        Map<Object, List<Map<String, Object>>> iframeChildren
    ) {
        Object roleObj = node.get("role");
        String role = "unknown";
        if (roleObj instanceof Map<?, ?> m && m.get("value") != null) {
            role = String.valueOf(m.get("value"));
        }

        XmlNode elem = new XmlNode(role);

        nextRawId++;
        int rawId = nextRawId;
        elem.setAttr("raw_id", String.valueOf(rawId));

        Object frameChain = node.get("_frame_chain");
        if (frameChain instanceof List<?> list) {
            List<Integer> typedChain = new ArrayList<>();
            for (Object o : list) {
                typedChain.add(((Number) o).intValue());
            }
            frameChainMap.put(rawId, typedChain);
        }

        if (node.containsKey("backendDOMNodeId")) {
            elem.setAttr("backendDOMNodeId", String.valueOf(node.get("backendDOMNodeId")));
        }
        if (node.containsKey("nodeId")) {
            elem.setAttr("nodeId", String.valueOf(node.get("nodeId")));
        }
        if (node.containsKey("ignored")) {
            elem.setAttr("ignored", boolStr(node.get("ignored")));
        }

        if (Boolean.TRUE.equals(node.get("_playwright_node"))) {
            elem.setAttr("_playwright_node", "true");
        }
        Object locatorInfo = node.get("_locator_info");
        if (locatorInfo != null) {
            try {
                elem.setAttr("_locator_info", MAPPER.writeValueAsString(locatorInfo));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException(e);
            }
        }
        Object frameUrl = node.get("_frame_url");
        if (frameUrl != null) {
            elem.setAttr("_frame_url", String.valueOf(frameUrl));
        }

        Object nameObj = node.get("name");
        if (nameObj instanceof Map<?, ?> nameMap && nameMap.containsKey("value")) {
            elem.setAttr("name", String.valueOf(nameMap.get("value")));
        }

        Object propsObj = node.get("properties");
        if (propsObj instanceof List<?> propsList) {
            for (Object propObj : propsList) {
                if (!(propObj instanceof Map<?, ?> prop)) continue;
                String propName = prop.get("name") == null ? "" : String.valueOf(prop.get("name"));
                Object propValue = prop.get("value");
                if (propValue instanceof Map<?, ?> pvm) {
                    if (pvm.containsKey("value")) {
                        elem.setAttr(propName, boolStr(pvm.get("value")));
                    } else {
                        elem.setAttr(propName, "");
                    }
                } else {
                    elem.setAttr(propName, boolStr(propValue));
                }
            }
        }

        Object childIdsObj = node.get("childIds");
        if (childIdsObj instanceof List<?> childIds) {
            for (Object childId : childIds) {
                Map<String, Object> child = nodeLookup.get(childId);
                if (child != null) {
                    elem.addChild(nodeToXml(child, nodeLookup, iframeChildren));
                }
            }
        }

        Object backendNodeId = node.get("backendDOMNodeId");
        if (backendNodeId != null && iframeChildren.containsKey(backendNodeId)) {
            for (Map<String, Object> childRoot : iframeChildren.get(backendNodeId)) {
                elem.addChild(nodeToXml(childRoot, nodeLookup, iframeChildren));
            }
        }

        return elem;
    }

    private static String boolStr(Object value) {
        if (value instanceof Boolean b) return b ? "true" : "false";
        return String.valueOf(value);
    }

    /**
     * Mirror of Python's {@code xml.etree.ElementTree.indent(elem, space="  ")}.
     *
     * <p>Adds whitespace text/tail to elements:
     *
     * <ul>
     *   <li>Elements with children get a newline + indent before each child
     *   <li>The closing tag is indented one level less than the children
     *   <li>Leaf elements are unaffected
     * </ul>
     */
    private static void indentInPlace(XmlNode elem, int level) {
        if (elem.children.isEmpty()) return;

        String childIndent = "\n" + "  ".repeat(level + 1);
        String parentIndent = "\n" + "  ".repeat(level);

        if (elem.text == null || elem.text.isBlank()) {
            elem.text = childIndent;
        }
        int last = elem.children.size() - 1;
        for (int i = 0; i <= last; i++) {
            XmlNode child = elem.children.get(i);
            indentInPlace(child, level + 1);
            if (child.tail == null || child.tail.isBlank()) {
                child.tail = (i == last) ? parentIndent : childIndent;
            }
        }
    }

    @Override
    public AccessibilityElement elementById(int rawId) {
        XmlNode element = findByRawId(parseToTree(), rawId);
        if (element == null) {
            throw new IllegalArgumentException("No element with raw_id=" + rawId + " found");
        }
        AccessibilityElement out = new AccessibilityElement().type(element.tag);

        if ("true".equals(element.attrs.get("_playwright_node"))) {
            String frameUrl = element.attrs.get("_frame_url");
            Map<String, Object> info = new HashMap<>();
            if (frameUrl != null) {
                info.put("_synthetic_frame", true);
                info.put("_frame_url", frameUrl);
                return out.locatorInfo(info);
            }
            String locatorInfoStr = element.attrs.get("_locator_info");
            if (locatorInfoStr != null) {
                try {
                    info = MAPPER.readValue(locatorInfoStr, Map.class);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
            return out.locatorInfo(info);
        }

        String backendNodeIdStr = element.attrs.get("backendDOMNodeId");
        if (backendNodeIdStr == null) {
            throw new IllegalStateException(
                "Element with raw_id=" + rawId + " has no backendDOMNodeId attribute");
        }
        out.backendNodeId(Integer.parseInt(backendNodeIdStr));
        out.frameChain(frameChainMap.get(rawId));
        return out;
    }

    @Override
    public BaseAccessibilityTree scopeToArea(int rawId) {
        XmlNode root = parseToTree();
        XmlNode target = findByRawId(root, rawId);
        if (target == null) {
            return this;
        }
        StringBuilder out = new StringBuilder();
        indentInPlace(target, 0);
        target.serialize(out);
        return new ChromiumAccessibilityTree(out.toString());
    }

    private XmlNode parseToTree() {
        // Re-parse the serialized XML into a tree of XmlNodes for lookup.
        // Wrap multi-root in a synthetic <root> first.
        String xml = toStr();
        XmlParser parser = new XmlParser("<root>" + xml + "</root>");
        return parser.parse();
    }

    private static XmlNode findByRawId(XmlNode elem, int rawId) {
        String target = String.valueOf(rawId);
        if (target.equals(elem.attrs.get("raw_id"))) {
            return elem;
        }
        for (XmlNode child : elem.children) {
            XmlNode result = findByRawId(child, rawId);
            if (result != null) return result;
        }
        return null;
    }

    /** Minimal XML node — preserves attribute insertion order, mirrors Python ET. */
    private static final class XmlNode {
        final String tag;
        final LinkedHashMap<String, String> attrs = new LinkedHashMap<>();
        final List<XmlNode> children = new ArrayList<>();
        String text;
        String tail;

        XmlNode(String tag) {
            this.tag = tag;
        }

        void setAttr(String key, String value) {
            attrs.put(key, value);
        }

        void addChild(XmlNode child) {
            children.add(child);
        }

        void serialize(StringBuilder out) {
            out.append('<').append(tag);
            for (Map.Entry<String, String> e : attrs.entrySet()) {
                out.append(' ')
                    .append(e.getKey())
                    .append("=\"")
                    .append(escapeAttr(e.getValue()))
                    .append('"');
            }
            if (children.isEmpty() && (text == null || text.isEmpty())) {
                // Python ET emits `<tag />` (with space) for empty elements
                out.append(" />");
            } else {
                out.append('>');
                if (text != null) out.append(escapeText(text));
                for (XmlNode child : children) {
                    child.serialize(out);
                }
                out.append("</").append(tag).append('>');
            }
            if (tail != null) out.append(escapeText(tail));
        }

        private static String escapeAttr(String s) {
            StringBuilder b = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '&' -> b.append("&amp;");
                    case '<' -> b.append("&lt;");
                    case '>' -> b.append("&gt;");
                    case '"' -> b.append("&quot;");
                    case '\n' -> b.append("&#10;");
                    case '\r' -> b.append("&#13;");
                    case '\t' -> b.append("&#9;");
                    default -> b.append(c);
                }
            }
            return b.toString();
        }

        private static String escapeText(String s) {
            StringBuilder b = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '&' -> b.append("&amp;");
                    case '<' -> b.append("&lt;");
                    case '>' -> b.append("&gt;");
                    default -> b.append(c);
                }
            }
            return b.toString();
        }
    }

    /**
     * Tiny XML parser sufficient to round-trip {@link XmlNode} output. Only used to support
     * {@code elementById} and {@code scopeToArea} re-parsing of our own serialized output.
     */
    private static final class XmlParser {
        private final String src;
        private int pos = 0;

        XmlParser(String src) {
            this.src = src;
        }

        XmlNode parse() {
            skipWs();
            return parseElement();
        }

        private XmlNode parseElement() {
            expect('<');
            String tag = readUntil(c -> c == ' ' || c == '/' || c == '>' || c == '\n' || c == '\t');
            XmlNode node = new XmlNode(tag);

            while (true) {
                skipWs();
                if (peek() == '/') {
                    pos++;
                    expect('>');
                    return node;
                }
                if (peek() == '>') {
                    pos++;
                    break;
                }
                String attrName = readUntil(c -> c == '=' || c == ' ' || c == '\t' || c == '\n');
                skipWs();
                expect('=');
                skipWs();
                expect('"');
                String attrValue = readAttrValue();
                expect('"');
                node.setAttr(attrName, attrValue);
            }

            // children + text
            StringBuilder textBuf = new StringBuilder();
            while (true) {
                if (pos >= src.length()) break;
                if (peek() == '<') {
                    if (pos + 1 < src.length() && src.charAt(pos + 1) == '/') {
                        if (textBuf.length() > 0) {
                            node.text = textBuf.toString();
                            textBuf.setLength(0);
                        }
                        pos += 2;
                        readUntil(c -> c == '>');
                        expect('>');
                        return node;
                    } else {
                        if (textBuf.length() > 0 && node.children.isEmpty()) {
                            node.text = textBuf.toString();
                            textBuf.setLength(0);
                        } else if (textBuf.length() > 0 && !node.children.isEmpty()) {
                            node.children.get(node.children.size() - 1).tail = textBuf.toString();
                            textBuf.setLength(0);
                        }
                        node.children.add(parseElement());
                    }
                } else {
                    textBuf.append(readChar());
                }
            }
            if (textBuf.length() > 0 && !node.children.isEmpty()) {
                node.children.get(node.children.size() - 1).tail = textBuf.toString();
            }
            return node;
        }

        private String readAttrValue() {
            StringBuilder b = new StringBuilder();
            while (pos < src.length() && src.charAt(pos) != '"') {
                if (src.charAt(pos) == '&') {
                    int semi = src.indexOf(';', pos);
                    if (semi > 0) {
                        String entity = src.substring(pos + 1, semi);
                        switch (entity) {
                            case "amp" -> b.append('&');
                            case "lt" -> b.append('<');
                            case "gt" -> b.append('>');
                            case "quot" -> b.append('"');
                            case "#10" -> b.append('\n');
                            case "#13" -> b.append('\r');
                            case "#9" -> b.append('\t');
                            default -> b.append('&').append(entity).append(';');
                        }
                        pos = semi + 1;
                        continue;
                    }
                }
                b.append(src.charAt(pos++));
            }
            return b.toString();
        }

        private void expect(char c) {
            if (pos >= src.length() || src.charAt(pos) != c) {
                throw new IllegalStateException(
                    "XML parse: expected '" + c + "' at pos " + pos);
            }
            pos++;
        }

        private void skipWs() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
        }

        private char peek() {
            return pos < src.length() ? src.charAt(pos) : '\0';
        }

        private char readChar() {
            return src.charAt(pos++);
        }

        private String readUntil(java.util.function.IntPredicate stop) {
            int start = pos;
            while (pos < src.length() && !stop.test(src.charAt(pos))) {
                pos++;
            }
            return src.substring(start, pos);
        }
    }
}
