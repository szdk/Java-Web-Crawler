package com.szdk;

import java.io.IOException;
import java.util.Scanner;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class App {

    public static void main(String[] args) {

        System.out.println("=========================================");
        System.out.println("   Console Web Scraper");
        System.out.println("=========================================");


        var input = new UserInput();
        String startUrl = input.inputUrl("Enter website URL to scrape: ");
        int maxDepth = input.inputInt("Enter maximum link depth (e.g. 2): ", 0, 50);
        boolean scanExternal = input.inputBoolean("Scan external websites too? (y/n): ");
        long rateLimitMs = input.inputLong("Rate limit in milliseconds between requests to the same host (0 = none): ", 0, 600_000);
        Pattern regex = input.inputRegex("Enter regex pattern to extract matches (use a capture group () for just the match, otherwise the whole match is used): ");
        int threadPoolSize = input.inputInt("Number of parallel worker threads (e.g. 8): ", 1, 64);
        input.close();

        String outputFile = "src/main/resources/scrape_results_" + System.currentTimeMillis() + ".csv";

        System.out.println();
        System.out.println("Starting crawl with the following configuration:");
        System.out.println("  Start URL     : " + startUrl);
        System.out.println("  Max depth     : " + maxDepth);
        System.out.println("  Scan external : " + scanExternal);
        System.out.println("  Rate limit    : " + rateLimitMs + " ms");
        System.out.println("  Regex         : " + regex.pattern());
        System.out.println("  Threads       : " + threadPoolSize);
        System.out.println("  Output CSV    : " + outputFile);
        System.out.println();

        //todo crawler
    }
}
