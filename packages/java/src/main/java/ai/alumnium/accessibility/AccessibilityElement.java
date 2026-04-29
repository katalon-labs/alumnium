package ai.alumnium.accessibility;

import java.util.List;
import java.util.Map;

public final class AccessibilityElement {
    private Integer id;
    private Integer backendNodeId;
    private String name;
    private String type;
    private List<Integer> frameChain;
    private Map<String, Object> locatorInfo;

    public AccessibilityElement() {}

    public Integer id() {
        return id;
    }

    public AccessibilityElement id(Integer id) {
        this.id = id;
        return this;
    }

    public Integer backendNodeId() {
        return backendNodeId;
    }

    public AccessibilityElement backendNodeId(Integer backendNodeId) {
        this.backendNodeId = backendNodeId;
        return this;
    }

    public String name() {
        return name;
    }

    public AccessibilityElement name(String name) {
        this.name = name;
        return this;
    }

    public String type() {
        return type;
    }

    public AccessibilityElement type(String type) {
        this.type = type;
        return this;
    }

    public List<Integer> frameChain() {
        return frameChain;
    }

    public AccessibilityElement frameChain(List<Integer> frameChain) {
        this.frameChain = frameChain;
        return this;
    }

    public Map<String, Object> locatorInfo() {
        return locatorInfo;
    }

    public AccessibilityElement locatorInfo(Map<String, Object> locatorInfo) {
        this.locatorInfo = locatorInfo;
        return this;
    }
}
