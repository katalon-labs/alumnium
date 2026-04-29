package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Port of {@code calculator.test.ts}. Exercises repeated {@code ClickTool} for digits and
 * operators, then {@code get()} returning an {@code Integer}.
 */
@Tag("system")
class CalculatorTest extends SystemTestBase {

    private static final String CALCULATOR_URL = "https://seleniumbase.io/apps/calculator";

    @Test
    void addition() {
        var al = setupAlumni();
        navigate(CALCULATOR_URL);
        al.doAction("2 + 2 =");
        assertEquals(4, al.get("calculator result from textfield"));
        pass();
    }

    @Test
    void subtraction() {
        var al = setupAlumni();
        navigate(CALCULATOR_URL);
        al.doAction("5 - 3 =");
        assertEquals(2, al.get("calculator result from textfield"));
        pass();
    }

    @Test
    void multiplication() {
        var al = setupAlumni();
        navigate(CALCULATOR_URL);
        al.doAction("3 * 4 =");
        assertEquals(12, al.get("calculator result from textfield"));
        pass();
    }

    @Test
    void division() {
        var al = setupAlumni();
        navigate(CALCULATOR_URL);
        al.doAction("8 / 2 =");
        assertEquals(4, al.get("calculator result from textfield"));
        pass();
    }
}
