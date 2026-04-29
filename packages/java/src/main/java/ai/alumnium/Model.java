package ai.alumnium;

import java.util.EnumMap;
import java.util.Map;

public final class Model {
    private static final Map<Provider, String> DEFAULT_NAMES = new EnumMap<>(Provider.class);

    static {
        DEFAULT_NAMES.put(Provider.AZURE_FOUNDRY, "gpt-5-nano");
        DEFAULT_NAMES.put(Provider.AZURE_OPENAI, "gpt-5-nano");
        DEFAULT_NAMES.put(Provider.ANTHROPIC, "claude-haiku-4-5-20251001");
        DEFAULT_NAMES.put(Provider.AWS_ANTHROPIC, "us.anthropic.claude-haiku-4-5-20251001-v1:0");
        DEFAULT_NAMES.put(Provider.AWS_META, "us.meta.llama4-maverick-17b-instruct-v1:0");
        DEFAULT_NAMES.put(Provider.CODEX, "gpt-5.4-mini");
        DEFAULT_NAMES.put(Provider.DEEPSEEK, "deepseek-reasoner");
        DEFAULT_NAMES.put(Provider.GITHUB, "gpt-4o-mini");
        DEFAULT_NAMES.put(Provider.GOOGLE, "gemini-3.1-flash-lite-preview");
        DEFAULT_NAMES.put(Provider.MISTRALAI, "mistral-medium-2505");
        DEFAULT_NAMES.put(Provider.OLLAMA, "qwen3.6");
        DEFAULT_NAMES.put(Provider.OPENAI, "gpt-5-nano-2025-08-07");
        DEFAULT_NAMES.put(Provider.XAI, "grok-4-1-fast-reasoning");
    }

    private final Provider provider;
    private final String name;

    public Model(Provider provider, String name) {
        this.provider = provider != null ? provider : Provider.OPENAI;
        this.name = name != null ? name : DEFAULT_NAMES.getOrDefault(this.provider, "");
    }

    public Provider provider() {
        return provider;
    }

    public String name() {
        return name;
    }

    public static Model fromString(String model) {
        String lower = model.toLowerCase();
        int slash = lower.indexOf('/');
        String providerStr = slash < 0 ? lower : lower.substring(0, slash);
        String nameStr = slash < 0 ? null : lower.substring(slash + 1);
        return new Model(Provider.fromValue(providerStr), nameStr);
    }

    public static Model fromEnv() {
        String env = System.getenv("ALUMNIUM_MODEL");
        String raw = env != null ? env.toLowerCase() : "";
        int slash = raw.indexOf('/');
        String providerStr = slash < 0 ? raw : raw.substring(0, slash);
        String nameStr = slash < 0 ? null : raw.substring(slash + 1);

        if (providerStr.isEmpty() && System.getenv("GITHUB_ACTIONS") != null) {
            providerStr = "github";
        }
        if (providerStr.isEmpty()) {
            return null;
        }
        return new Model(Provider.fromValue(providerStr), nameStr);
    }

    @Override
    public String toString() {
        return provider.value() + "/" + name;
    }
}
