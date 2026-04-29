package ai.alumnium.exceptions;

/**
 * Thrown when {@code Alumni.check(...)} determines the statement is false.
 * The message contains the explanation returned by the server (mirrors Python's
 * {@code assert value, explanation}).
 */
public class CheckFailedException extends AlumniumException {
    public CheckFailedException(String explanation) {
        super(explanation);
    }
}
