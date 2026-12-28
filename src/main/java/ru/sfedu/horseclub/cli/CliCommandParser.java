package ru.sfedu.horseclub.cli;

import ru.sfedu.horseclub.model.LongIdentifiable;
import ru.sfedu.horseclub.model.services.PaymentMethod;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.InvalidPathException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CliCommandParser {

    public CliCommand parse(String[] arguments) {
        if (arguments == null) {
            throw new CliUsageException("arguments must not be null");
        }
        if (arguments.length < 3) {
            throw new CliUsageException("Expected: <provider> <entity> <operation> [id|json-file]");
        }

        CliProvider provider = CliProvider.parse(arguments[0]);
        String entity = requireText(arguments[1], "entity");
        CliOperation operation = CliOperation.parse(arguments[2]);
        if (operation.isTrainingWorkflow()) {
            return parseTrainingWorkflow(provider, entity, operation, arguments);
        }
        if (operation.isServiceWorkflow()) {
            return parseServiceWorkflow(provider, entity, operation, arguments);
        }
        int expectedArgumentCount = operation == CliOperation.READ_ALL ? 3 : 4;
        if (arguments.length != expectedArgumentCount) {
            throw new CliUsageException(usage(operation));
        }

        if (operation.requiresId()) {
            return new CliCommand(provider, entity, operation, parseId(arguments[3]), null,
                    Collections.emptyList());
        }
        if (operation.requiresJsonFile()) {
            return new CliCommand(provider, entity, operation, null, parsePath(arguments[3]),
                    Collections.emptyList());
        }
        return new CliCommand(provider, entity, operation, null, null, Collections.emptyList());
    }

    public CliCommand parseWithEntity(String[] arguments, LongIdentifiable entityValue) {
        if (arguments == null) {
            throw new CliUsageException("arguments must not be null");
        }
        if (arguments.length != 3) {
            throw new CliUsageException("Expected: <provider> <entity> <create|update> with an input entity");
        }
        if (entityValue == null) {
            throw new CliUsageException("Input entity must not be null");
        }
        CliProvider provider = CliProvider.parse(arguments[0]);
        String entity = requireText(arguments[1], "entity");
        CliOperation operation = CliOperation.parse(arguments[2]);
        if (operation != CliOperation.CREATE && operation != CliOperation.UPDATE) {
            throw new CliUsageException("An input entity is only supported for create or update");
        }
        return new CliCommand(provider, entity, operation, null, null, Collections.emptyList(), entityValue);
    }

    private CliCommand parseTrainingWorkflow(CliProvider provider, String entity,
                                             CliOperation operation, String[] arguments) {
        int operandCount = arguments.length - 3;
        switch (operation) {
            case SEARCH:
                requireEntity(entity, "TrainingSession");
                if (operandCount < 4 || operandCount > 6) {
                    throw new CliUsageException(usage(operation));
                }
                if (!"-".equals(arguments[3])) {
                    try {
                        LocalDate.parse(arguments[3]);
                    } catch (DateTimeParseException e) {
                        throw new CliUsageException("Invalid date: " + arguments[3], e);
                    }
                }
                for (int i = 4; i < Math.min(arguments.length, 7); i++) {
                    if (!"-".equals(arguments[i])) {
                        parseId(arguments[i]);
                    }
                }
                for (int i = 7; i < arguments.length; i++) {
                    parseAvailability(arguments[i]);
                }
                break;
            case INSTRUCTOR_AVAILABLE:
            case HORSE_AVAILABLE:
                requireEntity(entity, "TrainingSession");
                requireOperandCount(operation, operandCount, 3);
                parseId(arguments[3]);
                parseDateTime(arguments[4]);
                parseDateTime(arguments[5]);
                break;
            case BOOK:
            case BOOK_GROUP:
                requireEntity(entity, "Booking");
                requireOperandCount(operation, operandCount, 3);
                parseId(arguments[3]);
                parseId(arguments[4]);
                parseId(arguments[5]);
                break;
            case RESCHEDULE:
                requireEntity(entity, "Booking");
                requireOperandCount(operation, operandCount, 2);
                parseId(arguments[3]);
                parseId(arguments[4]);
                break;
            case CANCEL:
                requireEntity(entity, "Booking");
                if (operandCount != 1 && operandCount != 2) {
                    throw new CliUsageException(usage(operation));
                }
                parseId(arguments[3]);
                if (operandCount == 2) {
                    requireText(arguments[4], "reason");
                }
                break;
            default:
                throw new CliUsageException("Unsupported operation: " + operation);
        }
        List<String> operands = Arrays.asList(arguments).subList(3, arguments.length);
        return new CliCommand(provider, entity, operation, null, null, operands);
    }

    private CliCommand parseServiceWorkflow(CliProvider provider,
                                            String entity,
                                            CliOperation operation,
                                            String[] arguments) {
        int operandCount = arguments.length - 3;
        switch (operation) {
            case PAY_TRAINING:
                requireEntity(entity, "Payment");
                requireOperandCount(operation, operandCount, 4);
                parseId(arguments[3]);
                parseId(arguments[4]);
                parseId(arguments[5]);
                parsePaymentMethod(arguments[6]);
                break;
            case BUY_SUBSCRIPTION:
                requireEntity(entity, "Subscription");
                requireOperandCount(operation, operandCount, 8);
                parseId(arguments[3]);
                parseId(arguments[4]);
                parseId(arguments[5]);
                parseId(arguments[6]);
                parseDate(arguments[7]);
                parseDate(arguments[8]);
                parsePositiveInteger(arguments[9], "included-sessions");
                parsePaymentMethod(arguments[10]);
                break;
            case RENT_HORSE:
            case RENT_EQUIPMENT:
                requireEntity(entity, "Rental");
                requireOperandCount(operation, operandCount, 5);
                parseId(arguments[3]);
                parseId(arguments[4]);
                parseId(arguments[5]);
                parseDateTime(arguments[6]);
                parseDateTime(arguments[7]);
                break;
            case REGISTER_COMPETITION:
                requireEntity(entity, "CompetitionRegistration");
                requireOperandCount(operation, operandCount, 5);
                parseId(arguments[3]);
                parseId(arguments[4]);
                parseId(arguments[5]);
                if (!"-".equals(arguments[6])) {
                    parseId(arguments[6]);
                }
                requireText(arguments[7], "category");
                break;
            default:
                throw new CliUsageException("Unsupported service operation: " + operation);
        }
        List<String> operands = Arrays.asList(arguments).subList(3, arguments.length);
        return new CliCommand(provider, entity, operation, null, null, operands);
    }

    private void requireEntity(String actual, String expected) {
        if (!expected.equalsIgnoreCase(actual)) {
            throw new CliUsageException("Operation requires entity " + expected);
        }
    }

    private void requireOperandCount(CliOperation operation, int actual, int expected) {
        if (actual != expected) {
            throw new CliUsageException(usage(operation));
        }
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return LocalDateTime.parse(requireText(value, "date-time"));
        } catch (DateTimeParseException e) {
            throw new CliUsageException("Invalid date-time: " + value + " (expected yyyy-MM-ddTHH:mm)", e);
        }
    }

    private String usage(CliOperation operation) {
        switch (operation) {
            case SEARCH:
                return "Expected: <provider> TrainingSession search <yyyy-MM-dd|-> "
                        + "<instructor-id|-> <horse-id|-> <client-id|-> "
                        + "[<instructor-availability|-> [<horse-availability|->]]";
            case INSTRUCTOR_AVAILABLE:
            case HORSE_AVAILABLE:
                return "Expected: <provider> TrainingSession " + operation.commandName()
                        + " <resource-id> <start-yyyy-MM-ddTHH:mm> <end-yyyy-MM-ddTHH:mm>";
            case BOOK:
                return "Expected: <provider> Booking book <booking-id> <client-id> <training-session-id>";
            case RESCHEDULE:
                return "Expected: <provider> Booking reschedule <booking-id> <training-session-id>";
            case CANCEL:
                return "Expected: <provider> Booking cancel <booking-id> [reason]";
            case BOOK_GROUP:
                return "Expected: <provider> Booking book-group <booking-id> <client-id> <training-session-id>";
            default:
                return "Wrong number of arguments for " + operation.name();
        }
    }

    private void parseAvailability(String value) {
        if (!"-".equals(value) && !"available".equalsIgnoreCase(value) && !"busy".equalsIgnoreCase(value)) {
            throw new CliUsageException("Invalid availability filter: " + value
                    + " (expected available, busy or -)");
        }
    }

    private PaymentMethod parsePaymentMethod(String value) {
        try {
            return PaymentMethod.valueOf(requireText(value, "payment-method").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new CliUsageException("Invalid payment method: " + value, e);
        }
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(requireText(value, "date"));
        } catch (DateTimeParseException e) {
            throw new CliUsageException("Invalid date: " + value, e);
        }
    }

    private int parsePositiveInteger(String value, String name) {
        try {
            int parsed = Integer.parseInt(requireText(value, name));
            if (parsed <= 0) {
                throw new NumberFormatException("value must be positive");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new CliUsageException("Invalid " + name + ": " + value, e);
        }
    }

    private Long parseId(String value) {
        try {
            return Long.valueOf(requireText(value, "id"));
        } catch (NumberFormatException e) {
            throw new CliUsageException("Invalid id: " + value, e);
        }
    }

    private Path parsePath(String value) {
        try {
            return Paths.get(requireText(value, "json-file"));
        } catch (InvalidPathException e) {
            throw new CliUsageException("Invalid JSON file path: " + value, e);
        }
    }

    private String requireText(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new CliUsageException(name + " must not be empty");
        }
        return value;
    }
}
