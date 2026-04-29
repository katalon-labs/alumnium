package ai.alumnium.system;

import ai.alumnium.Alumni;
import ai.alumnium.tools.BaseTool;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/**
 * Shared lifecycle for {@code @Tag("system")} tests. Mirrors {@code helpers.ts:useSetup} —
 * builds a Chrome driver, an {@link Alumni}, and on teardown saves or discards the cache
 * based on test outcome.
 *
 * <p>Subclasses call {@link #setupAlumni()} (with optional extra tools) inside the test
 * method when they need to register {@code extraTools}, since extras must be specified
 * before the session is created on the server.
 */
abstract class SystemTestBase {

    protected WebDriver driver;
    protected Alumni al;
    protected boolean passed;

    @BeforeEach
    void setupDriver() {
        ChromeOptions options = new ChromeOptions();
        if (System.getenv("CI") != null || "true".equals(System.getenv("ALUMNIUM_HEADLESS"))) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
            "--no-sandbox",
            "--disable-dev-shm-usage",
            "--disable-blink-features=AutomationControlled",
            "--window-size=1280,800");
        driver = new ChromeDriver(options);
        passed = false;
    }

    /** Build {@link Alumni} with the driver-default tool set. */
    protected Alumni setupAlumni() {
        return setupAlumni(List.of());
    }

    /** Build {@link Alumni} with extra tools registered. */
    protected Alumni setupAlumni(List<Class<? extends BaseTool>> extraTools) {
        var builder = Alumni.forSelenium(driver).extraTools(extraTools);
        String serverUrl = System.getenv("ALUMNIUM_SERVER_URL");
        if (serverUrl != null && !serverUrl.isBlank()) {
            builder = builder.url(serverUrl);
        }
        al = builder.build();
        return al;
    }

    /**
     * Resolves a URL the same way {@code helpers.ts:resolveUrl} does. Absolute URLs pass
     * through; relative paths are resolved to {@code file://} URLs under
     * {@code packages/python/examples/support/pages/}.
     */
    protected String resolveUrl(String url) {
        if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file://")) {
            return url;
        }
        Path repoRoot = findRepoRoot();
        Path page = repoRoot.resolve("packages/python/examples/support/pages").resolve(url);
        return "file://" + page.toAbsolutePath().normalize();
    }

    /** Convenience: resolve + navigate in one call. */
    protected void navigate(String url) {
        driver.get(resolveUrl(url));
    }

    private static Path findRepoRoot() {
        Path current = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 6 && current != null; i++) {
            if (current.resolve("packages/python").toFile().isDirectory()) {
                return current;
            }
            current = current.getParent();
        }
        // Fallback: assume we're in packages/java
        return Paths.get("").toAbsolutePath().resolve("../..").normalize();
    }

    /** Mark the test as passed for the cache lifecycle. */
    protected void pass() {
        passed = true;
    }

    @AfterEach
    void teardown() {
        try {
            if (al != null) {
                if (passed) {
                    try { al.cache().save(); } catch (Exception ignored) {}
                } else {
                    try { al.cache().discard(); } catch (Exception ignored) {}
                }
                try { al.quit(); } catch (Exception ignored) {}
            } else if (driver != null) {
                driver.quit();
            }
        } finally {
            al = null;
            driver = null;
        }
    }
}
