package com.szdk;

import java.util.Scanner;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class UserInput implements AutoCloseable {
    private final Scanner scanner;
    public UserInput() {
        scanner = new Scanner(System.in);
    }
    public void close() {
        scanner.close();
    }
    public String inputUrl(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                System.out.println("URL cannot be empty.");
                continue;
            }
            if (!input.startsWith("http://") && !input.startsWith("https://")) {
                input = "https://" + input;
            }
            try {
                java.net.URI uri = new java.net.URI(input);
                if (uri.getHost() == null) {
                    System.out.println("That doesn't look like a valid URL, try again.");
                    continue;
                }
                return input;
            } catch (Exception e) {
                System.out.println("That doesn't look like a valid URL, try again.");
            }
        }
    }

    public int inputInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value < min || value > max) {
                    System.out.printf("Please enter a number between %d and %d.%n", min, max);
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    public long inputLong(String prompt, long min, long max) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                long value = Long.parseLong(input);
                if (value < min || value > max) {
                    System.out.printf("Please enter a number between %d and %d.%n", min, max);
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    public boolean inputBoolean(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toLowerCase();
            if (input.equals("y") || input.equals("yes")) return true;
            if (input.equals("n") || input.equals("no")) return false;
            System.out.println("Please answer y or n.");
        }
    }

    public Pattern inputRegex(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine();
            if (input.trim().isEmpty()) {
                System.out.println("Regex cannot be empty.");
                continue;
            }
            try {
                return Pattern.compile(input);
            } catch (PatternSyntaxException e) {
                System.out.println("Invalid regex: " + e.getMessage());
            }
        }
    }
}
