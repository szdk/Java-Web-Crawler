package com.szdk;

import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * performs breadth first search
 */
public class Crawler {

    private final String rootUrl;
    private final String rootHost;
    private final int maxDepth;
    private final boolean scanExternal;
    private final Pattern regex;
    private final RateLimiter rateLimiter;
    private final CsvWriter csvWriter;
    private final PageFetcher fetcher = new PageFetcher();
    private final ExecutorService pool;

    private final Set<String> visited = ConcurrentHashMap.newKeySet();
    private final AtomicInteger pagesFetched = new AtomicInteger(0);
    private final AtomicInteger pagesFailed = new AtomicInteger(0);
    private final AtomicInteger matchesFound = new AtomicInteger(0);

    public Crawler(String rootUrl, int maxDepth, boolean scanExternal, long rateLimitMs,
                    Pattern regex, CsvWriter csvWriter, int threadPoolSize) {
        this.rootUrl = rootUrl;
        this.rootHost = LinkExtractor.normalizedHost(rootUrl);
        this.maxDepth = maxDepth;
        this.scanExternal = scanExternal;
        this.regex = regex;
        this.csvWriter = csvWriter;
        this.rateLimiter = new RateLimiter(rateLimitMs);
        this.pool = Executors.newFixedThreadPool(Math.max(1, threadPoolSize));
    }

    public void run() {
        Set<String> currentLevel = ConcurrentHashMap.newKeySet();
        currentLevel.add(rootUrl);
        visited.add(rootUrl);

        int depth = 0;
        try {
            while (!currentLevel.isEmpty() && depth <= maxDepth) {
                System.out.printf("%n[Depth %d] Crawling %d URL(s)...%n", depth, currentLevel.size());

                List<CompletableFuture<Set<String>>> futures = new ArrayList<>();
                final int currentDepth = depth;
                for (String url : currentLevel) {
                    futures.add(CompletableFuture.supplyAsync(() -> processUrl(url, currentDepth), pool));
                }

                Set<String> nextLevel = ConcurrentHashMap.newKeySet();
                for (CompletableFuture<Set<String>> f : futures) {
                    try {
                        Set<String> links = f.join();
                        if (links != null) {
                            nextLevel.addAll(links);
                        }
                    } catch (Exception e) {
                        System.err.println("[Crawler] Task failed: " + e.getMessage());
                    }
                }

                //todo: need to verify
                nextLevel.removeIf(url -> !visited.add(url));

                currentLevel = nextLevel;
                depth++;
            }
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException e) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private Set<String> processUrl(String url, int depth) {
        String host = LinkExtractor.normalizedHost(url);
        rateLimiter.acquire(host);

        try {
            PageFetcher.FetchResult result = fetcher.fetch(url);

            if (result.statusCode < 200 || result.statusCode >= 300) {
                System.out.printf("  [SKIP] %s -> HTTP %d%n", url, result.statusCode);
                pagesFailed.incrementAndGet();
                return Set.of();
            }

            pagesFetched.incrementAndGet();
            System.out.printf("  [OK]   %s (%d)%n", url, result.statusCode);

            if (result.isTextual() && result.body != null && !result.body.isEmpty()) {
                extractAndWriteMatches(result.body, url);
            }

            if (depth >= maxDepth || !result.isHtml()) {
                return Set.of();
            }

            Set<String> links = LinkExtractor.extractLinks(result.body, url);
            if (!scanExternal) {
                links.removeIf(link -> {
                    String linkHost = LinkExtractor.normalizedHost(link);
                    return linkHost == null || rootHost == null || !linkHost.equals(rootHost);
                });
            }
            return links;

        } catch (Exception e) {
            System.out.printf("  [FAIL] %s -> %s%n", url, e.getMessage());
            pagesFailed.incrementAndGet();
            return Set.of();
        }
    }

    private void extractAndWriteMatches(String content, String url) {
        Matcher matcher = regex.matcher(content);
        while (matcher.find()) {
            String matched = matcher.groupCount() >= 1 && matcher.group(1) != null
                    ? matcher.group(1)
                    : matcher.group();
            csvWriter.writeRow(matched, url);
            matchesFound.incrementAndGet();
        }
    }

    public int getPagesFetched() {
        return pagesFetched.get();
    }

    public int getPagesFailed() {
        return pagesFailed.get();
    }

    public int getMatchesFound() {
        return matchesFound.get();
    }
}
