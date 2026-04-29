package ai.alumnium;

import ai.alumnium.accessibility.BaseAccessibilityTree;
import ai.alumnium.client.HttpClient;
import ai.alumnium.drivers.BaseDriver;
import ai.alumnium.exceptions.CheckFailedException;
import ai.alumnium.result.DoResult;
import ai.alumnium.result.DoStep;
import ai.alumnium.tools.BaseTool;

import dev.failsafe.Failsafe;
import dev.failsafe.RetryPolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Mirror of {@code area.py}. A scoped subtree of the accessibility tree on which {@code
 * do/check/get/find} can be invoked — useful for narrowing the agent's context.
 *
 * <p>Construct via {@link Alumni#area(String)} rather than directly.
 */
public final class Area {

    private final int id;
    private final String description;
    private final BaseDriver driver;
    private final BaseAccessibilityTree accessibilityTree;
    private final Map<String, Class<? extends BaseTool>> tools;
    private final HttpClient client;
    private final RetryPolicy<Object> retryPolicy;

    Area(
        int id,
        String description,
        BaseDriver driver,
        BaseAccessibilityTree accessibilityTree,
        Map<String, Class<? extends BaseTool>> tools,
        HttpClient client,
        RetryPolicy<Object> retryPolicy
    ) {
        this.id = id;
        this.description = description;
        this.driver = driver;
        this.accessibilityTree = accessibilityTree;
        this.tools = tools;
        this.client = client;
        this.retryPolicy = retryPolicy;
    }

    public int id() {
        return id;
    }

    public String description() {
        return description;
    }

    public DoResult doAction(String goal) {
        return Failsafe.with(retryPolicy).get(() -> doActionOnce(goal));
    }

    private DoResult doActionOnce(String goal) {
        String app = driver.app();
        var planResponse = client.planActions(goal, accessibilityTree.toStr(), app);
        String explanation = planResponse.getKey();
        List<String> steps = planResponse.getValue();

        List<DoStep> executedSteps = new ArrayList<>();
        for (String step : steps) {
            var actionResponse =
                client.executeAction(goal, step, accessibilityTree.toStr(), app);
            String actorExplanation = actionResponse.getKey();
            List<Map<String, Object>> actions = actionResponse.getValue();

            if (explanation.equals(goal)) {
                explanation = actorExplanation;
            }

            List<String> calledTools = new ArrayList<>();
            for (Map<String, Object> toolCall : actions) {
                calledTools.add(BaseTool.executeToolCall(toolCall, tools, driver));
            }
            executedSteps.add(new DoStep(step, calledTools));
        }
        return new DoResult(explanation, executedSteps);
    }

    public String check(String statement) {
        return check(statement, false);
    }

    public String check(String statement, boolean vision) {
        return Failsafe.with(retryPolicy).get(() -> checkOnce(statement, vision));
    }

    private String checkOnce(String statement, boolean vision) {
        var response = client.retrieve(
            "Is the following true or false - " + statement,
            accessibilityTree.toStr(),
            driver.title(),
            driver.url(),
            vision ? driver.screenshot() : null,
            driver.app());
        String explanation = response.getKey();
        Object value = response.getValue();
        if (value == null || Boolean.FALSE.equals(value)
            || (value instanceof String s && s.isEmpty())) {
            throw new CheckFailedException(explanation);
        }
        return explanation;
    }

    public Object get(String data) {
        return get(data, false);
    }

    public Object get(String data, boolean vision) {
        return Failsafe.with(retryPolicy).get(() -> getOnce(data, vision));
    }

    private Object getOnce(String data, boolean vision) {
        var response = client.retrieve(
            data,
            accessibilityTree.toStr(),
            driver.title(),
            driver.url(),
            vision ? driver.screenshot() : null,
            driver.app());
        String explanation = response.getKey();
        Object value = response.getValue();
        return value == null ? explanation : value;
    }

    public Object find(String description) {
        return Failsafe.with(retryPolicy).get(() -> findOnce(description));
    }

    private Object findOnce(String description) {
        Map<String, Object> response =
            client.findElement(description, accessibilityTree.toStr(), driver.app());
        int elementId = ((Number) response.get("id")).intValue();
        return driver.findElement(elementId);
    }
}
