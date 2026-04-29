package ai.alumnium.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import ai.alumnium.result.DoResult;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("system")
class TodoMvcSmokeTest extends SystemTestBase {

    @Test
    void addsTodoItemAndVerifiesIt() {
        var al = setupAlumni();

        navigate("https://todomvc.com/examples/react/dist/");

        DoResult result = al.doAction("type 'buy milk' into the new todo input, then press 'Enter'");
        assertNotNull(result);
        printSteps(result);

        String explanation = al.check("the todo list contains exactly one item, 'buy milk'");
        assertNotNull(explanation, "check() should return an explanation when it succeeds");

        Object count = al.get("number of todo items in the list");
        System.out.println("get(number of todo items) -> " + count);
        assertEquals(1, count);

        pass();
    }

    private static void printSteps(DoResult result) {
        System.out.println("---- DoResult ----");
        System.out.println("explanation: " + result.explanation());
        for (int i = 0; i < result.steps().size(); i++) {
            var step = result.steps().get(i);
            System.out.println("step " + (i + 1) + ": " + step.name());
            for (String tool : step.tools()) {
                System.out.println("  -> " + tool);
            }
        }
        System.out.println("------------------");
    }
}
