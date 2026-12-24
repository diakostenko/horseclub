package ru.sfedu.horseclub.cli;

import java.util.Arrays;
import java.util.Locale;

public enum CliProvider {
    JDBC,
    MONGO,
    CSV,
    XML;

    public static CliProvider parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new CliUsageException("Provider must not be empty");
        }
        return Arrays.stream(values())
                .filter(provider -> provider.name().equals(value.toUpperCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow(() -> new CliUsageException("Unsupported provider: " + value));
    }
}
