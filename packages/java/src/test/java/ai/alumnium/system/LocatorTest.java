package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebElement;

/**
 * Port of {@code locator.test.ts}. Exercises {@link ai.alumnium.Alumni#find(String)},
 * which returns a native {@link WebElement} for direct Selenium interaction.
 */
@Tag("system")
class LocatorTest extends SystemTestBase {

    @Test
    void findsElements() {
        var al = setupAlumni();
        navigate("https://bonigarcia.dev/selenium-webdriver-java/web-form.html");

        WebElement textInput = (WebElement) al.find("text input");
        assertNotNull(textInput);
        textInput.sendKeys("Hello Alumnium!");

        WebElement textarea = (WebElement) al.find("textarea");
        assertNotNull(textarea);
        textarea.sendKeys("Testing the LocatorAgent");

        WebElement submitButton = (WebElement) al.find("submit button");
        assertNotNull(submitButton);
        submitButton.click();

        pass();
    }
}
