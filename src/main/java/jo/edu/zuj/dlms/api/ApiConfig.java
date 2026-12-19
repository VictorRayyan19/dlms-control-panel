package jo.edu.zuj.dlms.api;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The API key file that the admin loads on the Login screen.
 *
 * <pre>
 * # dlms-api.key
 * server.url=https://dlms-server.zuj.lab
 * api.key=dlms_xxxxxxxxxxxxxxxxxxxxxxxx
 * </pre>
 *
 * Use {@code server.url=demo} to run the panel against built-in sample data.
 * The key is kept in memory only; the app never writes it to disk.
 */
public final class ApiConfig {

    public static final String DEMO = "demo";
    private static final long MAX_FILE_SIZE = 16 * 1024;

    private final String serverUrl;
    private final String apiKey;

    private ApiConfig(String serverUrl, String apiKey) {
        this.serverUrl = serverUrl;
        this.apiKey = apiKey;
    }

    public static ApiConfig load(Path file) throws ApiException {
        try {
            if (!Files.isRegularFile(file)) {
                throw new ApiException("API key file not found: " + file);
            }
            if (Files.size(file) > MAX_FILE_SIZE) {
                throw new ApiException("This does not look like a DLMS key file (too large).");
            }
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            }
            String url = p.getProperty("server.url", "").trim();
            String key = p.getProperty("api.key", "").trim();

            if (url.isEmpty()) {
                throw new ApiException("Key file is missing 'server.url'.");
            }
            if (DEMO.equalsIgnoreCase(url)) {
                return new ApiConfig(DEMO, key);
            }
            if (key.length() < 16) {
                throw new ApiException("Key file is missing a valid 'api.key'.");
            }
            URI uri = URI.create(url);
            String host = uri.getHost() == null ? "" : uri.getHost();
            boolean local = host.equals("localhost") || host.equals("127.0.0.1");
            if (!"https".equalsIgnoreCase(uri.getScheme()) && !local) {
                // The key is sent with every request, so it must never travel in clear text.
                throw new ApiException("server.url must use https:// (http is only allowed for localhost).");
            }
            if (url.endsWith("/")) {
                url = url.substring(0, url.length() - 1);
            }
            return new ApiConfig(url, key);
        } catch (IOException | IllegalArgumentException ex) {
            throw new ApiException("Could not read API key file: " + ex.getMessage(), ex);
        }
    }

    public boolean isDemo() {
        return DEMO.equals(serverUrl);
    }

    public String getServerUrl() {
        return serverUrl;
    }

    String getApiKey() {
        return apiKey;
    }

    /** Builds the right client for this key file. */
    public DlmsApi createClient() {
        return isDemo() ? new DemoDlmsApi() : new HttpDlmsApi(this);
    }
}
