package ai.alumnium.client;

import ai.alumnium.exceptions.AlumniumException;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mirror of the server-spawn behaviour in {@code http_client.py:_resolve_url}.
 *
 * <p>If the user provides a URL (or sets {@code ALUMNIUM_SERVER_URL}), we just use it. Otherwise
 * we pick a free port, spawn the {@code alumnium} CLI binary as a daemon, and register a JVM
 * shutdown hook to stop it.
 *
 * <p>The {@code alumnium} binary must be on {@code PATH} — same constraint as Python's
 * {@code alumnium-cli} package.
 */
public final class ServerLifecycle {

    private static final Logger logger = LoggerFactory.getLogger(ServerLifecycle.class);
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int HEALTH_TIMEOUT_MS = 30_000;

    private final String userProvidedUrl;
    private Process process;
    private String resolvedUrl;
    private Thread shutdownHook;

    public ServerLifecycle(String userProvidedUrl) {
        if (userProvidedUrl == null || userProvidedUrl.isBlank()) {
            this.userProvidedUrl = System.getenv("ALUMNIUM_SERVER_URL");
        } else {
            this.userProvidedUrl = userProvidedUrl;
        }
    }

    public String resolveUrl() {
        if (resolvedUrl != null) return resolvedUrl;

        if (userProvidedUrl != null && !userProvidedUrl.isBlank()) {
            resolvedUrl = stripTrailingSlash(userProvidedUrl);
            logger.info("Using HTTP client with server: {}", resolvedUrl);
            return resolvedUrl;
        }

        int port = pickFreePort();
        spawnServer(port);
        resolvedUrl = "http://" + DEFAULT_HOST + ":" + port;
        logger.info("Using HTTP client with auto-managed local server: {}", resolvedUrl);
        return resolvedUrl;
    }

    public boolean isManaged() {
        return process != null;
    }

    public synchronized void stop() {
        if (process == null) return;
        try {
            process.destroy();
            if (!process.waitFor(java.time.Duration.ofSeconds(5).toMillis(),
                java.util.concurrent.TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
        process = null;
        if (shutdownHook != null) {
            try {
                Runtime.getRuntime().removeShutdownHook(shutdownHook);
            } catch (IllegalStateException ignored) {
                // JVM already shutting down
            }
            shutdownHook = null;
        }
    }

    private void spawnServer(int port) {
        List<String> command = new ArrayList<>();
        command.add("alumnium");
        command.add("server");
        command.add("--host");
        command.add(DEFAULT_HOST);
        command.add("--port");
        command.add(String.valueOf(port));

        ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new AlumniumException(
                "Could not spawn `alumnium server`. Install the CLI globally with "
                    + "`npm install -g alumnium` or set ALUMNIUM_SERVER_URL to point at an existing server.",
                e);
        }

        // drain stdout/stderr so the process doesn't block on a full pipe
        startDrain(process.getInputStream());

        shutdownHook = new Thread(this::stop, "alumnium-server-shutdown");
        Runtime.getRuntime().addShutdownHook(shutdownHook);

        waitForHealth(port);
    }

    private static void startDrain(InputStream in) {
        Thread t = new Thread(() -> {
            try (var reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    logger.debug("[alumnium-server] {}", line);
                }
            } catch (IOException ignored) {
                // process ended
            }
        }, "alumnium-server-stdout");
        t.setDaemon(true);
        t.start();
    }

    private void waitForHealth(int port) {
        long deadline = System.currentTimeMillis() + HEALTH_TIMEOUT_MS;
        URI healthUri = URI.create("http://" + DEFAULT_HOST + ":" + port + "/v1/health");
        while (System.currentTimeMillis() < deadline) {
            if (process != null && !process.isAlive()) {
                throw new AlumniumException(
                    "alumnium server exited before becoming healthy (exit code "
                        + process.exitValue() + ")");
            }
            try {
                HttpURLConnection conn = (HttpURLConnection) healthUri.toURL().openConnection();
                conn.setConnectTimeout(500);
                conn.setReadTimeout(500);
                int code = conn.getResponseCode();
                conn.disconnect();
                if (code >= 200 && code < 300) return;
            } catch (IOException ignored) {
                // not ready yet
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AlumniumException("Interrupted while waiting for server health");
            }
        }
        throw new AlumniumException(
            "alumnium server failed to become healthy within " + HEALTH_TIMEOUT_MS + "ms");
    }

    private static int pickFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new AlumniumException("Could not pick free port for local server", e);
        }
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
