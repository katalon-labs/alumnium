package ai.alumnium;

import ai.alumnium.client.HttpClient;

/** Mirror of {@code cache.py}. Thin wrapper over the server's cache endpoints. */
public final class Cache {

    private final HttpClient client;

    public Cache(HttpClient client) {
        this.client = client;
    }

    public void save() {
        client.saveCache();
    }

    public void discard() {
        client.discardCache();
    }
}
