package ai.alumnium.exceptions;

public class AlumniumException extends RuntimeException {
    public AlumniumException(String message) {
        super(message);
    }

    public AlumniumException(String message, Throwable cause) {
        super(message, cause);
    }
}
