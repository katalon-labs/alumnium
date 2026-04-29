package ai.alumnium.accessibility;

public interface BaseAccessibilityTree {
    String toStr();

    AccessibilityElement elementById(int rawId);

    BaseAccessibilityTree scopeToArea(int rawId);
}
