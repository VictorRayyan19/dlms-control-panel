package jo.edu.zuj.dlms.api;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jo.edu.zuj.dlms.model.Computer;
import jo.edu.zuj.dlms.model.LabUser;
import jo.edu.zuj.dlms.model.LogEntry;
import jo.edu.zuj.dlms.model.Session;
import jo.edu.zuj.dlms.model.Summary;

/**
 * REST client for the DLMS server.
 *
 * Every request carries the API key in the {@code X-API-Key} header.
 * After login, the server's session token is also sent as {@code Authorization: Bearer}.
 * The panel never stores the admin's password; it is only forwarded once to /auth/login.
 */
public class HttpDlmsApi implements DlmsApi {

    private static final String BASE = "/api/v1";

    private final ApiConfig config;
    private final HttpClient http;
    private volatile String token;

    public HttpDlmsApi(ApiConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NEVER) // never resend the key to another host
                .build();
    }

    @Override
    public String serverName() {
        return URI.create(config.getServerUrl()).getHost();
    }

    // ------------------------------------------------------------------ auth
    @Override
    public Session login(String username, char[] password) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", new String(password));
        Map<String, Object> r = Json.obj(send("POST", "/auth/login", body));
        token = Json.str(r, "token");
        String role = Json.str(r, "role");
        if (!"Admin".equalsIgnoreCase(role) && !"Supervisor".equalsIgnoreCase(role)) {
            token = null;
            throw new ApiException("Only Admin and Supervisor accounts can open the panel.", 403);
        }
        return new Session(username, Json.str(r, "fullName"), role);
    }

    @Override
    public void logout() {
        try {
            if (token != null) {
                send("POST", "/auth/logout", Map.of());
            }
        } catch (ApiException ignored) {
            // the session ends locally anyway
        } finally {
            token = null;
        }
    }

    // ------------------------------------------------------------- dashboard
    @Override
    public Summary summary() throws ApiException {
        return Summary.fromJson(send("GET", "/dashboard/summary", null));
    }

    // ------------------------------------------------------------- computers
    @Override
    public List<Computer> computers() throws ApiException {
        List<Computer> list = new ArrayList<>();
        for (Object o : Json.arr(send("GET", "/computers", null))) {
            list.add(Computer.fromJson(o));
        }
        return list;
    }

    @Override
    public void logoutUser(String computer) throws ApiException {
        send("POST", "/computers/" + enc(computer) + "/logout", Map.of());
    }

    @Override
    public void sendMessage(String computer, String message) throws ApiException {
        send("POST", "/computers/" + enc(computer) + "/message", Map.of("text", message));
    }

    @Override
    public void restart(String computer) throws ApiException {
        send("POST", "/computers/" + enc(computer) + "/restart", Map.of());
    }

    @Override
    public int logoutAll() throws ApiException {
        return Json.num(Json.obj(send("POST", "/computers/logout-all", Map.of())), "loggedOut");
    }

    // ----------------------------------------------------------------- users
    @Override
    public List<LabUser> users(String search) throws ApiException {
        List<LabUser> list = new ArrayList<>();
        for (Object o : Json.arr(send("GET", "/users?search=" + enc(search), null))) {
            list.add(LabUser.fromJson(o));
        }
        return list;
    }

    @Override
    public void block(String username, String reason, LocalDate until) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", reason);
        body.put("until", until == null ? null : until.toString()); // yyyy-MM-dd
        send("POST", "/users/" + enc(username) + "/block", body);
    }

    @Override
    public void unblock(String username) throws ApiException {
        send("POST", "/users/" + enc(username) + "/unblock", Map.of());
    }

    // ------------------------------------------------------------------ logs
    @Override
    public List<LogEntry> logs(String type, String user, LocalDate from, LocalDate to) throws ApiException {
        String q = "/logs?type=" + enc(type) + "&user=" + enc(user)
                + "&from=" + (from == null ? "" : from) + "&to=" + (to == null ? "" : to);
        List<LogEntry> list = new ArrayList<>();
        for (Object o : Json.arr(send("GET", q, null))) {
            list.add(LogEntry.fromJson(o));
        }
        return list;
    }

    // --------------------------------------------------------------- helpers
    private Object send(String method, String path, Object body) throws ApiException {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(config.getServerUrl() + BASE + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("X-API-Key", config.getApiKey());
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (body == null) {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8));
        }

        HttpResponse<String> res;
        try {
            res = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (ConnectException ex) {
            throw new ApiException("Cannot reach " + serverName() + ". Check the network and server URL.", ex);
        } catch (IOException ex) {
            throw new ApiException("Network error: " + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request cancelled.", ex);
        }

        int code = res.statusCode();
        String text = res.body() == null ? "" : res.body().trim();
        if (code >= 200 && code < 300) {
            try {
                return text.isEmpty() ? Map.of() : Json.parse(text);
            } catch (IllegalArgumentException ex) {
                throw new ApiException("Server sent an invalid response.", ex);
            }
        }
        throw new ApiException(errorMessage(code, text), code);
    }

    private static String errorMessage(int code, String text) {
        String serverMsg = "";
        try {
            serverMsg = Json.str(Json.obj(Json.parse(text)), "error");
        } catch (RuntimeException ignored) {
            // body was not JSON
        }
        return switch (code) {
            case 401 -> serverMsg.isEmpty() ? "Wrong username or password" : serverMsg;
            case 403 -> serverMsg.isEmpty() ? "The API key is not valid or not allowed for this action." : serverMsg;
            case 404 -> serverMsg.isEmpty() ? "Not found on the server." : serverMsg;
            default -> "Server error " + code + (serverMsg.isEmpty() ? "" : ": " + serverMsg);
        };
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
