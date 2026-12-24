package ru.sfedu.horseclub.cli;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

public class CliCommandParser {
    /**
     * Parses one provider/entity/operation command.
     *
     * @param arguments provider, entity, operation and operation-specific data
     * @return parsed command
     */
    public CliCommand parse(String[] arguments) {
        Objects.requireNonNull(arguments, "arguments must not be null");
        if (arguments.length < 3) {
            throw new IllegalArgumentException("Expected: <provider> <entity> <operation> [id|json-file]");
        }

        CliProvider provider = CliProvider.parse(arguments[0]);
        String entity = requireText(arguments[1], "entity");
        CliOperation operation = CliOperation.parse(arguments[2]);
        int expectedArgumentCount = operation == CliOperation.READ_ALL ? 3 : 4;
        if (arguments.length != expectedArgumentCount) {
            throw new IllegalArgumentException("Wrong number of arguments for " + operation.name());
        }

        if (operation.requiresId()) {
            return new CliCommand(provider, entity, operation, parseId(arguments[3]), null);
        }
        if (operation.requiresJsonFile()) {
            return new CliCommand(provider, entity, operation, null, parsePath(arguments[3]));
        }
        return new CliCommand(provider, entity, operation, null, null);
    }

    private Long parseId(String value) {
        try {
            return Long.valueOf(requireText(value, "id"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid id: " + value, e);
        }
    }

    private Path parsePath(String value) {
        return Paths.get(requireText(value, "json-file"));
    }

    private String requireText(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
        return value;
    }
}
