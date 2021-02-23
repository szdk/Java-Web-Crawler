package com.szdk;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LinkExtractor {

    private static final Pattern HREF_PATTERN = Pattern.compile(
            "<a\\s+[^>]*?href\\s*=\\s*[\"']([^\"'#][^\"']*)[\"']",
            Pattern.CASE_INSENSITIVE);

    public static Set<String> extractLinks(String html, String baseUrl) {
        Set<String> links = new HashSet<>();
        if (html == null || html.isEmpty()) {
            return links;
        }

        URI base;
        try {
            base = new URI(baseUrl);
        } catch (URISyntaxException e) {
            return links;
        }

        Matcher matcher = HREF_PATTERN.matcher(html);
        while (matcher.find()) {
            String href = matcher.group(1).trim();
            if (href.isEmpty()
                    || href.startsWith("javascript:")
                    || href.startsWith("mailto:")
                    || href.startsWith("tel:")
                    || href.startsWith("#")) {
                continue;
            }
            try {
                URI resolved = base.resolve(href);
                String scheme = resolved.getScheme();
                if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                    continue;
                }

                URI normalized = new URI(resolved.getScheme(), resolved.getAuthority(),
                        resolved.getPath(), resolved.getQuery(), null);
                links.add(normalizeTrailingSlash(normalized.toString()));
            } catch (URISyntaxException | IllegalArgumentException e) {
                //todo: log skipped url (in case user has enabled logging through input)
            }
        }
        return links;
    }

    private static String normalizeTrailingSlash(String url) {
        if (url.endsWith("/") && url.length() > 1) {
            int schemeEnd = url.indexOf("://");
            if (schemeEnd != -1) {
                int firstSlashAfterHost = url.indexOf('/', schemeEnd + 3);
                if (firstSlashAfterHost != -1 && firstSlashAfterHost != url.length() - 1) {
                    return url.substring(0, url.length() - 1);
                }
            }
        }
        return url;
    }

    /** Returns the lowercase host, stripped of a leading "www.", or null if unparsable. */
    public static String normalizedHost(String url) {
        try {
            String host = new URI(url).getHost();
            if (host == null) return null;
            host = host.toLowerCase();
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (URISyntaxException e) {
            //:( :/ :O
            return null;
        }
    }
}
