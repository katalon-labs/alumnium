package ai.alumnium;

public enum Provider {
    AZURE_OPENAI("azure_openai"),
    AZURE_FOUNDRY("azure_foundry"),
    ANTHROPIC("anthropic"),
    AWS_ANTHROPIC("aws_anthropic"),
    AWS_META("aws_meta"),
    CODEX("codex"),
    DEEPSEEK("deepseek"),
    GITHUB("github"),
    GOOGLE("google"),
    MISTRALAI("mistralai"),
    OLLAMA("ollama"),
    OPENAI("openai"),
    XAI("xai");

    private final String value;

    Provider(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Provider fromValue(String value) {
        for (Provider p : values()) {
            if (p.value.equals(value)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Unknown provider: " + value);
    }
}
