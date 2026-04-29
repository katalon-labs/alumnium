package ai.alumnium.result;

import java.util.List;

public record DoResult(String explanation, List<DoStep> steps, String changes) {
    public DoResult(String explanation, List<DoStep> steps) {
        this(explanation, steps, "");
    }
}
