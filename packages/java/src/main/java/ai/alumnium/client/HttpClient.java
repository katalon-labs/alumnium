package ai.alumnium.client;

import ai.alumnium.Model;
import ai.alumnium.Provider;
import ai.alumnium.exceptions.AlumniumException;
import ai.alumnium.tools.BaseTool;
import ai.alumnium.tools.ToolSchemaConverter;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.hc.client5.http.classic.methods.HttpDelete;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Java port of {@code http_client.py}. Talks to the Alumnium HTTP server defined in
 * {@code packages/typescript/src/server/serverApp.ts}.
 */
public final class HttpClient implements AutoCloseable {

    private static final Logger logger = LoggerFactory.getLogger(HttpClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String baseUrl;
    private final CloseableHttpClient http;
    private final ServerLifecycle lifecycle;

    private String sessionId;
    private Model model;

    public HttpClient(
        String url,
        Model model,
        String platform,
        Map<String, Class<? extends BaseTool>> tools,
        boolean planner,
        Set<String> excludeAttributes
    ) {
        this.lifecycle = new ServerLifecycle(url);
        this.baseUrl = lifecycle.resolveUrl();
        this.http = HttpClients.custom()
            .setDefaultRequestConfig(
                RequestConfig.custom()
                    .setResponseTimeout(Timeout.ofSeconds(120))
                    .build())
            .build();

        List<Map<String, Object>> toolSchemas = ToolSchemaConverter.convertToolsToSchemas(tools);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tools", toolSchemas);
        payload.put("platform", platform);
        payload.put("planner", planner);
        payload.put("exclude_attributes", new ArrayList<>(excludeAttributes != null ? excludeAttributes : Set.of()));
        if (model != null) {
            payload.put("provider", model.provider().value());
            payload.put("name", model.name());
        }

        Map<String, Object> response = postJson("/v1/sessions", payload);
        this.sessionId = (String) response.get("session_id");
        this.model = Model.fromString((String) response.get("model"));
    }

    public Model model() {
        return model;
    }

    public Map<String, Object> getHealth() {
        return getJson("/v1/health");
    }

    public void quit() {
        try {
            if (sessionId != null) {
                deleteJson("/v1/sessions/" + sessionId);
                sessionId = null;
            }
        } catch (Exception e) {
            if (!lifecycle.isManaged()) throw new AlumniumException("Failed to close session", e);
            logger.debug("Skipping session cleanup: managed server already stopped");
        } finally {
            lifecycle.stop();
            try {
                http.close();
            } catch (IOException ignored) {
                // closing best-effort
            }
        }
    }

    public Map.Entry<String, List<String>> planActions(String goal, String accessibilityTree, String app) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("goal", goal);
        body.put("accessibility_tree", accessibilityTree);
        body.put("app", app);
        Map<String, Object> response = postJson("/v1/sessions/" + sessionId + "/plans", body);
        @SuppressWarnings("unchecked")
        List<String> steps = (List<String>) response.get("steps");
        return new AbstractMap.SimpleImmutableEntry<>((String) response.get("explanation"), steps);
    }

    public Map.Entry<String, List<Map<String, Object>>> executeAction(
        String goal, String step, String accessibilityTree, String app
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("goal", goal);
        body.put("step", step);
        body.put("accessibility_tree", accessibilityTree);
        body.put("app", app);
        Map<String, Object> response = postJson("/v1/sessions/" + sessionId + "/steps", body);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actions = (List<Map<String, Object>>) response.get("actions");
        return new AbstractMap.SimpleImmutableEntry<>((String) response.get("explanation"), actions);
    }

    public Map.Entry<String, Object> retrieve(
        String statement,
        String accessibilityTree,
        String title,
        String url,
        String screenshot,
        String app
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("statement", statement);
        body.put("accessibility_tree", accessibilityTree);
        body.put("title", title);
        body.put("url", url);
        body.put("screenshot", screenshot);
        body.put("app", app);
        Map<String, Object> response = postJson("/v1/sessions/" + sessionId + "/statements", body);
        return new AbstractMap.SimpleImmutableEntry<>(
            (String) response.get("explanation"),
            Typecasting.looselyTypecast(response.get("result")));
    }

    public Map<String, Object> findArea(String description, String accessibilityTree, String app) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("description", description);
        body.put("accessibility_tree", accessibilityTree);
        body.put("app", app);
        Map<String, Object> response = postJson("/v1/sessions/" + sessionId + "/areas", body);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", response.get("id"));
        out.put("explanation", response.get("explanation"));
        return out;
    }

    public Map<String, Object> findElement(String description, String accessibilityTree, String app) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("description", description);
        body.put("accessibility_tree", accessibilityTree);
        body.put("app", app);
        Map<String, Object> response = postJson("/v1/sessions/" + sessionId + "/elements", body);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> elements = (List<Map<String, Object>>) response.get("elements");
        return elements.get(0);
    }

    public String analyzeChanges(
        String beforeAccessibilityTree,
        String beforeUrl,
        String afterAccessibilityTree,
        String afterUrl,
        String app
    ) {
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("accessibility_tree", beforeAccessibilityTree);
        before.put("url", beforeUrl);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("accessibility_tree", afterAccessibilityTree);
        after.put("url", afterUrl);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("before", before);
        body.put("after", after);
        body.put("app", app);
        Map<String, Object> response = postJson("/v1/sessions/" + sessionId + "/changes", body);
        return String.valueOf(response.get("result"));
    }

    public void addExample(String goal, List<String> actions) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("goal", goal);
        body.put("actions", actions);
        postJson("/v1/sessions/" + sessionId + "/examples", body);
    }

    public void clearExamples() {
        deleteJson("/v1/sessions/" + sessionId + "/examples");
    }

    public void saveCache() {
        postJson("/v1/sessions/" + sessionId + "/caches", new LinkedHashMap<>());
    }

    public void discardCache() {
        deleteJson("/v1/sessions/" + sessionId + "/caches");
    }

    public Map<String, Object> stats() {
        return getJson("/v1/sessions/" + sessionId + "/stats");
    }

    @Override
    public void close() {
        quit();
    }

    //region transport

    private Map<String, Object> postJson(String path, Map<String, Object> body) {
        try {
            HttpPost req = new HttpPost(baseUrl + path);
            String json = MAPPER.writeValueAsString(body);
            req.setEntity(new StringEntity(json, ContentType.APPLICATION_JSON));
            return execute(req);
        } catch (IOException e) {
            throw new AlumniumException("HTTP POST failed: " + path, e);
        }
    }

    private Map<String, Object> getJson(String path) {
        try {
            return execute(new HttpGet(baseUrl + path));
        } catch (IOException e) {
            throw new AlumniumException("HTTP GET failed: " + path, e);
        }
    }

    private Map<String, Object> deleteJson(String path) {
        try {
            return execute(new HttpDelete(baseUrl + path));
        } catch (IOException e) {
            throw new AlumniumException("HTTP DELETE failed: " + path, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> execute(org.apache.hc.client5.http.classic.methods.HttpUriRequestBase req) throws IOException {
        return http.execute(req, response -> {
            int status = response.getCode();
            HttpEntity entity = response.getEntity();
            String body = entity == null ? "" : EntityUtils.toString(entity);
            if (status < 200 || status >= 300) {
                throw new AlumniumException(
                    "HTTP " + status + " from " + req.getMethod() + " " + req.getRequestUri()
                        + ": " + body);
            }
            if (body.isEmpty()) return Map.of();
            return MAPPER.readValue(body, Map.class);
        });
    }

    //endregion
}
