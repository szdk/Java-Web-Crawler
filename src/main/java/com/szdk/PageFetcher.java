package com.szdk;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

public class PageFetcher {

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36";

    private final HttpClient client;

    public PageFetcher() {
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public static class FetchResult {
        public final String url;
        public final int statusCode;
        public final String body;
        public final String contentType;

        FetchResult(String url, int statusCode, String body, String contentType) {
            this.url = url;
            this.statusCode = statusCode;
            this.body = body;
            this.contentType = contentType;
        }

        public boolean isHtml() {
            return contentType != null && contentType.toLowerCase().contains("html");
        }

        public boolean isTextual() {
            if (contentType == null) return true; // assume text if unknown
            String ct = contentType.toLowerCase();
            return ct.contains("text") || ct.contains("html") || ct.contains("json")
                    || ct.contains("xml") || ct.contains("javascript");
        }
    }

    public FetchResult fetch(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", USER_AGENT)
                .header("Accept",
                        "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Accept-Encoding", "gzip, deflate")
                .header("Upgrade-Insecure-Requests", "1")
                .GET()
                .build();

        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());

        String contentType = response.headers().firstValue("Content-Type").orElse(null);
        String contentEncoding = response.headers().firstValue("Content-Encoding").orElse("");

        String body = decodeBody(response.body(), contentEncoding);
        return new FetchResult(response.uri().toString(), response.statusCode(), body, contentType);
    }

    private String decodeBody(byte[] raw, String contentEncoding) throws IOException {
        if (raw == null || raw.length == 0) {
            return "";
        }
        InputStream in = null;
        try {
            if (contentEncoding.toLowerCase().contains("gzip")) {
                in = new GZIPInputStream(new java.io.ByteArrayInputStream(raw));
            } else if (contentEncoding.toLowerCase().contains("deflate")) {
                in = new InflaterInputStream(new java.io.ByteArrayInputStream(raw));
            } else {
                return new String(raw, StandardCharsets.UTF_8);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toString(StandardCharsets.UTF_8);
        } finally {
            if (in != null) {
                in.close();
            }
        }
    }
}
