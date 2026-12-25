package ru.sfedu.horseclub.cli;

import java.util.Arrays;
import java.util.Locale;

public enum CliOperation {
    CREATE("create"),
    READ_BY_ID("read-by-id"),
    READ_ALL("read-all"),
    UPDATE("update"),
    DELETE_BY_ID("delete-by-id"),
    SEARCH("search"),
    INSTRUCTOR_AVAILABLE("instructor-available"),
    HORSE_AVAILABLE("horse-available"),
    BOOK("book"),
    BOOK_GROUP("book-group"),
    RESCHEDULE("reschedule"),
    CANCEL("cancel"),
    PAY_TRAINING("pay-training"),
    BUY_SUBSCRIPTION("buy-subscription"),
    RENT_HORSE("rent-horse"),
    RENT_EQUIPMENT("rent-equipment"),
    REGISTER_COMPETITION("register-competition");

    private final String commandName;

    CliOperation(String commandName) {
        this.commandName = commandName;
    }

    public static CliOperation parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new CliUsageException("Operation must not be empty");
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(operation -> operation.commandName.equals(normalized))
                .findFirst()
                .orElseThrow(() -> new CliUsageException("Unsupported operation: " + value));
    }

    public boolean requiresId() {
        return this == READ_BY_ID || this == DELETE_BY_ID;
    }

    public boolean requiresJsonFile() {
        return this == CREATE || this == UPDATE;
    }

    String commandName() {
        return commandName;
    }

    public boolean isTrainingWorkflow() {
        return this == SEARCH
                || this == INSTRUCTOR_AVAILABLE
                || this == HORSE_AVAILABLE
                || this == BOOK
                || this == BOOK_GROUP
                || this == RESCHEDULE
                || this == CANCEL;
    }

    public boolean isServiceWorkflow() {
        return this == PAY_TRAINING
                || this == BUY_SUBSCRIPTION
                || this == RENT_HORSE
                || this == RENT_EQUIPMENT
                || this == REGISTER_COMPETITION;
    }
}
