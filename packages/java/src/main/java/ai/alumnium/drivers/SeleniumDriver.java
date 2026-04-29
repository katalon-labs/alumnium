package ai.alumnium.drivers;

import ai.alumnium.accessibility.ChromiumAccessibilityTree;
import ai.alumnium.exceptions.AlumniumException;
import ai.alumnium.tools.BaseTool;
import ai.alumnium.tools.ClickTool;
import ai.alumnium.tools.DragAndDropTool;
import ai.alumnium.tools.DragSliderTool;
import ai.alumnium.tools.ExecuteJavascriptTool;
import ai.alumnium.tools.HoverTool;
import ai.alumnium.tools.NavigateBackTool;
import ai.alumnium.tools.NavigateToUrlTool;
import ai.alumnium.tools.PressKeyTool;
import ai.alumnium.tools.PrintToPdfTool;
import ai.alumnium.tools.ScrollTool;
import ai.alumnium.tools.SwitchToNextTabTool;
import ai.alumnium.tools.SwitchToPreviousTabTool;
import ai.alumnium.tools.TypeTool;
import ai.alumnium.tools.UploadTool;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.openqa.selenium.By;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.remote.Augmenter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SeleniumDriver implements BaseDriver {

    private static final Logger logger = LoggerFactory.getLogger(SeleniumDriver.class);

    private static final String WAITER_SCRIPT = readResource("ai/alumnium/drivers/scripts/waiter.js");
    private static final String WAIT_FOR_SCRIPT = readResource("ai/alumnium/drivers/scripts/waitFor.js");

    private static final Set<Class<? extends BaseTool>> SUPPORTED_TOOLS = Set.of(
        ClickTool.class,
        DragAndDropTool.class,
        HoverTool.class,
        PressKeyTool.class,
        TypeTool.class,
        UploadTool.class
    );

    private final WebDriver driver;
    private final boolean fullPageScreenshot =
        Boolean.parseBoolean(System.getenv().getOrDefault("ALUMNIUM_FULL_PAGE_SCREENSHOT", "false"));
    private boolean autoswitchToNewTab = true;

    public SeleniumDriver(WebDriver driver) {
        this.driver = ensureCdpAvailable(driver);
    }

    private static WebDriver ensureCdpAvailable(WebDriver driver) {
        if (driver instanceof org.openqa.selenium.chromium.HasCdp) {
            return driver;
        }
        try {
            WebDriver augmented = new Augmenter().augment(driver);
            if (augmented instanceof org.openqa.selenium.chromium.HasCdp) {
                return augmented;
            }
        } catch (Exception ignored) {
            // fall through
        }
        throw new AlumniumException(
            "Driver does not support CDP. Selenium driver must be a Chromium-based driver "
                + "(ChromeDriver, EdgeDriver, or RemoteWebDriver augmented for Chrome).");
    }

    @Override
    public String platform() {
        return "chromium";
    }

    @Override
    public Set<Class<? extends BaseTool>> supportedTools() {
        return SUPPORTED_TOOLS;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ChromiumAccessibilityTree accessibilityTree() {
        driver.switchTo().defaultContent();
        waitForPageToLoad();

        // Phase 1: single-frame extraction (main frame only).
        // Cross-origin iframe and nested-frame support is deferred — see Python's
        // selenium_driver.py:_get_oopif_targets / _get_cross_origin_frame_nodes.
        Map<String, Object> response =
            executeCdp("Accessibility.getFullAXTree", Map.of());
        List<Map<String, Object>> nodes =
            (List<Map<String, Object>>) response.getOrDefault("nodes", new ArrayList<>());
        Map<String, Object> wrapped = new HashMap<>();
        wrapped.put("nodes", nodes);
        return new ChromiumAccessibilityTree(wrapped);
    }

    @Override
    public void click(int id) {
        WebElement element = (WebElement) findElement(id);
        runWithTabAutoswitch(() -> {
            try {
                new Actions(driver).moveToElement(element).click().perform();
            } catch (org.openqa.selenium.ElementNotInteractableException e) {
                element.click();
            }
        });
    }

    @Override
    public void dragSlider(int id, double value) {
        WebElement element = (WebElement) findElement(id);
        ((JavascriptExecutor) driver).executeScript(
            "arguments[0].value = arguments[1];"
                + "arguments[0].dispatchEvent(new Event('input', {bubbles: true}));"
                + "arguments[0].dispatchEvent(new Event('change', {bubbles: true}));",
            element,
            String.valueOf(value));
    }

    @Override
    public void dragAndDrop(int fromId, int toId) {
        WebElement from = (WebElement) findElement(fromId);
        WebElement to = (WebElement) findElement(toId);
        new Actions(driver).dragAndDrop(from, to).perform();
    }

    @Override
    public void hover(int id) {
        WebElement element = (WebElement) findElement(id);
        new Actions(driver).moveToElement(element).perform();
    }

    @Override
    public void pressKey(Key key) {
        runWithTabAutoswitch(() -> {
            CharSequence keys = switch (key) {
                case BACKSPACE -> Keys.BACK_SPACE;
                case ENTER -> Keys.ENTER;
                case ESCAPE -> Keys.ESCAPE;
                case TAB -> Keys.TAB;
            };
            new Actions(driver).sendKeys(keys).perform();
        });
    }

    @Override
    public void quit() {
        driver.quit();
    }

    @Override
    public void back() {
        driver.navigate().back();
    }

    @Override
    public void visit(String url) {
        driver.get(url);
    }

    @Override
    @SuppressWarnings("unchecked")
    public String screenshot() {
        if (fullPageScreenshot) {
            Map<String, Object> result = executeCdp(
                "Page.captureScreenshot",
                Map.of("format", "png", "captureBeyondViewport", true));
            return String.valueOf(result.get("data"));
        }
        return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64);
    }

    @Override
    public void scrollTo(int id) {
        WebElement element = (WebElement) findElement(id);
        ((JavascriptExecutor) driver)
            .executeScript("arguments[0].scrollIntoView();", element);
    }

    @Override
    public String title() {
        return driver.getTitle();
    }

    @Override
    public void type(int id, String text) {
        WebElement element = (WebElement) findElement(id);
        element.clear();
        element.sendKeys(text);
    }

    @Override
    public void upload(int id, List<String> paths) {
        WebElement element = (WebElement) findElement(id);
        element.sendKeys(String.join("\n", paths));
    }

    @Override
    public String url() {
        return driver.getCurrentUrl();
    }

    @Override
    public String app() {
        try {
            String host = URI.create(driver.getCurrentUrl()).getHost();
            return host != null ? host : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object findElement(int id) {
        var element = accessibilityTree().elementById(id);

        if (element.locatorInfo() != null) {
            // Cross-origin iframe synthetic node — not supported in Phase 1.
            throw new AlumniumException(
                "Cross-origin iframe element resolution is not supported yet.");
        }

        Integer backendNodeId = element.backendNodeId();
        if (backendNodeId == null) {
            throw new AlumniumException("No backendDOMNodeId for raw_id=" + id);
        }

        // Beware! (mirroring the Python comment)
        executeCdp("DOM.enable", Map.of());
        executeCdp("DOM.getFlattenedDocument", Map.of());
        Map<String, Object> nodeIdsResp = executeCdp(
            "DOM.pushNodesByBackendIdsToFrontend",
            Map.of("backendNodeIds", List.of(backendNodeId)));
        List<Object> nodeIds = (List<Object>) nodeIdsResp.get("nodeIds");
        Object nodeId = nodeIds.get(0);

        executeCdp(
            "DOM.setAttributeValue",
            Map.of(
                "nodeId", nodeId,
                "name", "data-alumnium-id",
                "value", String.valueOf(backendNodeId)));

        WebElement webElement = driver.findElement(
            By.cssSelector("[data-alumnium-id='" + backendNodeId + "']"));

        executeCdp(
            "DOM.removeAttribute",
            Map.of("nodeId", nodeId, "name", "data-alumnium-id"));

        return webElement;
    }

    @Override
    public void executeScript(String script) {
        ((JavascriptExecutor) driver).executeScript(script);
    }

    @Override
    public void switchToNextTab() {
        var handles = new ArrayList<>(driver.getWindowHandles());
        if (handles.size() <= 1) return;
        int currentIndex = handles.indexOf(driver.getWindowHandle());
        int nextIndex = Math.floorMod(currentIndex + 1, handles.size());
        driver.switchTo().window(handles.get(nextIndex));
    }

    @Override
    public void switchToPreviousTab() {
        var handles = new ArrayList<>(driver.getWindowHandles());
        if (handles.size() <= 1) return;
        int currentIndex = handles.indexOf(driver.getWindowHandle());
        int prevIndex = Math.floorMod(currentIndex - 1, handles.size());
        driver.switchTo().window(handles.get(prevIndex));
    }

    @Override
    @SuppressWarnings("unchecked")
    public void printToPdf(String filepath) {
        Map<String, Object> result = executeCdp("Page.printToPDF", Map.of());
        try {
            byte[] data = Base64.getDecoder().decode(String.valueOf(result.get("data")));
            java.nio.file.Files.write(java.nio.file.Path.of(filepath), data);
        } catch (IOException e) {
            throw new AlumniumException("Failed to write PDF: " + filepath, e);
        }
    }

    private Map<String, Object> executeCdp(String cmd, Map<String, Object> args) {
        try {
            return ((org.openqa.selenium.chromium.HasCdp) driver).executeCdpCommand(cmd, args);
        } catch (ClassCastException e) {
            throw new AlumniumException("Driver lost CDP capability", e);
        }
    }

    private void waitForPageToLoad() {
        try {
            ((JavascriptExecutor) driver).executeScript(WAITER_SCRIPT);
            Object error = ((JavascriptExecutor) driver).executeAsyncScript(WAIT_FOR_SCRIPT);
            if (error != null) {
                logger.debug("Failed to wait for page to load: {}", error);
            }
        } catch (Exception e) {
            logger.debug("waitForPageToLoad failed: {}", e.getMessage());
        }
    }

    private void runWithTabAutoswitch(Runnable action) {
        if (!autoswitchToNewTab) {
            action.run();
            return;
        }
        var beforeHandles = new ArrayList<>(driver.getWindowHandles());
        action.run();
        var afterHandles = new ArrayList<>(driver.getWindowHandles());
        afterHandles.removeAll(beforeHandles);
        if (!afterHandles.isEmpty()) {
            String lastHandle = afterHandles.get(afterHandles.size() - 1);
            if (!lastHandle.equals(driver.getWindowHandle())) {
                driver.switchTo().window(lastHandle);
            }
        }
    }

    private static String readResource(String path) {
        try (InputStream in =
            SeleniumDriver.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new AlumniumException("Missing resource: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AlumniumException("Failed to read resource: " + path, e);
        }
    }

    // Suppress unused-warning on these for now — kept for future use.
    @SuppressWarnings("unused")
    private static Map<String, Object> orderedMap(Object... kv) {
        var m = new LinkedHashMap<String, Object>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @SuppressWarnings("unused")
    private void touchCapabilities() {
        if (driver instanceof HasCapabilities hc) {
            logger.debug("Driver capabilities: {}", hc.getCapabilities());
        }
    }
}
