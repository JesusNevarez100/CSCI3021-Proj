package edu.nmt.web.services;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/** Small qBittorrent Web API client. Credentials are read only from environment variables. */
public final class QBittorrentService {
    private final String baseUrl = trimSlash(System.getenv().getOrDefault("QBITTORRENT_URL", "http://qbittorrent:8080"));
    private final String username = System.getenv().getOrDefault("QBITTORRENT_USERNAME", "admin");
    private final String password = System.getenv().getOrDefault("QBITTORRENT_PASSWORD", "change-this-qbt-password");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();

    public void addTorrent(String torrentUrl, String identifier) throws Exception {
        String cookie = login();
        ensureCategory(cookie);
        String savePath = "/downloads/archive/" + identifier;
        if (alreadyAdded(cookie, identifier)) return;
        String boundary = "OpenRelay" + java.util.UUID.randomUUID().toString().replace("-", "");
        StringBuilder multipart = new StringBuilder();
        addPart(multipart, boundary, "urls", torrentUrl);
        addPart(multipart, boundary, "savepath", savePath);
        addPart(multipart, boundary, "category", "openrelay");
        addPart(multipart, boundary, "paused", "false");
        addPart(multipart, boundary, "autoTMM", "false");
        addPart(multipart, boundary, "root_folder", "true");
        multipart.append("--").append(boundary).append("--\r\n");
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v2/torrents/add"))
                .timeout(Duration.ofSeconds(30)).header("Referer", baseUrl + "/")
                .header("Cookie", cookie).header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(multipart.toString())).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        boolean accepted = response.statusCode() == 202
                || (response.statusCode() == 200 && response.body().trim().equalsIgnoreCase("Ok."));
        if (!accepted) throw new IllegalStateException("qBittorrent rejected the torrent (HTTP " + response.statusCode() + ").");
    }

    private void ensureCategory(String cookie) throws Exception {
        HttpRequest get = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v2/torrents/categories"))
                .timeout(Duration.ofSeconds(15)).header("Referer", baseUrl + "/").header("Cookie", cookie).GET().build();
        HttpResponse<String> current = client.send(get, HttpResponse.BodyHandlers.ofString());
        if (current.statusCode() != 200) throw new IllegalStateException("Could not inspect qBittorrent categories.");
        com.fasterxml.jackson.databind.JsonNode categories = new com.fasterxml.jackson.databind.ObjectMapper().readTree(current.body());
        if (categories.has("openrelay")) return;
        String body = "category=" + enc("openrelay") + "&savePath=" + enc("/downloads");
        HttpRequest create = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v2/torrents/createCategory"))
                .timeout(Duration.ofSeconds(15)).header("Referer", baseUrl + "/").header("Cookie", cookie)
                .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> created = client.send(create, HttpResponse.BodyHandlers.ofString());
        if (created.statusCode() != 200) throw new IllegalStateException("Could not create the OpenRelay qBittorrent category (HTTP " + created.statusCode() + ").");
    }

    private static void addPart(StringBuilder body, String boundary, String name, String value) {
        body.append("--").append(boundary).append("\r\n")
                .append("Content-Disposition: form-data; name=\"").append(name).append("\"\r\n\r\n")
                .append(value).append("\r\n");
    }

    private boolean alreadyAdded(String cookie, String identifier) throws Exception {
        com.fasterxml.jackson.databind.JsonNode torrents = listCategory(cookie);
        for (com.fasterxml.jackson.databind.JsonNode torrent : torrents) {
            String path = torrent.path("save_path").asText().replace('\\', '/');
            while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
            if (path.endsWith("/" + identifier)) return true;
        }
        return false;
    }

    public com.fasterxml.jackson.databind.JsonNode torrentsInOpenRelayCategory() throws Exception {
        return listCategory(login());
    }

    private com.fasterxml.jackson.databind.JsonNode listCategory(String cookie) throws Exception {
        String url = baseUrl + "/api/v2/torrents/info?category=" + enc("openrelay");
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Referer", baseUrl + "/").header("Cookie", cookie).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IllegalStateException("qBittorrent status query failed (HTTP " + response.statusCode() + ").");
        return new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.body());
    }

    private String login() throws Exception {
        String body = "username=" + enc(username) + "&password=" + enc(password);
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/v2/auth/login"))
                .timeout(Duration.ofSeconds(15)).header("Referer", baseUrl + "/")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        boolean accepted = response.statusCode() == 204
                || (response.statusCode() == 200 && response.body().trim().equalsIgnoreCase("Ok."));
        if (!accepted) {
            throw new IllegalStateException("Could not authenticate with qBittorrent (HTTP " + response.statusCode() + "). Check its WebUI credentials and host validation settings.");
        }
        List<String> cookies = response.headers().allValues("set-cookie");
        for (String value : cookies) {
            String cookie = value.split(";", 2)[0];
            if (cookie.startsWith("SID=") || cookie.startsWith("QBT_SID_")) return cookie;
        }
        throw new IllegalStateException("qBittorrent login succeeded but no session cookie was returned.");
    }

    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    private static String trimSlash(String value) { return value.endsWith("/") ? value.substring(0, value.length() - 1) : value; }
}
