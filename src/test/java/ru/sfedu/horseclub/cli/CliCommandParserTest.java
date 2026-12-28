package ru.sfedu.horseclub.cli;

import org.junit.Test;
import ru.sfedu.horseclub.model.horses.Horse;

import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

public class CliCommandParserTest {
    private final CliCommandParser parser = new CliCommandParser();

    @Test
    public void parsesOperationArguments() {
        CliCommand create = parser.parse(new String[]{"csv", "Horse", "create", "horse.json"});
        assertEquals(CliProvider.CSV, create.getProvider());
        assertEquals("Horse", create.getEntity());
        assertEquals(CliOperation.CREATE, create.getOperation());
        assertEquals(Paths.get("horse.json"), create.getJsonFile());
        assertNull(create.getId());

        CliCommand read = parser.parse(new String[]{"jdbc", "horse", "read-by-id", "42"});
        assertEquals(CliOperation.READ_BY_ID, read.getOperation());
        assertEquals(Long.valueOf(42), read.getId());
        assertNull(read.getJsonFile());

        CliCommand readAll = parser.parse(new String[]{"mongo", "horse", "read-all"});
        assertEquals(CliOperation.READ_ALL, readAll.getOperation());
    }

    @Test
    public void parsesReadyEntityForCreateOrUpdate() {
        Horse horse = new Horse();
        horse.setId(7L);

        CliCommand command = parser.parseWithEntity(
                new String[]{"csv", "Horse", "update"}, horse);

        assertEquals(CliOperation.UPDATE, command.getOperation());
        assertEquals(horse, command.getInputEntity());
        assertNull(command.getJsonFile());
    }

    @Test
    public void rejectsReadyEntityForUnsupportedOperation() {
        Horse horse = new Horse();
        horse.setId(7L);

        assertThrows(CliUsageException.class,
                () -> parser.parseWithEntity(new String[]{"csv", "Horse", "read-all"}, horse));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsWrongNumberOfArguments() {
        parser.parse(new String[]{"csv", "Horse", "create"});
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidId() {
        parser.parse(new String[]{"xml", "Horse", "delete-by-id", "not-a-number"});
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnsupportedProvider() {
        parser.parse(new String[]{"unknown", "Horse", "read-all"});
    }

    @Test
    public void rejectsNullArguments() {
        assertThrows(CliUsageException.class, () -> parser.parse(null));
    }

    @Test
    public void rejectsEmptyEntity() {
        assertThrows(CliUsageException.class, () -> parser.parse(new String[]{"csv", " ", "read-all"}));
    }

    @Test
    public void rejectsUnsupportedOperation() {
        assertThrows(CliUsageException.class, () -> parser.parse(new String[]{"csv", "Horse", "unknown"}));
    }

    @Test
    public void rejectsInvalidJsonFilePath() {
        assertThrows(CliUsageException.class,
                () -> parser.parse(new String[]{"csv", "Horse", "create", String.valueOf((char) 0)}));
    }

    @Test
    public void parsesTrainingSearchFilters() {
        CliCommand command = parser.parse(new String[]{
                "jdbc", "TrainingSession", "search", "2026-06-15", "12", "-", "34"
        });

        assertEquals(CliOperation.SEARCH, command.getOperation());
        assertEquals(java.util.List.of("2026-06-15", "12", "-", "34"), command.getArguments());
    }

    @Test
    public void parsesAvailabilityAndBookingCommands() {
        CliCommand availability = parser.parse(new String[]{
                "csv", "TrainingSession", "instructor-available",
                "12", "2026-06-15T10:00", "2026-06-15T11:00"
        });
        CliCommand booking = parser.parse(new String[]{
                "mongo", "Booking", "book", "101", "12", "25"
        });

        assertEquals(CliOperation.INSTRUCTOR_AVAILABLE, availability.getOperation());
        assertEquals(CliOperation.BOOK, booking.getOperation());
        assertEquals(java.util.List.of("101", "12", "25"), booking.getArguments());
    }

    @Test
    public void parsesAvailabilityFiltersAndExtendedWorkflows() {
        CliCommand search = parser.parse(new String[]{
                "jdbc", "TrainingSession", "search", "-", "-", "-", "-", "available", "busy"
        });
        CliCommand groupBooking = parser.parse(new String[]{
                "csv", "Booking", "book-group", "101", "12", "25"
        });
        CliCommand payment = parser.parse(new String[]{
                "csv", "Payment", "pay-training", "201", "101", "301", "cash"
        });
        CliCommand rental = parser.parse(new String[]{
                "xml", "Rental", "rent-horse", "401", "12", "25",
                "2026-06-15T10:00", "2026-06-15T11:00"
        });
        CliCommand registration = parser.parse(new String[]{
                "mongo", "CompetitionRegistration", "register-competition", "501", "601", "12", "-", "Open"
        });

        assertEquals(java.util.List.of("-", "-", "-", "-", "available", "busy"), search.getArguments());
        assertEquals(CliOperation.BOOK_GROUP, groupBooking.getOperation());
        assertEquals(CliOperation.PAY_TRAINING, payment.getOperation());
        assertEquals(CliOperation.RENT_HORSE, rental.getOperation());
        assertEquals(CliOperation.REGISTER_COMPETITION, registration.getOperation());
    }

    @Test
    public void parsesSubscriptionPurchaseAndRejectsInvalidAvailabilityFilter() {
        CliCommand purchase = parser.parse(new String[]{
                "jdbc", "Subscription", "buy-subscription", "1", "2", "3", "4",
                "2026-06-15", "2026-07-15", "10", "bank_card"
        });
        assertEquals(CliOperation.BUY_SUBSCRIPTION, purchase.getOperation());

        assertThrows(CliUsageException.class,
                () -> parser.parse(new String[]{
                        "csv", "TrainingSession", "search", "-", "-", "-", "-", "sometimes"
                }));
    }

    @Test
    public void rejectsInvalidTrainingWorkflowArguments() {
        assertThrows(CliUsageException.class,
                () -> parser.parse(new String[]{"csv", "TrainingSession", "search", "not-a-date", "-", "-", "-"}));
        assertThrows(CliUsageException.class,
                () -> parser.parse(new String[]{"csv", "Booking", "book", "1", "not-an-id", "3"}));
        assertThrows(CliUsageException.class,
                () -> parser.parse(new String[]{"csv", "TrainingSession", "horse-available",
                        "2", "2026-06-15T12:00", "invalid"}));
    }
}
