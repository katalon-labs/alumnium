package ai.alumnium.drivers;

public enum Key {
    BACKSPACE("Backspace"),
    ENTER("Enter"),
    ESCAPE("Escape"),
    TAB("Tab");

    private final String value;

    Key(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Key fromValue(String value) {
        for (Key k : values()) {
            if (k.value.equals(value)) {
                return k;
            }
        }
        throw new IllegalArgumentException("Unknown key: " + value);
    }
}
