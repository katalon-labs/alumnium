package ai.alumnium;

import ai.alumnium.client.HttpClient;
import ai.alumnium.drivers.BaseDriver;
import ai.alumnium.drivers.SeleniumDriver;
import ai.alumnium.exceptions.CheckFailedException;
import ai.alumnium.result.DoResult;
import ai.alumnium.result.DoStep;
import ai.alumnium.tools.BaseTool;

import dev.failsafe.Failsafe;
import dev.failsafe.RetryPolicy;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Java port of {@code alumni.py}. Phase 1 surface: {@code do} and {@code check} only.
 *
 * <p>Construct via the {@link #forSelenium(WebDriver)} builder.
 */
public final class Alumni {

    private static final Logger logger = LoggerFactory.getLogger(Alumni.class);

    private final BaseDriver driver;
    private final HttpClient client;
    private final Map<String, Class<? extends BaseTool>> tools;
    private final Model model;
    private final RetryPolicy<Object> retryPolicy;

    private Alumni(BaseDriver driver, HttpClient client, Map<String, Class<? extends BaseTool>> tools,
                   int retries, Duration delay) {
        this.driver = driver;
        this.client = client;
        this.tools = tools;
        this.model = client.model();
        this.retryPolicy = RetryPolicy.builder()
            .withMaxAttempts(retries)
            .withDelay(delay)
            .build();
        logger.info("Using model: {}/{}", model.provider().value(), model.name());
    }

    public static Builder forSelenium(WebDriver driver) {
        return new Builder(new SeleniumDriver(driver));
    }

    /** Result of {@link #doAction(String)} — mirrors Python's {@code DoResult}. */
    public DoResult doAction(String goal) {
        return Failsafe.with(retryPolicy).get(() -> doActionOnce(goal));
    }

    private DoResult doActionOnce(String goal) {
        String app = driver.app();
        var initialTree = driver.accessibilityTree();

        var planResponse = client.planActions(goal, initialTree.toStr(), app);
        String explanation = planResponse.getKey();
        List<String> steps = planResponse.getValue();

        List<DoStep> executedSteps = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            String step = steps.get(i);
            String treeStr = (i == 0) ? initialTree.toStr() : driver.accessibilityTree().toStr();

            var actionResponse = client.executeAction(goal, step, treeStr, app);
            String actorExplanation = actionResponse.getKey();
            List<Map<String, Object>> actions = actionResponse.getValue();

            // When planner is off, server returns the goal as explanation —
            // replace with the actor's reasoning.
            if (explanation.equals(goal)) {
                explanation = actorExplanation;
            }

            List<String> calledTools = new ArrayList<>();
            for (Map<String, Object> toolCall : actions) {
                String repr = BaseTool.executeToolCall(toolCall, tools, driver);
                calledTools.add(repr);
            }

            executedSteps.add(new DoStep(step, calledTools));
        }
        return new DoResult(explanation, executedSteps);
    }

    /**
     * Mirrors Python's {@code check}. Throws {@link CheckFailedException} if the server
     * returns a falsy result.
     */
    public String check(String statement) {
        return check(statement, false);
    }

    public String check(String statement, boolean vision) {
        return Failsafe.with(retryPolicy).get(() -> checkOnce(statement, vision));
    }

    private String checkOnce(String statement, boolean vision) {
        var response = client.retrieve(
            "Is the following true or false - " + statement,
            driver.accessibilityTree().toStr(),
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

    /**
     * Mirrors Python's {@code get}. Extracts requested data from the page using the same
     * statements endpoint as {@code check}. Returns the typed value when the server can
     * coerce it (Boolean, Integer, Double, String, or List of those); otherwise returns the
     * server's explanation string.
     *
     * <p>Result type matches Python's {@code Data} union — caller is responsible for
     * casting based on what they expect.
     */
    public Object get(String data) {
        return get(data, false);
    }

    public Object get(String data, boolean vision) {
        return Failsafe.with(retryPolicy).get(() -> getOnce(data, vision));
    }

    private Object getOnce(String data, boolean vision) {
        var response = client.retrieve(
            data,
            driver.accessibilityTree().toStr(),
            driver.title(),
            driver.url(),
            vision ? driver.screenshot() : null,
            driver.app());
        String explanation = response.getKey();
        Object value = response.getValue();
        return value == null ? explanation : value;
    }

    /**
     * Mirrors Python's {@code find}. Returns the native driver element (a Selenium
     * {@code WebElement} for {@link SeleniumDriver}). The caller casts as appropriate.
     */
    public Object find(String description) {
        return Failsafe.with(retryPolicy).get(() -> findOnce(description));
    }

    private Object findOnce(String description) {
        Map<String, Object> response =
            client.findElement(description, driver.accessibilityTree().toStr(), driver.app());
        int id = ((Number) response.get("id")).intValue();
        return driver.findElement(id);
    }

    /** Creates an {@link Area} scoped to a description-matched subtree of the page. */
    public Area area(String description) {
        var initialTree = driver.accessibilityTree();
        Map<String, Object> response =
            client.findArea(description, initialTree.toStr(), driver.app());
        int id = ((Number) response.get("id")).intValue();
        String explanation = String.valueOf(response.get("explanation"));
        return new Area(
            id,
            explanation,
            driver,
            initialTree.scopeToArea(id),
            tools,
            client,
            retryPolicy);
    }

    /** Adds a learning example for {@code goal} → {@code actions}. */
    public void learn(String goal, List<String> actions) {
        client.addExample(goal, actions);
    }

    /** Clears all learning examples for the current session. */
    public void clearLearnExamples() {
        client.clearExamples();
    }

    /** Session-wide stats (token counts, etc.) returned by the server. */
    public Map<String, Object> stats() {
        return client.stats();
    }

    /** Cache accessor — call {@code save()} or {@code discard()}. */
    public Cache cache() {
        return new Cache(client);
    }

    public void quit() {
        client.quit();
        driver.quit();
    }

    public Model model() {
        return model;
    }

    //region Builder

    public static final class Builder {
        private final BaseDriver driver;
        private Model model;
        private String url;
        private Boolean planner;
        private Set<String> excludeAttributes;
        private List<Class<? extends BaseTool>> extraTools = new ArrayList<>();
        private int retries = parseInt(System.getenv("ALUMNIUM_RETRIES"), 2);
        private Duration delay = Duration.ofMillis(
            (long) (parseDouble(System.getenv("ALUMNIUM_DELAY"), 0.5) * 1000));

        private Builder(BaseDriver driver) {
            this.driver = driver;
        }

        public Builder model(Model model) {
            this.model = model;
            return this;
        }

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder planner(boolean planner) {
            this.planner = planner;
            return this;
        }

        public Builder excludeAttributes(Set<String> excludeAttributes) {
            this.excludeAttributes = excludeAttributes;
            return this;
        }

        public Builder extraTools(List<Class<? extends BaseTool>> extraTools) {
            this.extraTools = new ArrayList<>(extraTools);
            return this;
        }

        public Builder retries(int retries) {
            this.retries = retries;
            return this;
        }

        public Builder delay(Duration delay) {
            this.delay = delay;
            return this;
        }

        public Alumni build() {
            boolean planner = this.planner != null
                ? this.planner
                : Boolean.parseBoolean(System.getenv().getOrDefault("ALUMNIUM_PLANNER", "true"));

            // Tool registry — driver supported + extras
            Map<String, Class<? extends BaseTool>> tools = new LinkedHashMap<>();
            for (var c : driver.supportedTools()) {
                tools.put(c.getSimpleName(), c);
            }
            for (var c : extraTools) {
                tools.put(c.getSimpleName(), c);
            }

            HttpClient client = new HttpClient(
                url, model, driver.platform(), tools, planner, excludeAttributes);

            return new Alumni(driver, client, tools, retries, delay);
        }

        private static int parseInt(String value, int defaultVal) {
            if (value == null || value.isBlank()) return defaultVal;
            try { return Integer.parseInt(value); } catch (NumberFormatException e) { return defaultVal; }
        }

        private static double parseDouble(String value, double defaultVal) {
            if (value == null || value.isBlank()) return defaultVal;
            try { return Double.parseDouble(value); } catch (NumberFormatException e) { return defaultVal; }
        }
    }

    //endregion
}
