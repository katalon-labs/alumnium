package ai.alumnium.accessibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ChromiumAccessibilityTreeTest {

    @Test
    void emptyResponseProducesEmptyString() {
        var tree = new ChromiumAccessibilityTree(new LinkedHashMap<>());
        assertEquals("", tree.toStr());
    }

    @Test
    void singleLeafNodeProducesSelfClosingXml() {
        // Mimic a CDP AXNode response with a single root.
        Map<String, Object> node = mapOf(
            "nodeId", 1,
            "parentId", null,
            "role", mapOf("value", "RootWebArea"),
            "name", mapOf("value", "Example")
        );
        Map<String, Object> response = mapOf("nodes", List.of(node));
        var tree = new ChromiumAccessibilityTree(response);

        String xml = tree.toStr();
        // Self-closing format with attributes — matches Python ET's output style.
        assertTrue(xml.contains("<RootWebArea"), "expected RootWebArea tag in: " + xml);
        assertTrue(xml.contains("raw_id=\"1\""), "expected raw_id attribute in: " + xml);
        assertTrue(xml.contains("name=\"Example\""), "expected name attribute in: " + xml);
        assertTrue(xml.endsWith("/>"), "leaf element should self-close: " + xml);
    }

    @Test
    void parentChildIndentationMatchesPythonElementTreeFormat() {
        Map<String, Object> child = mapOf(
            "nodeId", 2,
            "parentId", 1,
            "role", mapOf("value", "button"),
            "name", mapOf("value", "OK")
        );
        Map<String, Object> root = mapOf(
            "nodeId", 1,
            "parentId", null,
            "role", mapOf("value", "RootWebArea"),
            "childIds", List.of(2)
        );
        Map<String, Object> response = mapOf("nodes", List.of(root, child));
        var tree = new ChromiumAccessibilityTree(response);

        String xml = tree.toStr();

        // Python ET indent default is 2 spaces. The root has a newline + 2 spaces of text,
        // and the child has a newline (with 0 spaces) of tail (last child dedents).
        // Expected shape (with raw_id sequence):
        //   <RootWebArea raw_id="1" nodeId="1">\n  <button raw_id="2" nodeId="2" name="OK" />\n</RootWebArea>
        String expected =
            "<RootWebArea raw_id=\"1\" nodeId=\"1\">\n"
                + "  <button raw_id=\"2\" nodeId=\"2\" name=\"OK\" />\n"
                + "</RootWebArea>";
        assertEquals(expected, xml);
    }

    @Test
    void elementByIdRoundtrips() {
        Map<String, Object> child = mapOf(
            "nodeId", 2,
            "parentId", 1,
            "role", mapOf("value", "button"),
            "name", mapOf("value", "OK"),
            "backendDOMNodeId", 42
        );
        Map<String, Object> root = mapOf(
            "nodeId", 1,
            "parentId", null,
            "role", mapOf("value", "RootWebArea"),
            "childIds", List.of(2)
        );
        Map<String, Object> response = mapOf("nodes", List.of(root, child));
        var tree = new ChromiumAccessibilityTree(response);
        tree.toStr(); // forces serialization + assigns raw_ids

        var element = tree.elementById(2);
        assertEquals("button", element.type());
        assertEquals(Integer.valueOf(42), element.backendNodeId());
    }

    @Test
    void scopeToAreaSubsetsTree() {
        Map<String, Object> grandchild = mapOf(
            "nodeId", 3,
            "parentId", 2,
            "role", mapOf("value", "text"),
            "name", mapOf("value", "Hello"),
            "backendDOMNodeId", 100
        );
        Map<String, Object> child = mapOf(
            "nodeId", 2,
            "parentId", 1,
            "role", mapOf("value", "main"),
            "childIds", List.of(3),
            "backendDOMNodeId", 99
        );
        Map<String, Object> root = mapOf(
            "nodeId", 1,
            "parentId", null,
            "role", mapOf("value", "RootWebArea"),
            "childIds", List.of(2)
        );
        Map<String, Object> response = mapOf("nodes", List.of(root, child, grandchild));
        var tree = new ChromiumAccessibilityTree(response);
        tree.toStr();

        var scoped = tree.scopeToArea(2);
        String scopedXml = scoped.toStr();
        assertTrue(scopedXml.startsWith("<main"), "scoped tree should start at <main>: " + scopedXml);
        assertTrue(scopedXml.contains("<text"), "scoped tree should still contain descendants: " + scopedXml);
        assertTrue(!scopedXml.contains("RootWebArea"), "scoped tree should drop ancestors: " + scopedXml);
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
