package edu.nmt.web.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Client for Internet Archive Advanced Search and item metadata APIs. */
public final class InternetArchiveService {
    private static final String SEARCH_URL = "https://archive.org/advancedsearch.php";
    private static final String METADATA_URL = "https://archive.org/metadata/";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final List<String> FIELDS = List.of("identifier", "title", "creator", "year", "date", "description", "mediatype", "licenseurl", "rights", "downloads", "publicdate");

    public JsonNode search(String query, String mediaType, int page, int rows) throws Exception {
        return searchAdvanced(query, mediaType, null, null, null, "downloads desc", page, rows);
    }

    /** Executes Internet Archive Advanced Search using Solr/Lucene query syntax and metadata filters. */
    public JsonNode searchAdvanced(String query, String mediaType, String creator, String year,
                                   String collection, String sort, int page, int rows) throws Exception {
        String base = query == null ? "" : query.trim();
        if (base.length() > 300) throw new IllegalArgumentException("Search query must be 300 characters or fewer.");
        if (!List.of("movies", "audio", "texts", "software", "image", "all").contains(mediaType)) throw new IllegalArgumentException("Unsupported media type.");
        if (page < 1 || page > 1000 || rows < 1 || rows > 50) throw new IllegalArgumentException("Page must be 1-1000 and rows 1-50.");
        StringBuilder lucene = new StringBuilder(base.isBlank() ? "*:*" : base.replaceAll("[\\r\\n]", " "));
        if (!"all".equals(mediaType)) lucene.append(" AND mediatype:").append(mediaType);
        appendFilter(lucene, "creator", creator);
        appendYearFilter(lucene, year);
        appendFilter(lucene, "collection", collection);
        String safeSort = (sort == null || sort.isBlank()) ? "downloads desc" : sort.trim();
        if (!safeSort.matches("(?i)(downloads|date|publicdate|addeddate|avg_rating|num_reviews)\\s+(asc|desc)"))
            throw new IllegalArgumentException("Unsupported sort. Choose a supported field and asc/desc.");
        StringBuilder url = new StringBuilder(SEARCH_URL).append("?q=").append(enc(lucene.toString()));
        for (String field : FIELDS) url.append("&fl[]=").append(enc(field));
        url.append("&sort[]=").append(enc(safeSort)).append("&rows=").append(rows).append("&page=").append(page).append("&output=json");
        JsonNode response = getJson(url.toString()).path("response");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("query", lucene.toString()); result.put("numFound", response.path("numFound").asInt());
        result.put("page", page); result.put("rows", rows); result.put("docs", response.path("docs"));
        return JSON.valueToTree(result);
    }

    private static void appendYearFilter(StringBuilder query, String year) {
        if (year == null || year.isBlank()) return;
        String value = year.trim();
        if (!value.matches("\\d{4}|\\[\\d{4} TO \\d{4}\\]"))
            throw new IllegalArgumentException("Year must be a four-digit year or range such as [1930 TO 1940].");
        query.append(" AND year:").append(value);
    }

    private static void appendFilter(StringBuilder query, String field, String value) {
        if (value == null || value.isBlank()) return;
        String v = value.trim();
        if (v.length() > 100 || v.matches(".*[\\r\\n].*")) throw new IllegalArgumentException("Invalid " + field + " filter.");
        v = v.replace("\\", "\\\\").replace("\"", "\\\"");
        query.append(" AND ").append(field).append(":\"").append(v).append("\"");
    }

    public JsonNode metadata(String identifier) throws Exception {
        validateIdentifier(identifier);
        return getJson(METADATA_URL + enc(identifier));
    }

    public String findArchiveTorrentUrl(String identifier, JsonNode metadata) {
        JsonNode files = metadata.path("files");
        String expected = identifier + "_archive.torrent";
        for (JsonNode file : files) {
            if (expected.equals(file.path("name").asText())) return "https://archive.org/download/" + enc(identifier) + "/" + enc(expected);
        }
        for (JsonNode file : files) {
            String name = file.path("name").asText();
            if (name.toLowerCase().endsWith(".torrent") && name.toLowerCase().contains("archive")) {
                return "https://archive.org/download/" + enc(identifier) + "/" + enc(name);
            }
        }
        throw new IllegalArgumentException("This Internet Archive item does not expose an archive torrent file.");
    }

    public static void validateIdentifier(String identifier) {
        if (identifier == null || !identifier.matches("[A-Za-z0-9._-]{1,100}")) throw new IllegalArgumentException("Invalid Internet Archive identifier.");
    }

    public static boolean isReusePermitted(JsonNode metadata) {
        String license = metadata.path("metadata").path("licenseurl").asText("").toLowerCase();
        String rights = metadata.path("metadata").path("rights").asText("").toLowerCase();
        boolean explicitPublicDomain = rights.matches("(?s).*(^|[^a-z])public domain([^a-z]|$).*") && !rights.contains("not public domain");
        if (explicitPublicDomain || rights.contains("no known copyright restrictions")) return true;
        return license.contains("creativecommons.org/publicdomain/mark/")
                || license.contains("creativecommons.org/publicdomain/zero/")
                || license.matches("https?://creativecommons\\.org/licenses/(by|by-sa)/[0-9.]+/?(deed\\..*)?");
    }

    private static JsonNode getJson(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25)).header("User-Agent", "OpenRelay/1.0 (Internet Archive integration)").header("Accept", "application/json").GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) throw new IllegalStateException("Internet Archive returned HTTP " + response.statusCode());
        return JSON.readTree(response.body());
    }

    private static String enc(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
}
