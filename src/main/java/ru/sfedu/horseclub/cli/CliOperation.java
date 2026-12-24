package ru.sfedu.horseclub.cli;

import java.util.Arrays;
import java.util.Locale;

public enum CliOperation {
    CREATE("create"),
    READ_BY_ID("read-by-id"),
    READ_ALL("read-all"),
    UPDATE("update"),
    DELETE_BY_ID("delete-by-id");

    private final String commandName;

    CliOperation(String commandName) {
        this.commandName = commandName;
    }

    public static CliOperation parse(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(operation -> operation.commandName.equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported operation: " + value));
    }

    public boolean requiresId() {
        return this == READ_BY_ID || this == DELETE_BY_ID;
    }

    public boolean requiresJsonFile() {
        return this == CREATE || this == UPDATE;
    }
}
